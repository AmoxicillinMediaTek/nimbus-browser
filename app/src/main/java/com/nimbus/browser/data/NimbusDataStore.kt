package com.nimbus.browser.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Single DataStore for the whole app. Declared once at file level so every repository shares the
 * same instance (creating two for one file aborts the process).
 */
val Context.nimbusDataStore: DataStore<Preferences> by preferencesDataStore(name = "nimbus")
