package com.nimbus.browser.browser

import android.annotation.SuppressLint
import android.content.ComponentCallbacks2
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslError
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

/**
 * Owns the tab list and every WebView. Only the active tab is attached to a container; the rest
 * keep their state and are destroyed when the system is short on memory.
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

    /** Bumped when the active tab's WebView appears/disappears, so Compose can re-attach it. */
    var webViewGeneration by mutableStateOf(0)
        private set

    var isRestored by mutableStateOf(false)
        private set

    private var backgroundArgb: Int = 0xFFFFFFFF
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

    fun setChromeBackground(argb: Int) {
        backgroundArgb = argb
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
        ensureWebView(tab)
        refreshCookiePolicy()
        webViewGeneration++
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
            if (next != null) ensureWebView(next)
        }
        refreshCookiePolicy()
        webViewGeneration++
        scheduleSessionSave()
    }

    fun closeOthers(tab: Tab) {
        val others = tabs.filter { it.id != tab.id }
        others.forEach { destroyWebView(it) }
        tabs.removeAll(others)
        if (!tabs.contains(tab)) tabs.add(tab)
        activeTabId = tab.id
        ensureWebView(tab)
        refreshCookiePolicy()
        webViewGeneration++
        scheduleSessionSave()
    }

    fun duplicateTab(tab: Tab): Tab =
        createTab(url = if (tab.showStartPage) null else tab.url, incognito = tab.incognito, select = true)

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
        ensureWebView(current)
        webViewGeneration++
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

    fun loadUrl(tab: Tab, rawInput: String) {
        val settings = settingsRepository.snapshot()
        var target = UrlUtils.normalize(rawInput, settings.searchEngine.template)
        if (target.isBlank()) return
        tab.pageError = null
        tab.pendingHttpsFallback = null
        if (settings.httpsFirst &&
            target.startsWith("http://", ignoreCase = true) &&
            !UrlUtils.isLocalHost(target)
        ) {
            tab.pendingHttpsFallback = target
            target = UrlUtils.upgradeToHttps(target)
        }
        tab.showStartPage = false
        tab.url = target
        tab.title = ""
        tab.favicon = null
        tab.hasLoadedContent = true
        tab.isLoading = true
        val webView = ensureWebView(tab)
        webView?.loadUrl(target)
        if (tab.id == activeTabId) webViewGeneration++
        scheduleSessionSave()
    }

    fun goHome(tab: Tab) {
        val settings = settingsRepository.snapshot()
        tab.pageError = null
        val homeUrl = settings.homepageUrl
        if (homeUrl.isBlank()) {
            tab.showStartPage = true
            tab.url = ""
            tab.title = ""
            tab.favicon = null
            tab.canGoBack = false
            tab.canGoForward = false
            tab.isLoading = false
            tab.progress = 0f
            tab.hasLoadedContent = false
            tab.webView?.onPause()
            if (tab.id == activeTabId) webViewGeneration++
            scheduleSessionSave()
        } else {
            loadUrl(tab, homeUrl)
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
        tab.pageError = null
        val webView = tab.webView
        if (webView != null) {
            webView.reload()
            return
        }
        if (tab.showStartPage || tab.url.isBlank()) return
        tab.hasLoadedContent = false
        ensureWebView(tab)
        if (tab.id == activeTabId) webViewGeneration++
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
        tab.pageError = null
        if (tab.url.isBlank()) {
            goHome(tab)
            return
        }
        val existing = tab.webView
        if (existing != null) {
            existing.loadUrl(tab.url)
        } else {
            tab.hasLoadedContent = false
            ensureWebView(tab)
        }
        if (tab.id == activeTabId) webViewGeneration++
    }

    fun shouldOverrideUrlLoading(tab: Tab, view: WebView, url: String): Boolean {
        if (url.isBlank()) return false
        if (url.startsWith("about:", ignoreCase = true)) {
            tab.url = url
            return false
        }
        if (UrlUtils.isHttpUrl(url)) {
            val settings = settingsRepository.snapshot()
            if (settings.httpsFirst && url.startsWith("http://", ignoreCase = true) && !UrlUtils.isLocalHost(url)) {
                val upgraded = UrlUtils.upgradeToHttps(url)
                tab.pendingHttpsFallback = url
                view.loadUrl(upgraded)
                return true
            }
            tab.url = url
            return false
        }
        if (url.startsWith("javascript:", ignoreCase = true) ||
            url.startsWith("data:", ignoreCase = true) ||
            url.startsWith("blob:", ignoreCase = true)
        ) {
            return false
        }
        val uri = try {
            Uri.parse(url)
        } catch (_: Exception) {
            return true
        }
        val host = host ?: return false
        return try {
            host.onExternalUri(uri)
        } catch (_: Exception) {
            true
        }
    }

    // ---------------------------------------------------------------------------------------
    // WebView lifecycle
    // ---------------------------------------------------------------------------------------

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(tab: Tab): WebView {
        val webView = WebView(webContext)
        webView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        webView.setBackgroundColor(backgroundArgb)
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

        val saved = tab.savedState
        var restoreFailed = false
        if (saved != null) {
            val restored = try {
                webView.restoreState(saved)
            } catch (_: Exception) {
                null
            } finally {
                tab.savedState = null
            }
            restoreFailed = restored == null
        }
        if (restoreFailed) tab.hasLoadedContent = false
        if (!tab.showStartPage && !tab.hasLoadedContent && tab.url.isNotBlank()) {
            tab.hasLoadedContent = true
            tab.isLoading = true
            webView.loadUrl(tab.url)
        }
        tab.webView = webView
        webViewGeneration++
        return webView
    }

    private fun ensureWebView(tab: Tab): WebView? {
        if (tab.showStartPage) return tab.webView
        tab.webView?.let { return it }
        return createWebView(tab)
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
        ws.useWideViewPort = desktop
        ws.loadWithOverviewMode = desktop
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
        webView.setBackgroundColor(backgroundArgb)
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
        webViewGeneration++
    }

    /** Attaches the active tab's WebView and detaches everything else. */
    fun syncActiveWebView(container: ViewGroup) {
        val active = activeTab
        val target = active?.takeIf { !it.showStartPage }?.webView
        for (index in container.childCount - 1 downTo 0) {
            val child = container.getChildAt(index)
            if (child !== target) container.removeViewAt(index)
        }
        if (target != null) {
            val parent = target.parent
            if (parent is ViewGroup && parent !== container) parent.removeView(target)
            if (target.parent == null) {
                container.addView(
                    target,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            }
            target.onResume()
        }
        tabs.forEach { tab ->
            if (tab !== active) tab.webView?.onPause()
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
        if (url.isNotBlank() && !url.startsWith("about:", ignoreCase = true)) tab.url = url
        tab.isLoading = true
        tab.progress = 0.05f
        tab.pageError = null
        updateNavigation(tab)
        scheduleSessionSave()
    }

    fun onPageFinished(tab: Tab, url: String, view: WebView) {
        tab.isLoading = false
        tab.progress = 1f
        if (tab.title.isBlank()) {
            tab.title = view.title.orEmpty()
        }
        if (url.isNotBlank() && !url.startsWith("about:", ignoreCase = true)) tab.url = url
        updateNavigation(tab)
        if (!tab.incognito) {
            val title = tab.title
            val pageUrl = tab.url
            scope.launch { historyRepository.record(title, pageUrl) }
        }
        scheduleSessionSave()
    }

    fun onReceivedTitle(tab: Tab, title: String?) {
        if (!title.isNullOrBlank()) tab.title = title
    }

    fun onProgress(tab: Tab, progress: Int) {
        tab.progress = (progress / 100f).coerceIn(0f, 1f)
        tab.isLoading = progress < 100
    }

    fun updateNavigation(tab: Tab) {
        val webView = tab.webView
        tab.canGoBack = webView?.canGoBack() ?: false
        tab.canGoForward = webView?.canGoForward() ?: false
    }

    fun onMainFrameError(tab: Tab, view: WebView, url: String, errorCode: Int, description: String) {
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
        tab.pageError = PageError(
            kind = if (offline) PageErrorKind.Offline else PageErrorKind.Network,
            title = if (offline) "Can't reach this page" else "This page didn't load",
            message = if (offline) {
                "Check your internet connection and try again. If you're online, the site may be temporarily unavailable."
            } else {
                description.ifBlank { "The page could not be loaded." }
            },
            url = url,
            detail = description,
        )
    }

    fun onSslError(tab: Tab, view: WebView, url: String, primaryError: Int) {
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
        tab.pageError = PageError(
            kind = PageErrorKind.Ssl,
            title = "Your connection is not private",
            message = message,
            url = url,
            canRetry = false,
        )
    }

    fun onRenderProcessGone(tab: Tab): Boolean {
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
        tab.pageError = PageError(
            kind = PageErrorKind.Renderer,
            title = "Something went wrong",
            message = "The page stopped responding. Reload it to continue.",
            url = tab.url,
        )
        webViewGeneration++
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
        tabs.forEach { tab ->
            if (tab === active) return@forEach
            val webView = tab.webView ?: return@forEach
            val bundle = Bundle()
            try {
                webView.saveState(bundle)
                tab.savedState = bundle
            } catch (_: Exception) {
                tab.savedState = null
            }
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
            tab.webView = null
            tab.isLoading = false
            tab.progress = 0f
            updateNavigation(tab)
            webViewGeneration++
        }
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
