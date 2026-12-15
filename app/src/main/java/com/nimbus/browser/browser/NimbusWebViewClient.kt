package com.nimbus.browser.browser

import android.graphics.Bitmap
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.SslError

class NimbusWebViewClient(
    private val manager: TabManager,
    private val tab: Tab,
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
        manager.shouldOverrideUrlLoading(tab, view, request.url.toString())

    @Suppress("DEPRECATION")
    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean =
        manager.shouldOverrideUrlLoading(tab, view, url)

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        manager.onPageStarted(tab, url.orEmpty())
    }

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        manager.onPageFinished(tab, url.orEmpty(), view)
    }

    override fun onReceivedTitle(view: WebView, title: String?) {
        super.onReceivedTitle(view, title)
        manager.onReceivedTitle(tab, title)
    }

    override fun onReceivedIcon(view: WebView, icon: Bitmap?) {
        super.onReceivedIcon(view, icon)
        if (icon != null) tab.favicon = icon
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError,
    ) {
        super.onReceivedError(view, request, error)
        if (request.isForMainFrame) {
            manager.onMainFrameError(
                tab = tab,
                view = view,
                url = request.url.toString(),
                errorCode = error.errorCode,
                description = error.description?.toString().orEmpty(),
            )
        }
    }

    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
        handler.cancel()
        manager.onSslError(tab, view, error.url ?: tab.url, error.primaryError)
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean =
        manager.onRenderProcessGone(tab)

    override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
        super.doUpdateVisitedHistory(view, url, isReload)
        manager.updateNavigation(tab)
        if (!url.isNullOrBlank()) tab.url = url
    }
}
