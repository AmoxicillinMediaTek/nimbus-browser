package com.nimbus.browser.browser

import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.GeolocationPermissions
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView

class NimbusChromeClient(
    private val manager: TabManager,
    private val tab: Tab,
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView, newProgress: Int) {
        manager.onProgress(tab, view, newProgress)
    }

    override fun onReceivedTitle(view: WebView, title: String?) {
        manager.onReceivedTitle(tab, title)
    }

    override fun onReceivedIcon(view: WebView, icon: Bitmap?) {
        if (icon != null) tab.favicon = icon
    }

    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
        val host = manager.host
        if (host == null) {
            callback.onCustomViewHidden()
            return
        }
        host.onShowCustomView(view, callback)
    }

    override fun onHideCustomView() {
        manager.host?.onHideCustomView()
    }

    override fun onCreateWindow(
        view: WebView,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message,
    ): Boolean = manager.onCreateWindow(tab, resultMsg, isUserGesture)

    override fun onPermissionRequest(request: PermissionRequest) {
        val host = manager.host
        if (host == null) {
            try {
                request.deny()
            } catch (_: Exception) {
                // ignored
            }
            return
        }
        host.onWebPermissionRequest(request)
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String,
        callback: GeolocationPermissions.Callback,
    ) {
        val host = manager.host
        if (host == null) {
            callback.invoke(origin, false, false)
        } else {
            host.onGeolocationPrompt(origin, callback)
        }
    }

    override fun onShowFileChooser(
        webView: WebView,
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: FileChooserParams,
    ): Boolean {
        val host = manager.host ?: return false
        host.onFileChooser(filePathCallback, fileChooserParams)
        return true
    }

    override fun onJsAlert(view: WebView, url: String, message: String, result: JsResult): Boolean {
        val host = manager.host
        if (host == null) {
            result.confirm()
            return true
        }
        host.onJsAlert(url, message)
        result.confirm()
        return true
    }

    override fun onJsConfirm(view: WebView, url: String, message: String, result: JsResult): Boolean {
        val host = manager.host
        if (host == null) {
            result.cancel()
            return true
        }
        host.onJsConfirm(url, message) { confirmed ->
            if (confirmed) result.confirm() else result.cancel()
        }
        return true
    }

    override fun onJsPrompt(
        view: WebView,
        url: String,
        message: String,
        defaultValue: String?,
        result: JsPromptResult,
    ): Boolean {
        val host = manager.host
        if (host == null) {
            result.cancel()
            return true
        }
        host.onJsPrompt(url, message, defaultValue ?: "") { value ->
            if (value == null) result.cancel() else result.confirm(value)
        }
        return true
    }

    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean = true
}
