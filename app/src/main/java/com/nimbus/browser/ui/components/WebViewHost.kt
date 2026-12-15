package com.nimbus.browser.ui.components

import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.nimbus.browser.browser.TabManager

/**
 * Hosts the single attached WebView. The tab strip swaps the child of a stable FrameLayout, which
 * keeps every tab's WebView alive (and un-reloaded) while switching.
 */
@Composable
fun WebViewHost(manager: TabManager, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val frame = remember {
        FrameLayout(context).apply { setBackgroundColor(android.graphics.Color.TRANSPARENT) }
    }

    AndroidView(
        factory = { frame },
        modifier = modifier.fillMaxSize().background(Color.Transparent),
    )

    val activeId = manager.activeTabId
    val generation = manager.webViewGeneration
    val startPage = manager.activeTab?.showStartPage ?: true

    LaunchedEffect(activeId, generation, startPage) {
        manager.syncActiveWebView(frame)
    }

    DisposableEffect(Unit) {
        onDispose {
            while (frame.childCount > 0) {
                frame.removeViewAt(0)
            }
        }
    }
}
