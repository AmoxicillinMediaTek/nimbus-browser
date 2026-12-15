package com.nimbus.browser.browser

import android.graphics.Bitmap
import android.net.http.SslError
import android.util.Log
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient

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

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError,
    ) {
        super.onReceivedError(view, request, error)
        if (!request.isForMainFrame) return
        Log.d("NimbusNav", "onReceivedError isForMainFrame=true code=${error.errorCode}")
        manager.onMainFrameError(
            tab = tab,
            view = view,
            url = request.url.toString(),
            errorCode = error.errorCode,
            description = error.description?.toString().orEmpty(),
        )
    }

    override fun onReceivedHttpError(
        view: WebView,
        request: WebResourceRequest,
        errorResponse: WebResourceResponse,
    ) {
        super.onReceivedHttpError(view, request, errorResponse)
        if (!request.isForMainFrame) return
        manager.onHttpError(
            tab = tab,
            view = view,
            url = request.url.toString(),
            statusCode = errorResponse.statusCode,
            reason = errorResponse.reasonPhrase.orEmpty(),
        )
    }

    override fun onReceivedSslError(
        view: WebView?,
        handler: SslErrorHandler?,
        error: SslError?,
    ) {
        handler?.cancel()
        if (view != null && error != null) {
            manager.onSslError(tab, view, error.url ?: tab.url, error.primaryError)
        }
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean =
        manager.onRenderProcessGone(tab)

    override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
        super.doUpdateVisitedHistory(view, url, isReload)
        manager.updateNavigation(tab)
        if (!url.isNullOrBlank()) tab.url = url
    }
}
