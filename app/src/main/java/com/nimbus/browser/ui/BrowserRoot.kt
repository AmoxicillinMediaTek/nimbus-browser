package com.nimbus.browser.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nimbus.browser.BuildConfig
import com.nimbus.browser.browser.Tab
import com.nimbus.browser.data.model.ThemeMode
import com.nimbus.browser.ui.components.BrowserToolbar
import com.nimbus.browser.ui.components.EmptyState
import com.nimbus.browser.ui.components.FindBar
import com.nimbus.browser.ui.components.IconKind
import com.nimbus.browser.ui.components.LoadingBar
import com.nimbus.browser.ui.components.MenuIconAction
import com.nimbus.browser.ui.components.MenuRow
import com.nimbus.browser.ui.components.NimbusDivider
import com.nimbus.browser.ui.components.NimbusPrimaryButton
import com.nimbus.browser.ui.components.NimbusSwitch
import com.nimbus.browser.ui.components.NimbusText
import com.nimbus.browser.ui.components.TabStrip
import com.nimbus.browser.ui.components.WebViewHost
import com.nimbus.browser.ui.screens.BookmarksScreen
import com.nimbus.browser.ui.screens.DownloadsScreen
import com.nimbus.browser.ui.screens.ErrorPage
import com.nimbus.browser.ui.screens.HistoryScreen
import com.nimbus.browser.ui.screens.SettingsScreen
import com.nimbus.browser.ui.screens.StartPage
import com.nimbus.browser.ui.theme.NimbusTheme
import com.nimbus.browser.util.UrlUtils

@Composable
fun BrowserRoot(
    vm: BrowserViewModel,
    onDarkThemeChanged: (Boolean) -> Unit,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val overlay by vm.overlay.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val findVisible by vm.findVisible.collectAsStateWithLifecycle()
    val findQuery by vm.findQuery.collectAsStateWithLifecycle()

    val dark = when (settings.theme) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }

    NimbusTheme(darkTheme = dark) {
        val colors = NimbusTheme.colors
        val context = LocalContext.current

        LaunchedEffect(dark) { onDarkThemeChanged(dark) }

        LaunchedEffect(Unit) {
            vm.messages.collect { message ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }

        LaunchedEffect(colors.background) {
            vm.tabManager.setChromeBackground(colors.background.toArgb())
        }

        val activeTab = vm.activeTab
        val tabs = vm.tabs

        var lastOverlay by remember { mutableStateOf(Overlay.Browser) }
        LaunchedEffect(overlay) {
            if (overlay != Overlay.Browser) lastOverlay = overlay
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding(),
            ) {
                TabStrip(
                    tabs = tabs,
                    activeTabId = vm.tabManager.activeTabId,
                    onSelect = { vm.selectTab(it) },
                    onClose = { vm.closeTab(it) },
                    onNewTab = { vm.newTab() },
                    onDuplicate = { vm.duplicateTab(it) },
                    onCloseOthers = { vm.closeOthers(it) },
                )

                BrowserToolbar(
                    currentUrl = activeTab?.url.orEmpty(),
                    isLoading = activeTab?.isLoading == true,
                    secure = UrlUtils.isSecure(activeTab?.url.orEmpty()),
                    menuOpen = vm.menuOpen,
                    onHome = { vm.goHome() },
                    onMenuClick = { vm.menuOpen = true },
                    onMenuDismiss = { vm.menuOpen = false },
                    menuContent = { BrowserMenu(vm = vm, tab = activeTab) },
                    onSubmit = { vm.submit(it) },
                    onReloadOrStop = { vm.reloadOrStop() },
                    suggestions = { query -> vm.suggestions(query) },
                    onSuggestion = { url -> vm.submit(url) },
                )

                if (activeTab?.isLoading == true) {
                    LoadingBar(progress = activeTab.progress)
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(colors.surface),
                    )
                }

                AnimatedVisibility(visible = findVisible, enter = fadeIn(), exit = fadeOut()) {
                    FindBar(
                        query = findQuery,
                        resultText = when {
                            findQuery.isBlank() -> ""
                            (activeTab?.findCount ?: 0) > 0 ->
                                "${(activeTab?.findIndex ?: 0) + 1}/${activeTab?.findCount ?: 0}"
                            else -> "0/0"
                        },
                        onQueryChange = { vm.setFindQuery(it) },
                        onPrevious = { vm.findNext(false) },
                        onNext = { vm.findNext(true) },
                        onClose = { vm.closeFind() },
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    when {
                        activeTab == null && !vm.tabManager.isRestored -> Box(
                            Modifier
                                .fillMaxSize()
                                .background(colors.background),
                        )

                        activeTab == null -> NoTabsView(
                            onNewTab = { vm.newTab() },
                            onIncognito = { vm.newIncognitoTab() },
                        )

                        activeTab.showStartPage -> StartPage(
                            incognito = activeTab.incognito,
                            bookmarks = bookmarks,
                            onSubmit = { vm.submit(it) },
                            onOpenBookmark = { vm.openBookmark(it) },
                            onManageBookmarks = { vm.showOverlay(Overlay.Bookmarks) },
                        )

                        else -> {
                            WebViewHost(manager = vm.tabManager, modifier = Modifier.fillMaxSize())
                            val error = activeTab.pageError
                            if (error != null) {
                                ErrorPage(
                                    error = error,
                                    onRetry = { vm.tabManager.retry(activeTab) },
                                    onGoBack = {
                                        if (!vm.handleBack()) vm.goHome()
                                    },
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = overlay != Overlay.Browser,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    when (lastOverlay) {
                        Overlay.Bookmarks -> BookmarksScreen(
                            bookmarks = bookmarks,
                            onBack = { vm.closeOverlay() },
                            onOpen = { vm.openBookmark(it) },
                            onOpenNewTab = { vm.openBookmark(it, newTab = true) },
                            onAdd = { title, url, folder -> vm.addBookmark(title, url, folder) },
                            onUpdate = { vm.updateBookmark(it) },
                            onDelete = { vm.removeBookmark(it) },
                        )

                        Overlay.History -> HistoryScreen(
                            history = history,
                            onBack = { vm.closeOverlay() },
                            onOpen = { vm.openHistoryEntry(it) },
                            onDelete = { vm.removeHistoryEntry(it) },
                            onClearAll = { vm.clearHistory() },
                        )

                        Overlay.Downloads -> DownloadsScreen(
                            items = downloads,
                            onBack = { vm.closeOverlay() },
                            onOpen = { vm.openDownload(it) },
                            onDelete = { vm.removeDownload(it) },
                            onRefresh = { vm.refreshDownloads() },
                        )

                        Overlay.Settings -> SettingsScreen(
                            settings = settings,
                            versionName = BuildConfig.VERSION_NAME,
                            onBack = { vm.closeOverlay() },
                            onTheme = { vm.setTheme(it) },
                            onHomepageMode = { vm.setHomepageMode(it) },
                            onCustomHomepage = { vm.setCustomHomepage(it) },
                            onSearchEngine = { vm.setSearchEngine(it) },
                            onJavaScript = { vm.setJavaScript(it) },
                            onBlockPopups = { vm.setBlockPopups(it) },
                            onBlockThirdPartyCookies = { vm.setBlockThirdPartyCookies(it) },
                            onDesktopMode = { vm.setDesktopModeDefault(it) },
                            onHttpsFirst = { vm.setHttpsFirst(it) },
                            onTextZoom = { vm.setTextZoom(it) },
                            onClearData = { h, c, cache, site ->
                                vm.clearBrowsingData(h, c, cache, site)
                            },
                        )

                        Overlay.Browser -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun NoTabsView(onNewTab: () -> Unit, onIncognito: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyState(
            icon = IconKind.Globe,
            title = "No tabs open",
            message = "Open a new tab to start browsing.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NimbusPrimaryButton(text = "New tab", onClick = onNewTab)
            NimbusPrimaryButton(text = "Incognito", onClick = onIncognito, filled = false)
        }
    }
}

@Composable
private fun BrowserMenu(vm: BrowserViewModel, tab: Tab?) {
    val colors = NimbusTheme.colors
    val bookmarked = vm.isActiveBookmarked()
    val desktop = vm.isDesktopMode()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MenuIconAction(
            icon = IconKind.Back,
            label = "Back",
            onClick = {
                vm.menuOpen = false
                vm.goBack()
            },
        )
        MenuIconAction(
            icon = IconKind.Forward,
            label = "Forward",
            onClick = {
                vm.menuOpen = false
                vm.goForward()
            },
        )
        MenuIconAction(
            icon = IconKind.Reload,
            label = "Reload",
            onClick = {
                vm.menuOpen = false
                vm.reload()
            },
        )
        MenuIconAction(
            icon = if (bookmarked) IconKind.StarFilled else IconKind.Star,
            label = if (bookmarked) "Saved" else "Bookmark",
            onClick = { vm.toggleBookmark() },
        )
    }

    NimbusDivider(Modifier.padding(vertical = 6.dp))

    MenuRow(label = "New tab", icon = IconKind.Plus, onClick = { vm.newTab() })
    MenuRow(label = "New incognito tab", icon = IconKind.Incognito, onClick = { vm.newIncognitoTab() })
    MenuRow(label = "Bookmarks", icon = IconKind.Bookmark, onClick = { vm.showOverlay(Overlay.Bookmarks) })
    MenuRow(label = "History", icon = IconKind.History, onClick = { vm.showOverlay(Overlay.History) })
    MenuRow(label = "Downloads", icon = IconKind.Download, onClick = { vm.showOverlay(Overlay.Downloads) })
    MenuRow(label = "Find in page", icon = IconKind.Find, onClick = { vm.openFind() })
    MenuRow(
        label = "Desktop site",
        icon = IconKind.Desktop,
        onClick = { vm.toggleDesktopMode() },
        tint = colors.text,
        trailing = {
            NimbusSwitch(checked = desktop, onCheckedChange = { vm.toggleDesktopMode() })
        },
    )
    MenuRow(
        label = "Share",
        icon = IconKind.Share,
        onClick = { vm.shareActivePage() },
        tint = if (tab == null || tab.url.isBlank()) colors.textTertiary else colors.text,
    )

    NimbusDivider(Modifier.padding(vertical = 6.dp))
    MenuRow(label = "Settings", icon = IconKind.Settings, onClick = { vm.showOverlay(Overlay.Settings) })
}
