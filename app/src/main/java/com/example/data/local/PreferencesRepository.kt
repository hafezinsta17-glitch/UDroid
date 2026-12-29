package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.udroidDataStore: DataStore<Preferences> by preferencesDataStore(name = "udroid_prefs")

class PreferencesRepository(private val context: Context) {
    private val keyDarkMode = booleanPreferencesKey("dark_mode")
    private val keyPhantomAck = booleanPreferencesKey("phantom_process_acknowledged")

    val darkModeFlow: Flow<Boolean> = context.udroidDataStore.data
        .map { prefs -> prefs[keyDarkMode] ?: true }

    val phantomAckFlow: Flow<Boolean> = context.udroidDataStore.data
        .map { prefs -> prefs[keyPhantomAck] ?: false }

    suspend fun setDarkMode(enabled: Boolean) {
        context.udroidDataStore.edit { it[keyDarkMode] = enabled }
    }

    suspend fun setPhantomAcknowledged(ack: Boolean) {
        context.udroidDataStore.edit { it[keyPhantomAck] = ack }
    }
}
