package com.nimbus.browser.data

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DownloadItem(
    val id: Long,
    val title: String,
    val status: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val localUri: String,
    val mimeType: String,
) {
    val isRunning: Boolean
        get() = status == DownloadManager.STATUS_RUNNING || status == DownloadManager.STATUS_PENDING ||
            status == DownloadManager.STATUS_PAUSED

    val progress: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

class DownloadsRepository(private val context: Context) {

    fun manager(): DownloadManager? = context.getSystemService(DownloadManager::class.java)

    suspend fun list(): List<DownloadItem> = withContext(Dispatchers.IO) {
        val dm = manager() ?: return@withContext emptyList()
        val items = mutableListOf<DownloadItem>()
        val query = DownloadManager.Query()
        try {
            dm.query(query)?.use { cursor ->
                val idIndex = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                val titleIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE)
                val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val downloadedIndex = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val uriIndex = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                val mimeIndex = cursor.getColumnIndex(DownloadManager.COLUMN_MEDIA_TYPE)
                while (cursor.moveToNext()) {
                    val id = if (idIndex >= 0) cursor.getLong(idIndex) else -1L
                    val title = if (titleIndex >= 0) cursor.getString(titleIndex) ?: "Download" else "Download"
                    val status = if (statusIndex >= 0) cursor.getInt(statusIndex) else DownloadManager.STATUS_SUCCESSFUL
                    val downloaded = if (downloadedIndex >= 0) cursor.getLong(downloadedIndex) else 0L
                    val total = if (totalIndex >= 0) cursor.getLong(totalIndex) else 0L
                    var uri = if (uriIndex >= 0) cursor.getString(uriIndex) ?: "" else ""
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        // Public Downloads live behind DownloadManager's content provider; a file://
                        // URI would trigger FileUriExposedException when handed to another app.
                        val provided = try {
                            dm.getUriForDownloadedFile(id)?.toString()
                        } catch (_: Exception) {
                            null
                        }
                        if (!provided.isNullOrBlank()) uri = provided
                    }
                    val mime = if (mimeIndex >= 0) cursor.getString(mimeIndex) ?: "" else ""
                    items.add(DownloadItem(id, title, status, downloaded, total, uri, mime))
                }
            }
        } catch (_: Exception) {
            // Ignore and return what we managed to gather.
        }
        items.sortedByDescending { it.id }
    }

    fun open(item: DownloadItem): Boolean {
        if (item.localUri.isBlank()) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(item.localUri), item.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun remove(id: Long): Boolean = try {
        manager()?.remove(id).let { true }
    } catch (_: Exception) {
        false
    }

    /** Best-effort display name lookup for content:// URIs used by file pickers. */
    fun displayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
