package com.nimbus.browser.ui

import android.app.Application
import android.content.Context
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nimbus.browser.AppContainer
import com.nimbus.browser.NimbusApp
import com.nimbus.browser.browser.BrowserHost
import com.nimbus.browser.browser.Tab
import com.nimbus.browser.browser.TabManager
import com.nimbus.browser.data.DownloadItem
import com.nimbus.browser.data.model.Bookmark
import com.nimbus.browser.data.model.HistoryEntry
import com.nimbus.browser.data.model.HomePageMode
import com.nimbus.browser.data.model.SearchEngine
import com.nimbus.browser.data.model.Settings
import com.nimbus.browser.data.model.ThemeMode
import com.nimbus.browser.util.UrlUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Overlay {
    Browser,
    Bookmarks,
    History,
    Downloads,
    Settings,
}

data class BrowserSuggestion(
    val title: String,
    val url: String,
    val fromBookmarks: Boolean,
)

class BrowserViewModel(
    app: Application,
    private val container: AppContainer,
) : AndroidViewModel(app) {

    val tabManager: TabManager = container.tabManager

    val settings: StateFlow<Settings> = container.settings.settings
    val bookmarks: StateFlow<List<Bookmark>> = container.bookmarks.bookmarks
    val history: StateFlow<List<HistoryEntry>> = container.history.history

    val activeTab: Tab? get() = tabManager.activeTab
    val tabs get() = tabManager.tabs

    private val _overlay = MutableStateFlow(Overlay.Browser)
    val overlay: StateFlow<Overlay> = _overlay.asStateFlow()

    private val _findVisible = MutableStateFlow(false)
    val findVisible: StateFlow<Boolean> = _findVisible.asStateFlow()

    private val _findQuery = MutableStateFlow("")
    val findQuery: StateFlow<String> = _findQuery.asStateFlow()

    private val _downloads = MutableStateFlow<List<DownloadItem>>(emptyList())
    val downloads: StateFlow<List<DownloadItem>> = _downloads.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    var menuOpen by mutableStateOf(false)

    private var pendingExternalUrl: String? = null

    init {
        viewModelScope.launch {
            val restored = container.session.load()
            tabManager.restore(restored)
            openPendingExternal()
        }
    }

    /** Opens a link handed to the app by the system, after session restore has finished. */
    fun openExternal(url: String) {
        pendingExternalUrl = url
        openPendingExternal()
    }

    private fun openPendingExternal() {
        if (!tabManager.isRestored) return
        val url = pendingExternalUrl ?: return
        pendingExternalUrl = null
        tabManager.createTab(url = url, incognito = false, select = true)
    }

    // ---------------------------------------------------------------- lifecycle / host

    fun attachHost(host: BrowserHost, activityContext: Context) {
        tabManager.attachHost(host, activityContext)
    }

    fun detachHost() {
        tabManager.detachHost()
    }

    fun onPause() {
        tabManager.persistSession()
    }

    fun onTrimMemory(level: Int) {
        tabManager.onTrimMemory(level)
    }

    fun onDestroy(finishing: Boolean) {
        if (finishing) tabManager.releaseAll()
    }

    fun message(text: String) {
        _messages.tryEmit(text)
    }

    // ---------------------------------------------------------------- navigation

    fun submit(text: String) {
        val tab = tabManager.activeTab ?: tabManager.createTab()
        val query = text.trim()
        if (query.isEmpty()) return
        Log.d("NimbusNav", "submit(\"$query\") tab=${tab.id.take(8)}")
        val url = UrlUtils.normalize(query, settings.value.searchEngine.template)
        if (url.isBlank()) return
        Log.d("NimbusNav", "resolved -> $url")
        tabManager.navigate(tab.id, url)
        _overlay.value = Overlay.Browser
        closeFind()
    }

    fun submitInTab(tab: Tab, text: String) {
        val query = text.trim()
        if (query.isEmpty()) return
        val url = UrlUtils.normalize(query, settings.value.searchEngine.template)
        if (url.isBlank()) return
        tabManager.navigate(tab.id, url)
    }

    fun goHome() {
        tabManager.activeTab?.let { tabManager.goHome(it) }
        _overlay.value = Overlay.Browser
    }

    fun goBack() {
        tabManager.activeTab?.let { tabManager.goBack(it) }
    }

    fun goForward() {
        tabManager.activeTab?.let { tabManager.goForward(it) }
    }

    fun reload() {
        tabManager.activeTab?.let { tabManager.reload(it) }
    }

    fun reloadOrStop() {
        val tab = tabManager.activeTab ?: return
        if (tab.isLoading) tabManager.stopLoading(tab) else tabManager.reload(tab)
    }

    fun newTab(url: String? = null) {
        tabManager.createTab(url = url, incognito = false, select = true)
        _overlay.value = Overlay.Browser
        menuOpen = false
    }

    fun newIncognitoTab() {
        tabManager.createTab(url = null, incognito = true, select = true)
        _overlay.value = Overlay.Browser
        menuOpen = false
    }

    fun openInNewTab(url: String, incognito: Boolean = false) {
        val normalized = UrlUtils.normalize(url, settings.value.searchEngine.template)
        if (normalized.isBlank()) return
        tabManager.createTab(url = normalized, incognito = incognito, select = true)
        _overlay.value = Overlay.Browser
    }

    fun selectTab(tab: Tab) {
        tabManager.selectTab(tab)
    }

    fun closeTab(tab: Tab) {
        tabManager.closeTab(tab)
    }

    fun closeOthers(tab: Tab) {
        tabManager.closeOthers(tab)
    }

    fun duplicateTab(tab: Tab) {
        tabManager.duplicateTab(tab)
    }

    fun toggleDesktopMode() {
        tabManager.activeTab?.let { tabManager.toggleDesktopMode(it) }
        menuOpen = false
    }

    fun isDesktopMode(): Boolean = tabManager.isDesktopMode(tabManager.activeTab)

    fun shareActivePage() {
        val tab = tabManager.activeTab ?: return
        tabManager.host?.onSharePage(tab.url, tab.displayTitle)
        menuOpen = false
    }

    // ---------------------------------------------------------------- overlays

    fun showOverlay(target: Overlay) {
        if (target == Overlay.Downloads) refreshDownloads()
        _overlay.value = target
        menuOpen = false
    }

    fun closeOverlay() {
        _overlay.value = Overlay.Browser
    }

    fun suggestions(query: String): List<BrowserSuggestion> {
        val text = query.trim()
        if (text.isEmpty() || UrlUtils.isLikelyUrl(text)) return emptyList()
        val lower = text.lowercase()
        val bookmarkMatches = container.bookmarks.bookmarks.value
            .filter { it.title.lowercase().contains(lower) || it.url.lowercase().contains(lower) }
            .map { BrowserSuggestion(it.title, it.url, true) }
        val historyMatches = container.history.history.value
            .filter { it.title.lowercase().contains(lower) || it.url.lowercase().contains(lower) }
            .map { BrowserSuggestion(it.title, it.url, false) }
        return (bookmarkMatches + historyMatches).distinctBy { it.url }.take(6)
    }

    // ---------------------------------------------------------------- bookmarks

    fun isActiveBookmarked(): Boolean =
        container.bookmarks.isBookmarked(tabManager.activeTab?.url.orEmpty())

    fun toggleBookmark() {
        val tab = tabManager.activeTab ?: return
        val url = tab.url
        if (url.isBlank() || tab.isStartPage) {
            message("Open a page first")
            return
        }
        val existing = container.bookmarks.forUrl(url)
        viewModelScope.launch {
            if (existing != null) {
                container.bookmarks.remove(existing.id)
                message("Bookmark removed")
            } else {
                container.bookmarks.add(tab.displayTitle, url)
                message("Bookmark added")
            }
        }
        menuOpen = false
    }

    fun addBookmark(title: String, url: String, folder: String) {
        if (url.isBlank()) {
            message("Enter a URL")
            return
        }
        val normalized = UrlUtils.normalize(url, container.settings.snapshot().searchEngine.template)
        viewModelScope.launch {
            container.bookmarks.add(title, normalized, folder)
            message("Bookmark saved")
        }
    }

    fun updateBookmark(bookmark: Bookmark) {
        viewModelScope.launch {
            container.bookmarks.update(bookmark)
            message("Bookmark updated")
        }
    }

    fun removeBookmark(id: String) {
        viewModelScope.launch { container.bookmarks.remove(id) }
    }

    // ---------------------------------------------------------------- history

    fun removeHistoryEntry(id: String) {
        viewModelScope.launch { container.history.remove(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            container.history.clear()
            message("History cleared")
        }
    }

    fun openHistoryEntry(entry: HistoryEntry) {
        val tab = tabManager.activeTab ?: tabManager.createTab()
        tabManager.navigate(tab.id, entry.url)
        _overlay.value = Overlay.Browser
    }

    fun openBookmark(bookmark: Bookmark, newTab: Boolean = false) {
        if (newTab) {
            openInNewTab(bookmark.url)
        } else {
            val tab = tabManager.activeTab ?: tabManager.createTab()
            tabManager.navigate(tab.id, bookmark.url)
            _overlay.value = Overlay.Browser
        }
    }

    // ---------------------------------------------------------------- find in page

    fun openFind() {
        _findVisible.value = true
        _findQuery.value = ""
        tabManager.activeTab?.let { tabManager.clearFind(it) }
        menuOpen = false
    }

    fun closeFind() {
        _findVisible.value = false
        _findQuery.value = ""
        tabManager.activeTab?.let { tabManager.clearFind(it) }
    }

    fun setFindQuery(query: String) {
        _findQuery.value = query
        tabManager.activeTab?.let { tabManager.findInPage(it, query) }
    }

    fun findNext(forward: Boolean) {
        tabManager.activeTab?.let { tabManager.findNext(it, forward) }
    }

    // ---------------------------------------------------------------- downloads

    fun refreshDownloads() {
        viewModelScope.launch { _downloads.value = container.downloads.list() }
    }

    fun openDownload(item: DownloadItem) {
        if (!container.downloads.open(item)) message("No app can open this file")
    }

    fun removeDownload(item: DownloadItem) {
        container.downloads.remove(item.id)
        refreshDownloads()
    }

    fun displayNameFor(uri: android.net.Uri): String? = container.downloads.displayName(uri)

    // ---------------------------------------------------------------- settings

    fun setTheme(mode: ThemeMode) = container.settings.update { it.copy(theme = mode) }

    fun setHomepageMode(mode: HomePageMode) = container.settings.update { it.copy(homepageMode = mode) }

    fun setCustomHomepage(url: String) = container.settings.update {
        it.copy(customHomepage = url.trim(), homepageMode = HomePageMode.Custom)
    }

    fun setSearchEngine(engine: SearchEngine) = container.settings.update { it.copy(searchEngine = engine) }

    fun setJavaScript(enabled: Boolean) = container.settings.update { it.copy(javaScript = enabled) }

    fun setBlockPopups(enabled: Boolean) = container.settings.update { it.copy(blockPopups = enabled) }

    fun setBlockThirdPartyCookies(enabled: Boolean) = container.settings.update { it.copy(blockThirdPartyCookies = enabled) }

    fun setDesktopModeDefault(enabled: Boolean) = container.settings.update { it.copy(desktopMode = enabled) }

    fun setHttpsFirst(enabled: Boolean) = container.settings.update { it.copy(httpsFirst = enabled) }

    fun setTextZoom(percent: Int) = container.settings.update { it.copy(textZoom = percent.coerceIn(50, 200)) }

    fun clearBrowsingData(
        history: Boolean,
        cookies: Boolean,
        cache: Boolean,
        siteData: Boolean,
    ) {
        viewModelScope.launch {
            if (history) container.history.clear()
            if (cookies) {
                CookieManager.getInstance().removeAllCookies { CookieManager.getInstance().flush() }
            }
            if (siteData) {
                try {
                    WebStorage.getInstance().deleteAllData()
                } catch (_: Exception) {
                    // ignore
                }
            }
            if (cache) {
                tabManager.tabs.forEach { tab -> tab.webView?.clearCache(true) }
            }
            tabManager.tabs.forEach { tab -> tab.webView?.clearFormData() }
            message("Browsing data cleared")
        }
    }

    // ---------------------------------------------------------------- back

    /** Returns true when the event was consumed, false when the app should leave. */
    fun handleBack(): Boolean {
        if (menuOpen) {
            menuOpen = false
            return true
        }
        if (_overlay.value != Overlay.Browser) {
            _overlay.value = Overlay.Browser
            return true
        }
        if (_findVisible.value) {
            closeFind()
            return true
        }
        val tab = tabManager.activeTab ?: return false
        if (tab.webView?.canGoBack() == true) {
            tabManager.goBack(tab)
            return true
        }
        if (tabManager.tabs.size > 1) {
            tabManager.closeTab(tab)
            return true
        }
        // Last tab with no history: leaving the app is more predictable than an empty browser.
        return false
    }

    class Factory(private val app: NimbusApp) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return BrowserViewModel(app, app.container) as T
        }
    }
}
