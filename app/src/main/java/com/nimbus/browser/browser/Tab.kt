package com.nimbus.browser.browser

import android.graphics.Bitmap
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nimbus.browser.util.UrlUtils
import java.util.UUID

/**
 * One browser tab. Holds Compose state so the strip and toolbar recompose on their own, plus the
 * (lazily created) WebView that belongs to this tab. Only the active tab's WebView is attached.
 */
class Tab(
    val id: String = UUID.randomUUID().toString(),
    val incognito: Boolean = false,
    initialUrl: String? = null,
) {
    var url by mutableStateOf(initialUrl.orEmpty())
    var title by mutableStateOf("")
    var favicon by mutableStateOf<Bitmap?>(null)
    var isLoading by mutableStateOf(!initialUrl.isNullOrBlank())
    var progress by mutableStateOf(0f)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)

    /** True while the built-in Compose start page is shown instead of the WebView. */
    var isStartPage by mutableStateOf(initialUrl.isNullOrBlank())

    var desktopOverride by mutableStateOf<Boolean?>(null)
    var findIndex by mutableStateOf(-1)
    var findCount by mutableStateOf(0)

    /** Set while an https-first upgrade is in flight, so a failure can fall back to http. */
    var pendingHttpsFallback: String? = null

    /** URL waiting for its WebView to be created; loaded right after creation. */
    internal var pendingUrl: String? = initialUrl?.takeIf { it.isNotBlank() }

    /** True while the WebView shows the generated "page failed" document. */
    internal var isErrorPage: Boolean = false

    /** Address that produced the generated error document, if any. */
    internal var errorPageUrl: String? = null

    internal var webView: WebView? = null

    /** Bumped when the WebView must be replaced (renderer crash), so the host re-creates it. */
    internal var webViewEpoch by mutableStateOf(0)

    val displayTitle: String
        get() = when {
            title.isNotBlank() -> title
            url.isNotBlank() -> UrlUtils.hostLabel(url).ifBlank { "New tab" }
            incognito -> "Incognito"
            else -> "New tab"
        }
}
