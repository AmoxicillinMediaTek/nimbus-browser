package com.nimbus.browser

import android.Manifest
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.nimbus.browser.browser.BrowserHost
import com.nimbus.browser.data.SettingsRepository
import com.nimbus.browser.ui.BrowserRoot
import com.nimbus.browser.ui.BrowserViewModel
import com.nimbus.browser.util.UrlUtils

class MainActivity : ComponentActivity(), BrowserHost {

    private val app: NimbusApp get() = application as NimbusApp
    private val vm: BrowserViewModel by viewModels { BrowserViewModel.Factory(app) }

    private var fullScreenView by mutableStateOf<View?>(null)
    private var fullScreenCallback: WebChromeClient.CustomViewCallback? = null
    private val fullScreenContainer: FrameLayout by lazy { FrameLayout(this) }

    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingPermissionRequest: PermissionRequest? = null
    private var pendingGeolocation: Pair<String, GeolocationPermissions.Callback>? = null
    private var pendingDownload: DownloadRequest? = null

    private class DownloadRequest(
        val url: String,
        val userAgent: String?,
        val mimeType: String,
        val fileName: String,
        val cookie: String?,
    )

    // ---------------------------------------------------------------------------------------
    // Activity result launchers (registered at construction time)
    // ---------------------------------------------------------------------------------------

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = pendingFileCallback
            pendingFileCallback = null
            if (callback == null) return@registerForActivityResult
            val uris = try {
                WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            } catch (_: Exception) {
                null
            }
            try {
                callback.onReceiveValue(uris)
            } catch (_: Exception) {
                // page went away
            }
        }

    private val permissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            val request = pendingPermissionRequest
            pendingPermissionRequest = null
            if (request != null) {
                val granted = grants.isNotEmpty() && grants.values.all { it }
                try {
                    if (granted) request.grant(request.resources) else request.deny()
                } catch (_: Exception) {
                    // request already finished
                }
            }

            val geo = pendingGeolocation
            pendingGeolocation = null
            if (geo != null) {
                val granted = grants.values.any { it }
                try {
                    geo.second.invoke(geo.first, granted, false)
                } catch (_: Exception) {
                    // ignore
                }
            }
        }

    private val storageLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val download = pendingDownload
            pendingDownload = null
            if (granted && download != null) {
                startDownload(download)
            } else if (!granted) {
                toast("Storage permission is needed to save downloads")
            }
        }

    // ---------------------------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyWindowTheme(SettingsRepository.isDarkAtStart(this))

        vm.attachHost(this, this)
        setContent {
            Box(Modifier.fillMaxSize()) {
                BrowserRoot(vm) { dark -> applyWindowTheme(dark) }
                if (fullScreenView != null) {
                    AndroidView(
                        factory = { fullScreenContainer },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (fullScreenView != null) {
                        dismissFullscreen(notifyWebView = true)
                        return
                    }
                    if (!vm.handleBack()) {
                        finish()
                    }
                }
            },
        )

        intent?.let { handleViewIntent(it) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    private fun handleViewIntent(intent: Intent) {
        if (intent.action != Intent.ACTION_VIEW) return
        val data = intent.data?.toString().orEmpty()
        if (data.startsWith("http://", ignoreCase = true) || data.startsWith("https://", ignoreCase = true)) {
            vm.openExternal(data)
        }
    }

    override fun onPause() {
        super.onPause()
        vm.onPause()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        vm.onTrimMemory(level)
    }

    override fun onDestroy() {
        vm.detachHost()
        vm.onDestroy(isFinishing)
        super.onDestroy()
    }

    private fun applyWindowTheme(dark: Boolean) {
        window.setBackgroundDrawable(
            ColorDrawable(if (dark) 0xFF0E1014.toInt() else 0xFFF4F5F8.toInt()),
        )
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }

    // ---------------------------------------------------------------------------------------
    // BrowserHost: window-level UI
    // ---------------------------------------------------------------------------------------

    override fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (fullScreenView != null) {
            try {
                callback.onCustomViewHidden()
            } catch (_: Exception) {
                // ignore
            }
            return
        }
        fullScreenContainer.setBackgroundColor(Color.BLACK)
        (view.parent as? ViewGroup)?.removeView(view)
        fullScreenContainer.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        fullScreenCallback = callback
        fullScreenView = view
        window.decorView.keepScreenOn = true
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onHideCustomView() {
        dismissFullscreen(notifyWebView = false)
    }

    private fun dismissFullscreen(notifyWebView: Boolean) {
        val view = fullScreenView ?: return
        fullScreenContainer.removeView(view)
        fullScreenView = null
        val callback = fullScreenCallback
        fullScreenCallback = null
        if (notifyWebView) {
            try {
                callback?.onCustomViewHidden()
            } catch (_: Exception) {
                // ignore
            }
        }
        window.decorView.keepScreenOn = false
        WindowCompat.getInsetsController(window, window.decorView)
            .show(WindowInsetsCompat.Type.systemBars())
    }

    override fun onFileChooser(
        callback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams,
    ) {
        pendingFileCallback?.let {
            try {
                it.onReceiveValue(null)
            } catch (_: Exception) {
                // ignore
            }
        }
        pendingFileCallback = callback
        try {
            fileChooserLauncher.launch(params.createIntent())
        } catch (_: Exception) {
            pendingFileCallback = null
            try {
                callback.onReceiveValue(null)
            } catch (_: Exception) {
                // ignore
            }
            toast("No file picker available")
        }
    }

    // ---------------------------------------------------------------------------------------
    // BrowserHost: permissions
    // ---------------------------------------------------------------------------------------

    override fun onWebPermissionRequest(request: PermissionRequest) {
        val resources = request.resources
        val wantsCamera = resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
        val wantsMic = resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
        val origin = try {
            request.origin?.host ?: request.origin?.toString() ?: "This site"
        } catch (_: Exception) {
            "This site"
        }
        val what = when {
            wantsCamera && wantsMic -> "camera and microphone"
            wantsCamera -> "camera"
            wantsMic -> "microphone"
            else -> "media devices"
        }

        AlertDialog.Builder(this)
            .setTitle("Permission request")
            .setMessage("$origin wants to use your $what.")
            .setPositiveButton("Allow") { _, _ ->
                val needed = mutableListOf<String>()
                if (wantsCamera) needed.add(Manifest.permission.CAMERA)
                if (wantsMic) needed.add(Manifest.permission.RECORD_AUDIO)
                val missing = needed.filter {
                    checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
                }
                if (missing.isEmpty()) {
                    grantPermissionRequest(request)
                } else {
                    pendingPermissionRequest = request
                    permissionsLauncher.launch(missing.toTypedArray())
                }
            }
            .setNegativeButton("Block") { _, _ -> denyPermissionRequest(request) }
            .setOnCancelListener { denyPermissionRequest(request) }
            .show()
    }

    private fun grantPermissionRequest(request: PermissionRequest) {
        try {
            request.grant(request.resources)
        } catch (_: Exception) {
            // ignore
        }
    }

    private fun denyPermissionRequest(request: PermissionRequest) {
        try {
            request.deny()
        } catch (_: Exception) {
            // ignore
        }
    }

    override fun onGeolocationPrompt(origin: String, callback: GeolocationPermissions.Callback) {
        val label = try {
            Uri.parse(origin).host ?: origin
        } catch (_: Exception) {
            origin
        }
        AlertDialog.Builder(this)
            .setTitle("Location request")
            .setMessage("$label wants to know your location.")
            .setPositiveButton("Allow") { _, _ ->
                if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    callback.invoke(origin, true, false)
                } else {
                    pendingGeolocation = origin to callback
                    permissionsLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                }
            }
            .setNegativeButton("Block") { _, _ -> callback.invoke(origin, false, false) }
            .setOnCancelListener { callback.invoke(origin, false, false) }
            .show()
    }

    // ---------------------------------------------------------------------------------------
    // BrowserHost: downloads
    // ---------------------------------------------------------------------------------------

    override fun onDownloadRequest(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long,
        pageTitle: String,
        cookie: String?,
    ) {
        val fileName = resolveFileName(url, contentDisposition, mimeType)
        val download = DownloadRequest(
            url = url,
            userAgent = userAgent,
            mimeType = mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream",
            fileName = fileName,
            cookie = cookie,
        )
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingDownload = download
            storageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        startDownload(download)
    }

    private fun resolveFileName(url: String, contentDisposition: String?, mimeType: String?): String {
        val fromHeader = contentDisposition?.let { header ->
            Regex("filename\\*?=(?:UTF-8'')?\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)
                .find(header)
                ?.groupValues
                ?.getOrNull(1)
        }
        val candidate = if (!fromHeader.isNullOrBlank()) {
            fromHeader
        } else {
            UrlUtils.fileNameFromUrl(url, mimeType.orEmpty())
        }
        return UrlUtils.sanitizeFileName(candidate)
    }

    private fun startDownload(download: DownloadRequest) {
        try {
            val manager = getSystemService(DownloadManager::class.java)
            if (manager == null) {
                toast("Downloads are unavailable on this device")
                return
            }
            val request = DownloadManager.Request(Uri.parse(download.url))
                .setTitle(download.fileName)
                .setDescription("Nimbus Browser")
                .setMimeType(download.mimeType)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                )
                .setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    download.fileName,
                )
            download.userAgent?.takeIf { it.isNotBlank() }?.let {
                request.addRequestHeader("User-Agent", it)
            }
            download.cookie?.takeIf { it.isNotBlank() }?.let {
                request.addRequestHeader("Cookie", it)
            }
            manager.enqueue(request)
            toast("Downloading ${download.fileName}")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        } catch (e: Exception) {
            toast("Could not start the download")
        }
    }

    // ---------------------------------------------------------------------------------------
    // BrowserHost: intents, sharing, JS dialogs, find results
    // ---------------------------------------------------------------------------------------

    override fun onExternalUri(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme == "intent") {
            return launchIntentUri(uri.toString())
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            toast("No app can open ${scheme.ifBlank { "this link" }} links")
            true
        } catch (_: Exception) {
            toast("That link could not be opened")
            true
        }
    }

    private fun launchIntentUri(raw: String): Boolean {
        return try {
            val parsed = Intent.parseUri(raw, Intent.URI_INTENT_SCHEME)
            parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(parsed)
            true
        } catch (_: Exception) {
            toast("No app can open that link")
            true
        }
    }

    override fun onSharePage(url: String, title: String) {
        if (url.isBlank() || !UrlUtils.isHttpUrl(url)) {
            toast("Open a page to share it")
            return
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        try {
            startActivity(Intent.createChooser(send, "Share link"))
        } catch (_: Exception) {
            toast("Nothing to share with")
        }
    }

    override fun onJsAlert(url: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(hostOf(url))
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onJsConfirm(url: String, message: String, onResult: (Boolean) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(hostOf(url))
            .setMessage(message)
            .setPositiveButton("OK") { _, _ -> onResult(true) }
            .setNegativeButton("Cancel") { _, _ -> onResult(false) }
            .setOnCancelListener { onResult(false) }
            .show()
    }

    override fun onJsPrompt(
        url: String,
        message: String,
        defaultValue: String,
        onResult: (String?) -> Unit,
    ) {
        val input = EditText(this).apply {
            setText(defaultValue)
            setSelection(text.length)
            setPadding(48, 32, 48, 16)
        }
        AlertDialog.Builder(this)
            .setTitle(hostOf(url))
            .setMessage(message)
            .setView(input)
            .setPositiveButton("OK") { _, _ -> onResult(input.text.toString()) }
            .setNegativeButton("Cancel") { _, _ -> onResult(null) }
            .setOnCancelListener { onResult(null) }
            .show()
    }

    override fun onFindResultChanged(found: Int, total: Int) {
        // Tab state already carries the counters; nothing extra to do here.
    }

    private fun hostOf(url: String): String = try {
        Uri.parse(url).host ?: "This page"
    } catch (_: Exception) {
        "This page"
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
