package com.nimbus.browser.data

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nimbus.browser.data.model.HomePageMode
import com.nimbus.browser.data.model.SearchEngine
import com.nimbus.browser.data.model.Settings
import com.nimbus.browser.data.model.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsRepository(
    private val context: Context,
    private val scope: CoroutineScope,
) {

    private object Keys {
        val theme = stringPreferencesKey("settings.theme")
        val homepageMode = stringPreferencesKey("settings.homepageMode")
        val customHomepage = stringPreferencesKey("settings.customHomepage")
        val searchEngine = stringPreferencesKey("settings.searchEngine")
        val javaScript = booleanPreferencesKey("settings.javaScript")
        val blockPopups = booleanPreferencesKey("settings.blockPopups")
        val blockThirdPartyCookies = booleanPreferencesKey("settings.blockThirdPartyCookies")
        val desktopMode = booleanPreferencesKey("settings.desktopMode")
        val httpsFirst = booleanPreferencesKey("settings.httpsFirst")
        val textZoom = intPreferencesKey("settings.textZoom")
    }

    private val uiPrefs: SharedPreferences =
        context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)

    /**
     * Synchronous mirror used when creating WebViews, so settings never need to be awaited on the
     * main thread. Kept in sync by the collector below and by [update].
     */
    @Volatile
    private var cached: Settings = Settings(theme = readThemeMode(context))

    val settings: StateFlow<Settings> = context.nimbusDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> read(prefs) }
        .stateIn(scope, SharingStarted.Eagerly, cached)

    init {
        scope.launch {
            settings.collect { value ->
                cached = value
                uiPrefs.edit().putString(THEME_KEY, value.theme.name).apply()
            }
        }
    }

    fun snapshot(): Settings = cached

    fun update(transform: (Settings) -> Settings) {
        scope.launch {
            context.nimbusDataStore.edit { prefs ->
                val next = transform(read(prefs))
                cached = next
                write(prefs, next)
            }
            uiPrefs.edit().putString(THEME_KEY, cached.theme.name).apply()
        }
    }

    fun setTheme(mode: ThemeMode) = update { it.copy(theme = mode) }

    private fun read(prefs: Preferences): Settings {
        val defaults = Settings()
        return Settings(
            theme = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.theme] } ?: defaults.theme,
            homepageMode = HomePageMode.entries.firstOrNull { it.name == prefs[Keys.homepageMode] }
                ?: defaults.homepageMode,
            customHomepage = prefs[Keys.customHomepage] ?: defaults.customHomepage,
            searchEngine = SearchEngine.fromKey(prefs[Keys.searchEngine]),
            javaScript = prefs[Keys.javaScript] ?: defaults.javaScript,
            blockPopups = prefs[Keys.blockPopups] ?: defaults.blockPopups,
            blockThirdPartyCookies = prefs[Keys.blockThirdPartyCookies] ?: defaults.blockThirdPartyCookies,
            desktopMode = prefs[Keys.desktopMode] ?: defaults.desktopMode,
            httpsFirst = prefs[Keys.httpsFirst] ?: defaults.httpsFirst,
            textZoom = (prefs[Keys.textZoom] ?: defaults.textZoom).coerceIn(50, 200),
        )
    }

    private fun write(prefs: MutablePreferences, settings: Settings) {
        prefs[Keys.theme] = settings.theme.name
        prefs[Keys.homepageMode] = settings.homepageMode.name
        prefs[Keys.customHomepage] = settings.customHomepage
        prefs[Keys.searchEngine] = settings.searchEngine.name
        prefs[Keys.javaScript] = settings.javaScript
        prefs[Keys.blockPopups] = settings.blockPopups
        prefs[Keys.blockThirdPartyCookies] = settings.blockThirdPartyCookies
        prefs[Keys.desktopMode] = settings.desktopMode
        prefs[Keys.httpsFirst] = settings.httpsFirst
        prefs[Keys.textZoom] = settings.textZoom
    }

    companion object {
        const val UI_PREFS = "nimbus_ui"
        private const val THEME_KEY = "theme"

        /** Read without suspending so the Activity can paint the right window background first. */
        fun readThemeMode(context: Context): ThemeMode {
            val raw = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
                .getString(THEME_KEY, null)
            return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.System
        }

        fun isDarkAtStart(context: Context): Boolean = when (readThemeMode(context)) {
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
            ThemeMode.System ->
                (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
        }
    }
}
