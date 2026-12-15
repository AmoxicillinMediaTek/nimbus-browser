package com.nimbus.browser.browser

import android.annotation.SuppressLint
import android.content.ComponentCallbacks2
import android.content.Context
import android.net.Uri
import android.net.http.SslError
import android.util.Log
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nimbus.browser.data.HistoryRepository
import com.nimbus.browser.data.SessionRepository
import com.nimbus.browser.data.SettingsRepository
import com.nimbus.browser.data.model.PersistedSession
import com.nimbus.browser.data.model.PersistedTab
import com.nimbus.browser.data.model.Settings
import com.nimbus.browser.util.UrlUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

private const val NAV_TAG = "NimbusNav"

/**
 * Owns the tab list and every WebView. WebViews are created here (with the Activity context) and
 * are attached to the window by [com.nimbus.browser.ui.components.WebViewHost]; only the active
 * tab is ever attached.
 */
class TabManager(
    private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
    private val sessionRepository: SessionRepository,
    private val scope: CoroutineScope,
) {

    private var hostRef: WeakReference<BrowserHost>? = null
    private var webContext: Context = appContext
    private val defaultUserAgent: String = try {
        WebSettings.getDefaultUserAgent(appContext)
    } catch (_: Throwable) {
        "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
    }

    val tabs = mutableStateListOf<Tab>()

    var activeTabId by mutableStateOf<String?>(null)
        private set

    var isRestored by mutableStateOf(false)
        private set

    private var pageBackgroundArgb: Int = -0x1
    private var sessionJob: Job? = null

    val activeTab: Tab? get() = tabs.firstOrNull { it.id == activeTabId }
    val host: BrowserHost? get() = hostRef?.get()

    init {
        scope.launch {
            settingsRepository.settings.collect { settings ->
                tabs.forEach { tab -> tab.webView?.let { applySettings(it, tab, settings) } }
                refreshCookiePolicy()
            }
        }
    }

    fun attachHost(host: BrowserHost, activityContext: Context) {
        hostRef = WeakReference(host)
        webContext = activityContext
        refreshCookiePolicy()
    }

    fun detachHost() {
        hostRef = null
    }

    /** The page colour of the current theme: WebViews must never be left transparent. */
    fun setPageBackground(argb: Int) {
        pageBackgroundArgb = argb
        tabs.forEach { tab -> tab.webView?.setBackgroundColor(argb) }
    }

    // ---------------------------------------------------------------------------------------
    // Tabs
    // ---------------------------------------------------------------------------------------

    fun createTab(url: String? = null, incognito: Boolean = false, select: Boolean = true): Tab {
        val tab = Tab(incognito = incognito, initialUrl = url)
        tabs.add(tab)
        if (select) selectTab(tab) else scheduleSessionSave()
        return tab
    }

    fun selectTab(tab: Tab) {
        if (!tabs.contains(tab)) return
        activeTabId = tab.id
        refreshCookiePolicy()
        scheduleSessionSave()
    }

    fun closeTab(tab: Tab) {
        val index = tabs.indexOf(tab)
        if (index < 0) return
        if (tab.incognito) {
            try {
                tab.webView?.clearFormData()
                tab.webView?.clearHistory()
            } catch (_: Exception) {
                // ignore
            }
        }
        destroyWebView(tab)
        tabs.remove(tab)
        if (activeTabId == tab.id) {
            val next = if (tabs.isEmpty()) null else tabs[index.coerceIn(0, tabs.lastIndex)]
            activeTabId = next?.id
        }
        refreshCookiePolicy()
        scheduleSessionSave()
    }

    fun closeOthers(tab: Tab) {
        val others = tabs.filter { it.id != tab.id }
        others.forEach { destroyWebView(it) }
        tabs.removeAll(others)
        if (!tabs.contains(tab)) tabs.add(tab)
        activeTabId = tab.id
        refreshCookiePolicy()
        scheduleSessionSave()
    }

    fun duplicateTab(tab: Tab): Tab =
        createTab(url = if (tab.isStartPage) null else tab.url, incognito = tab.incognito, select = true)

    fun restore(session: PersistedSession?) {
        if (isRestored) return
        isRestored = true
        val persisted = session?.tabs.orEmpty()
        if (persisted.isEmpty()) {
            createTab()
            return
        }
        persisted.forEach { data ->
            val tab = Tab(id = data.id, incognito = false, initialUrl = data.url.ifBlank { null })
            if (data.title.isNotBlank()) tab.title = data.title
            tabs.add(tab)
        }
        val current = tabs.firstOrNull { it.id == session?.activeId } ?: tabs.first()
        activeTabId = current.id
        scheduleSessionSave()
    }

    fun persistSession() {
        val snapshot = PersistedSession(
            tabs = tabs.filterNot { it.incognito }.map { PersistedTab(it.id, it.url, it.title) },
            activeId = activeTab?.takeIf { !it.incognito }?.id,
        )
        scope.launch { sessionRepository.save(snapshot) }
    }

    private fun scheduleSessionSave() {
        sessionJob?.cancel()
        sessionJob = scope.launch {
            delay(600)
            persistSession()
        }
    }

    // ---------------------------------------------------------------------------------------
    // Navigation
    // ---------------------------------------------------------------------------------------

    /**
     * Loads [url] in [tabId]. This is the single navigation entry point: it updates the tab state
     * and the WebView together, so the content area never shows a page-less state.
     */
    fun navigate(tabId: String, url: String) {
        val tab = tabs.firstOrNull { it.id == tabId } ?: return
        val settings = settingsRepository.snapshot()
        var target = UrlUtils.normalize(url, settings.searchEngine.template)
        if (target.isBlank()) return
        Log.d(NAV_TAG, "navigate(tab=${tab.id.take(8)}) -> $target")

        tab.pendingHttpsFallback = null
        if (settings.httpsFirst &&
            target.startsWith("http://", ignoreCase = true) &&
            !UrlUtils.isLocalHost(target)
        ) {
            tab.pendingHttpsFallback = target
            target = UrlUtils.upgradeToHttps(target)
        }

        tab.url = target
        tab.title = ""
        tab.favicon = null
        tab.isErrorPage = false
        tab.errorPageUrl = null
        tab.isStartPage = false
        tab.progress = 0.05f
        tab.isLoading = true

        val view = tab.webView
        if (view != null) {
            tab.pendingUrl = null
            Log.d(NAV_TAG, "loadUrl(existing webview) $target")
            view.loadUrl(target)
        } else {
            // The host creates the WebView lazily; it is loaded right after creation.
            tab.pendingUrl = target
            Log.d(NAV_TAG, "queued for webview creation: $target")
        }
        scheduleSessionSave()
    }

    fun goHome(tab: Tab) {
        val settings = settingsRepository.snapshot()
        val homeUrl = settings.homepageUrl
        if (homeUrl.isBlank()) {
            tab.isStartPage = true
            tab.url = ""
            tab.title = ""
            tab.favicon = null
            tab.canGoBack = false
            tab.canGoForward = false
            tab.isLoading = false
            tab.progress = 0f
            tab.pendingUrl = null
            tab.isErrorPage = false
            tab.errorPageUrl = null
            tab.webView?.stopLoading()
            scheduleSessionSave()
        } else {
            navigate(tab.id, homeUrl)
        }
    }

    fun goBack(tab: Tab) {
        val webView = tab.webView
        if (webView != null && webView.canGoBack()) {
            webView.goBack()
        }
    }

    fun goForward(tab: Tab) {
        val webView = tab.webView
        if (webView != null && webView.canGoForward()) {
            webView.goForward()
        }
    }

    fun reload(tab: Tab) {
        if (tab.isErrorPage) {
            navigate(tab.id, tab.url)
            return
        }
        val webView = tab.webView
        if (webView != null) {
            webView.reload()
            return
        }
        if (tab.isStartPage || tab.url.isBlank()) return
        tab.pendingUrl = tab.url
    }

    fun stopLoading(tab: Tab) {
        tab.webView?.stopLoading()
        tab.isLoading = false
    }

    fun toggleDesktopMode(tab: Tab) {
        val settings = settingsRepository.snapshot()
        val current = tab.desktopOverride ?: settings.desktopMode
        tab.desktopOverride = !current
        tab.webView?.let { webView ->
            applySettings(webView, tab, settings)
            webView.reload()
        }
    }

    fun isDesktopMode(tab: Tab?): Boolean {
        val settings = settingsRepository.snapshot()
        return tab?.desktopOverride ?: settings.desktopMode
    }

    fun retry(tab: Tab) {
        if (tab.url.isBlank()) {
            goHome(tab)
            return
        }
        navigate(tab.id, tab.url)
    }

    fun shouldOverrideUrlLoading(tab: Tab, view: WebView, url: String): Boolean {
        if (url.isBlank()) return false
        // http/https (and inline schemes) are always handled by the WebView itself.
        if (UrlUtils.isHttpUrl(url)) {
            tab.url = url
            tab.isErrorPage = false
            tab.errorPageUrl = null
            return false
        }
        if (url.startsWith("about:", ignoreCase = true) ||
            url.startsWith("data:", ignoreCase = true) ||
            url.startsWith("blob:", ignoreCase = true) ||
            url.startsWith("javascript:", ignoreCase = true)
        ) {
            return false
        }
        val uri = try {
            Uri.parse(url)
        } catch (_: Exception) {
            return true
        }
        val currentHost = host ?: return false
        return try {
            currentHost.onExternalUri(uri)
        } catch (_: Exception) {
            true
        }
    }

    // ---------------------------------------------------------------------------------------
    // WebView lifecycle
    // ---------------------------------------------------------------------------------------

    /**
     * Returns the tab's WebView, creating it (with the Activity context) when needed and detaching
     * it from any previous parent so it can be attached to the current host.
     */
    fun webViewFor(tab: Tab): WebView {
        val view = tab.webView ?: createWebView(tab)
        (view.parent as? ViewGroup)?.removeView(view)
        view.onResume()
        return view
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(tab: Tab): WebView {
        Log.d(NAV_TAG, "create WebView tab=${tab.id.take(8)}")
        val webView = WebView(webContext)
        webView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        webView.setBackgroundColor(pageBackgroundArgb)
        webView.webViewClient = NimbusWebViewClient(this, tab)
        webView.webChromeClient = NimbusChromeClient(this, tab)
        webView.setFindListener { activeIndex, total, _ ->
            tab.findIndex = activeIndex
            tab.findCount = total
            host?.onFindResultChanged(activeIndex, total)
        }
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            val currentHost = host ?: return@setDownloadListener
            val cookie = try {
                CookieManager.getInstance().getCookie(url)
            } catch (_: Exception) {
                null
            }
            currentHost.onDownloadRequest(
                url = url,
                userAgent = userAgent,
                contentDisposition = contentDisposition,
                mimeType = mimeType,
                contentLength = contentLength,
                pageTitle = tab.displayTitle,
                cookie = cookie,
            )
        }
        applySettings(webView, tab, settingsRepository.snapshot())

        tab.webView = webView
        val pending = tab.pendingUrl
        tab.pendingUrl = null
        val initial = when {
            pending != null -> pending
            !tab.isStartPage && tab.url.isNotBlank() -> tab.url
            else -> null
        }
        if (initial != null) {
            Log.d(NAV_TAG, "loadUrl(new webview) $initial")
            webView.loadUrl(initial)
        }
        return webView
    }

    fun applySettings(webView: WebView, tab: Tab, settings: Settings) {
        val desktop = tab.desktopOverride ?: settings.desktopMode
        val ws = webView.settings
        ws.javaScriptEnabled = settings.javaScript
        ws.domStorageEnabled = !tab.incognito
        ws.databaseEnabled = !tab.incognito
        ws.setGeolocationEnabled(true)
        ws.loadsImagesAutomatically = true
        ws.blockNetworkImage = false
        ws.setSupportMultipleWindows(true)
        ws.javaScriptCanOpenWindowsAutomatically = true
        ws.useWideViewPort = true
        ws.loadWithOverviewMode = true
        ws.textZoom = settings.textZoom
        ws.mediaPlaybackRequiresUserGesture = false
        ws.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        ws.cacheMode = if (tab.incognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        ws.userAgentString = if (desktop) DESKTOP_USER_AGENT else defaultUserAgent
        ws.setSupportZoom(true)
        ws.builtInZoomControls = true
        ws.displayZoomControls = false
        ws.allowFileAccess = false
        ws.allowContentAccess = true
        ws.setNeedInitialFocus(true)
        webView.setBackgroundColor(pageBackgroundArgb)
        try {
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !settings.blockThirdPartyCookies)
        } catch (_: Exception) {
            // ignore
        }
    }

    private fun destroyWebView(tab: Tab) {
        val webView = tab.webView ?: return
        tab.webView = null
        (webView.parent as? ViewGroup)?.removeView(webView)
        try {
            webView.stopLoading()
            webView.setFindListener(null)
            webView.setDownloadListener(null)
            webView.webChromeClient = null
            webView.webViewClient = WebViewClient()
            webView.destroy()
        } catch (_: Exception) {
            // ignore
        }
    }

    private fun refreshCookiePolicy() {
        val incognito = activeTab?.incognito == true
        try {
            val cookies = CookieManager.getInstance()
            cookies.setAcceptCookie(!incognito)
            if (!incognito) cookies.flush()
        } catch (_: Exception) {
            // ignore
        }
    }

    // ---------------------------------------------------------------------------------------
    // WebView callbacks
    // ---------------------------------------------------------------------------------------

    fun onPageStarted(tab: Tab, url: String) {
        Log.d(NAV_TAG, "onPageStarted tab=${tab.id.take(8)} $url")
        if (tab.isErrorPage &&
            url.isNotBlank() &&
            !url.startsWith("data:", ignoreCase = true) &&
            !url.startsWith("about:", ignoreCase = true) &&
            url != tab.errorPageUrl
        ) {
            // A real navigation started from the generated error document.
            tab.isErrorPage = false
            tab.errorPageUrl = null
        }
        applyUrl(tab, url)
        tab.isLoading = true
        if (tab.progress <= 0f || tab.progress >= 1f) tab.progress = 0.05f
        updateNavigation(tab)
        scheduleSessionSave()
    }

    fun onPageFinished(tab: Tab, url: String, view: WebView) {
        applyUrl(tab, url)
        tab.isLoading = false
        tab.progress = 1f
        if (tab.title.isBlank()) {
            val pageTitle = view.title
            if (!pageTitle.isNullOrBlank()) tab.title = pageTitle
        }
        updateNavigation(tab)
        if (!tab.incognito && !tab.isErrorPage && UrlUtils.isHttpUrl(tab.url)) {
            scope.launch { historyRepository.record(tab.title, tab.url) }
        }
        scheduleSessionSave()
    }

    fun onReceivedTitle(tab: Tab, title: String?) {
        if (!title.isNullOrBlank()) tab.title = title
    }

    fun onProgress(tab: Tab, view: WebView, progress: Int) {
        applyUrl(tab, view.url.orEmpty())
        tab.progress = (progress / 100f).coerceIn(0f, 1f)
        tab.isLoading = progress < 100
        if (tab.title.isBlank()) {
            val pageTitle = view.title
            if (!pageTitle.isNullOrBlank()) tab.title = pageTitle
        }
        updateNavigation(tab)
    }

    /** Ignore placeholder URLs so the address bar keeps the requested page. */
    private fun applyUrl(tab: Tab, url: String) {
        if (url.isBlank()) return
        if (url.startsWith("about:", ignoreCase = true)) return
        if (url.startsWith("data:", ignoreCase = true)) return
        tab.url = url
    }

    fun updateNavigation(tab: Tab) {
        val webView = tab.webView
        tab.canGoBack = webView?.canGoBack() == true
        tab.canGoForward = webView?.canGoForward() == true
    }

    fun onMainFrameError(tab: Tab, view: WebView, url: String, errorCode: Int, description: String) {
        Log.d(NAV_TAG, "onReceivedError main frame code=$errorCode '$description' $url")
        val fallback = tab.pendingHttpsFallback
        if (fallback != null && UrlUtils.upgradeToHttps(fallback) == url) {
            tab.pendingHttpsFallback = null
            view.loadUrl(fallback)
            return
        }
        tab.pendingHttpsFallback = null
        tab.isLoading = false
        tab.progress = 1f
        val offline = errorCode == WebViewClient.ERROR_HOST_LOOKUP ||
            errorCode == WebViewClient.ERROR_CONNECT ||
            errorCode == WebViewClient.ERROR_TIMEOUT ||
            errorCode == WebViewClient.ERROR_IO ||
            errorCode == WebViewClient.ERROR_UNKNOWN
        showErrorPage(
            tab = tab,
            view = view,
            url = url,
            title = if (offline) "Can't reach this page" else "This page didn't load",
            message = if (offline) {
                "Check your internet connection and try again. If you're online, the site may be temporarily unavailable."
            } else {
                description.ifBlank { "The page could not be loaded." }
            },
        )
    }

    fun onHttpError(tab: Tab, view: WebView, url: String, statusCode: Int, reason: String) {
        Log.d(NAV_TAG, "onReceivedHttpError $statusCode '$reason' $url")
        if (statusCode < 400) return
        tab.isLoading = false
        tab.progress = 1f
        showErrorPage(
            tab = tab,
            view = view,
            url = url,
            title = "HTTP $statusCode",
            message = "The server returned ${reason.ifBlank { "an error" }} ($statusCode).",
        )
    }

    /** Renders the built-in error document so a failed navigation is never a blank screen. */
    private fun showErrorPage(
        tab: Tab,
        view: WebView,
        url: String,
        title: String,
        message: String,
        canRetry: Boolean = true,
    ) {
        tab.isErrorPage = true
        tab.errorPageUrl = url
        tab.title = title
        updateNavigation(tab)
        val base = url.takeIf { UrlUtils.isHttpUrl(it) }
        val html = errorHtml(title, message, url, canRetry)
        view.loadDataWithBaseURL(base, html, "text/html", "UTF-8", null)
    }

    private fun isDarkBackground(): Boolean {
        val r = (pageBackgroundArgb shr 16) and 0xFF
        val g = (pageBackgroundArgb shr 8) and 0xFF
        val b = pageBackgroundArgb and 0xFF
        return (0.299 * r + 0.587 * g + 0.114 * b) < 128
    }

    private fun errorHtml(title: String, message: String, url: String, canRetry: Boolean): String {
        val dark = isDarkBackground()
        val bg = if (dark) "#0E1014" else "#F4F5F8"
        val fg = if (dark) "#ECEEF4" else "#11141B"
        val muted = if (dark) "#9AA3B5" else "#596274"
        val accent = if (dark) "#6C9BFF" else "#2B6CF6"
        val border = if (dark) "#262C36" else "#E1E5EE"
        val safeTitle = escapeHtml(title)
        val safeMessage = escapeHtml(message)
        val safeUrl = escapeHtml(url)
        val retry = if (canRetry && url.isNotBlank()) {
            "<a href=\"$safeUrl\">Try again</a>"
        } else {
            ""
        }
        return "<!DOCTYPE html><html><head>" +
            "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
            "<title>$safeTitle</title><style>" +
            "html,body{margin:0;height:100%}" +
            "body{background:$bg;color:$fg;font-family:Roboto,system-ui,sans-serif;" +
            "display:flex;align-items:center;justify-content:center;text-align:center;padding:24px}" +
            ".wrap{max-width:420px}" +
            ".mark{width:64px;height:64px;border-radius:20px;margin:0 auto 20px;border:2px solid $border;" +
            "color:$muted;font-size:30px;font-weight:300;line-height:60px}" +
            "h1{font-size:22px;margin:0 0 10px;font-weight:600}" +
            "p{font-size:15px;line-height:1.5;color:$muted;margin:0 0 14px}" +
            "code{display:block;font-size:12px;color:$muted;word-break:break-all}" +
            "a{display:inline-block;margin-top:20px;padding:10px 18px;border-radius:12px;" +
            "background:$accent;color:#fff;text-decoration:none;font-size:14px}" +
            "</style></head><body><div class=\"wrap\">" +
            "<div class=\"mark\">!</div>" +
            "<h1>$safeTitle</h1><p>$safeMessage</p><code>$safeUrl</code>$retry" +
            "</div></body></html>"
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun onSslError(tab: Tab, view: WebView, url: String, primaryError: Int) {
        Log.d(NAV_TAG, "onReceivedSslError code=$primaryError $url")
        tab.isLoading = false
        tab.progress = 1f
        val message = when (primaryError) {
            SslError.SSL_EXPIRED -> "The site's security certificate has expired."
            SslError.SSL_IDMISMATCH -> "The certificate does not match this site's address."
            SslError.SSL_UNTRUSTED -> "The certificate was issued by an authority the device does not trust."
            SslError.SSL_DATE_INVALID -> "The certificate's validity period is invalid."
            SslError.SSL_NOTYETVALID -> "The certificate is not valid yet."
            SslError.SSL_INVALID -> "The certificate is malformed or invalid."
            else -> "There is a problem with this site's security certificate."
        }
        showErrorPage(
            tab = tab,
            view = view,
            url = url,
            title = "Your connection is not private",
            message = message,
            canRetry = false,
        )
    }

    fun onRenderProcessGone(tab: Tab): Boolean {
        Log.d(NAV_TAG, "onRenderProcessGone tab=${tab.id.take(8)}")
        val webView = tab.webView
        if (webView != null) {
            (webView.parent as? ViewGroup)?.removeView(webView)
            try {
                webView.destroy()
            } catch (_: Exception) {
                // ignore
            }
        }
        tab.webView = null
        tab.isLoading = false
        tab.progress = 0f
        // The host creates a fresh WebView for this epoch and reloads the tab's address.
        tab.webViewEpoch++
        return true
    }

    fun onCreateWindow(tab: Tab, resultMsg: android.os.Message, isUserGesture: Boolean): Boolean {
        val settings = settingsRepository.snapshot()
        // A tap on a target=_blank link should still open a tab; script-spawned pop-ups are blocked.
        if (settings.blockPopups && !isUserGesture) return false
        val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
        val temp = WebView(webContext)
        temp.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                val target = request.url.toString()
                try {
                    view.destroy()
                } catch (_: Exception) {
                    // ignore
                }
                createTab(url = target, incognito = tab.incognito, select = true)
                return true
            }

            @Suppress("DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                try {
                    view.destroy()
                } catch (_: Exception) {
                    // ignore
                }
                createTab(url = url, incognito = tab.incognito, select = true)
                return true
            }
        }
        transport.webView = temp
        resultMsg.sendToTarget()
        return true
    }

    // ---------------------------------------------------------------------------------------
    // Find in page
    // ---------------------------------------------------------------------------------------

    fun findInPage(tab: Tab, query: String) {
        val webView = tab.webView ?: return
        if (query.isBlank()) {
            webView.clearMatches()
            tab.findCount = 0
            tab.findIndex = -1
            return
        }
        webView.findAllAsync(query)
    }

    fun findNext(tab: Tab, forward: Boolean) {
        tab.webView?.findNext(forward)
    }

    fun clearFind(tab: Tab) {
        tab.webView?.clearMatches()
        tab.findCount = 0
        tab.findIndex = -1
    }

    // ---------------------------------------------------------------------------------------
    // Memory
    // ---------------------------------------------------------------------------------------

    fun onTrimMemory(level: Int) {
        if (level < ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) return
        val active = activeTab
        val inactive = tabs.filter { it !== active && it.webView != null }
        if (inactive.isEmpty()) return
        Log.d(NAV_TAG, "releasing ${inactive.size} background WebView(s)")
        inactive.forEach { tab -> destroyWebView(tab) }
    }

    fun releaseAll() {
        sessionJob?.cancel()
        val snapshot = PersistedSession(
            tabs = tabs.filterNot { it.incognito }.map { PersistedTab(it.id, it.url, it.title) },
            activeId = activeTab?.takeIf { !it.incognito }?.id,
        )
        scope.launch { sessionRepository.save(snapshot) }
        tabs.forEach { destroyWebView(it) }
        tabs.clear()
        activeTabId = null
        isRestored = true
    }

    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    }
}
