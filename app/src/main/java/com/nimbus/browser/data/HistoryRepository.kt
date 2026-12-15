package com.nimbus.browser.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nimbus.browser.data.model.HistoryEntry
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

class HistoryRepository(
    private val context: Context,
    scope: CoroutineScope,
) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val serializer = ListSerializer(HistoryEntry.serializer())
    private val key = stringPreferencesKey("history.json")
    private val mutex = Mutex()

    val history: StateFlow<List<HistoryEntry>> = context.nimbusDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> decode(prefs[key]) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private fun decode(raw: String?): List<HistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(serializer, raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Records a visit, moving an existing entry for the same URL to the top. */
    suspend fun record(title: String, url: String) {
        if (!UrlUtils.isHttpUrl(url) || url.startsWith("about:")) return
        mutate { current ->
            val entry = HistoryEntry(
                id = UUID.randomUUID().toString(),
                title = title.trim().ifBlank { UrlUtils.hostLabel(url) },
                url = url,
                visitedAt = System.currentTimeMillis(),
            )
            (listOf(entry) + current.filterNot { it.url == url }).take(MAX_ENTRIES)
        }
    }

    suspend fun remove(id: String) {
        mutate { current -> current.filterNot { it.id == id } }
    }

    suspend fun clear() {
        mutex.withLock {
            context.nimbusDataStore.edit { prefs -> prefs.remove(key) }
        }
    }

    private suspend fun mutate(block: (List<HistoryEntry>) -> List<HistoryEntry>) {
        mutex.withLock {
            context.nimbusDataStore.edit { prefs ->
                val current = decode(prefs[key])
                prefs[key] = json.encodeToString(serializer, block(current))
            }
        }
    }

    companion object {
        private const val MAX_ENTRIES = 1500
    }
}
