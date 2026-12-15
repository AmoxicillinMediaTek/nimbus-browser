package com.nimbus.browser.browser

import android.graphics.Bitmap
import android.os.Bundle
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nimbus.browser.util.UrlUtils
import java.util.UUID

enum class PageErrorKind {
    Offline,
    Ssl,
    Network,
    Renderer,
}

data class PageError(
    val kind: PageErrorKind,
    val title: String,
    val message: String,
    val url: String,
    val canRetry: Boolean = true,
    val detail: String = "",
)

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
    var showStartPage by mutableStateOf(initialUrl.isNullOrBlank())
    var pageError by mutableStateOf<PageError?>(null)
    var desktopOverride by mutableStateOf<Boolean?>(null)
    var findIndex by mutableStateOf(-1)
    var findCount by mutableStateOf(0)

    /** True once a URL has ever been handed to the WebView (so lazy restore knows to load). */
    var hasLoadedContent: Boolean = !initialUrl.isNullOrBlank()

    /** Set while an https-first upgrade is in flight, so a failure can fall back to http. */
    var pendingHttpsFallback: String? = null

    internal var webView: WebView? = null
    internal var savedState: Bundle? = null

    val displayTitle: String
        get() = when {
            title.isNotBlank() -> title
            url.isNotBlank() -> UrlUtils.hostLabel(url).ifBlank { "New tab" }
            incognito -> "Incognito"
            else -> "New tab"
        }
}
