package com.nimbus.browser.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nimbus.browser.data.model.Bookmark
import com.nimbus.browser.util.UrlUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID

class BookmarkRepository(
    private val context: Context,
    scope: CoroutineScope,
) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val serializer = ListSerializer(Bookmark.serializer())
    private val key = stringPreferencesKey("bookmarks.json")
    private val mutex = Mutex()

    val bookmarks: StateFlow<List<Bookmark>> = context.nimbusDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> decode(prefs[key]) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private fun decode(raw: String?): List<Bookmark> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(serializer, raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun add(title: String, url: String, folder: String = ""): Bookmark {
        val bookmark = Bookmark(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifBlank { UrlUtils.hostLabel(url) },
            url = url,
            folder = folder.trim(),
            createdAt = System.currentTimeMillis(),
        )
        mutate { current -> current + bookmark }
        return bookmark
    }

    suspend fun update(bookmark: Bookmark) {
        mutate { current -> current.map { if (it.id == bookmark.id) bookmark else it } }
    }

    suspend fun remove(id: String) {
        mutate { current -> current.filterNot { it.id == id } }
    }

    fun isBookmarked(url: String): Boolean {
        if (url.isBlank()) return false
        return bookmarks.value.any { it.url == url }
    }

    fun forUrl(url: String): Bookmark? = bookmarks.value.firstOrNull { it.url == url }

    fun folders(): List<String> = bookmarks.value.map { it.folder }.filter { it.isNotBlank() }.distinct().sorted()

    private suspend fun mutate(block: (List<Bookmark>) -> List<Bookmark>) {
        mutex.withLock {
            context.nimbusDataStore.edit { prefs ->
                val current = decode(prefs[key])
                prefs[key] = json.encodeToString(serializer, block(current))
            }
        }
    }
}
