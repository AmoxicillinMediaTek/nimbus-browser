package com.nimbus.browser.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nimbus.browser.data.model.PersistedSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json

class SessionRepository(
    private val context: Context,
    scope: CoroutineScope,
) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    private val key = stringPreferencesKey("session.json")

    val session: StateFlow<PersistedSession?> = context.nimbusDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            val raw = prefs[key]
            if (raw.isNullOrBlank()) null else try {
                json.decodeFromString(PersistedSession.serializer(), raw)
            } catch (_: Exception) {
                null
            }
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    suspend fun save(session: PersistedSession) {
        context.nimbusDataStore.edit { prefs ->
            prefs[key] = json.encodeToString(PersistedSession.serializer(), session)
        }
    }

    /** One-shot read used at startup, before any UI exists. */
    suspend fun load(): PersistedSession? {
        val prefs = try {
            context.nimbusDataStore.data.first()
        } catch (_: Exception) {
            return null
        }
        val raw = prefs[key] ?: return null
        return try {
            json.decodeFromString(PersistedSession.serializer(), raw)
        } catch (_: Exception) {
            null
        }
    }
}
