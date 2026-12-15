package com.nimbus.browser.browser

import android.net.Uri
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient

/**
 * Everything the WebView layer needs from the Activity: window-level UI, runtime permissions,
 * intents and system dialogs. Implemented by MainActivity.
 */
interface BrowserHost {
    fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onHideCustomView()
    fun onFileChooser(callback: ValueCallback<Array<Uri>>, params: WebChromeClient.FileChooserParams)
    fun onWebPermissionRequest(request: PermissionRequest)
    fun onGeolocationPrompt(origin: String, callback: GeolocationPermissions.Callback)
    fun onDownloadRequest(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long,
        pageTitle: String,
        cookie: String?,
    )

    /** Returns true when the URI was handed to another app. */
    fun onExternalUri(uri: Uri): Boolean
    fun onSharePage(url: String, title: String)
    fun onJsAlert(url: String, message: String)
    fun onJsConfirm(url: String, message: String, onResult: (Boolean) -> Unit)
    fun onJsPrompt(url: String, message: String, defaultValue: String, onResult: (String?) -> Unit)
    fun onFindResultChanged(found: Int, total: Int)
}
