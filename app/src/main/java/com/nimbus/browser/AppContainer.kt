package com.nimbus.browser

import android.content.Context
import com.nimbus.browser.browser.TabManager
import com.nimbus.browser.data.BookmarkRepository
import com.nimbus.browser.data.DownloadsRepository
import com.nimbus.browser.data.HistoryRepository
import com.nimbus.browser.data.SessionRepository
import com.nimbus.browser.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container. One instance per process, created by [NimbusApp]. */
class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext

    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settings = SettingsRepository(appContext, scope)
    val bookmarks = BookmarkRepository(appContext, scope)
    val history = HistoryRepository(appContext, scope)
    val session = SessionRepository(appContext, scope)
    val downloads = DownloadsRepository(appContext)

    val tabManager = TabManager(
        appContext = appContext,
        settingsRepository = settings,
        historyRepository = history,
        sessionRepository = session,
        scope = scope,
    )
}
