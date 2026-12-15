package com.nimbus.browser.ui.components

import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.nimbus.browser.browser.Tab
import com.nimbus.browser.browser.TabManager

/**
 * Attaches the tab's WebView (owned by [TabManager]) to the window. The AndroidView wrapper is
 * keyed by the tab id, so switching tabs swaps the attached view without creating or destroying
 * any WebView: the manager keeps one instance per tab and hands the same view back.
 */
@Composable
fun WebViewHost(
    manager: TabManager,
    tab: Tab,
    modifier: Modifier = Modifier,
) {
    key(tab.id, tab.webViewEpoch) {
        AndroidView(
            factory = { manager.webViewFor(tab) },
            modifier = modifier.fillMaxSize(),
            onRelease = { view -> (view.parent as? ViewGroup)?.removeView(view) },
        )
    }
}
