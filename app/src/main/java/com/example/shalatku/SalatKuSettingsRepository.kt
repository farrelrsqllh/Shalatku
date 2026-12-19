package com.example.shalatku

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.dataStore by preferencesDataStore(name = "salatku_settings")

object SalatKuPreferencesKeys {
    val ROUND_SIZE = intPreferencesKey("round_size")
}

class SalatKuSettingsRepository(private val context: Context) {

    val roundSize: Flow<Int> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> prefs[SalatKuPreferencesKeys.ROUND_SIZE] ?: 33 }

    suspend fun setRoundSize(size: Int) {
        context.dataStore.edit { prefs ->
            prefs[SalatKuPreferencesKeys.ROUND_SIZE] = size
        }
    }
}