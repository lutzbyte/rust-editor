package dev.rusteditor.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

val Context.rustDataStore: DataStore<Preferences> by preferencesDataStore(name = "rusteditor_prefs")