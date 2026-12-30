package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "masroof_settings")

data class UserSettings(
    val periodicEnabled: Boolean = false,
    val periodicIntervalHours: Int = 2,
    val eveningEnabled: Boolean = false,
    val eveningHour: Int = 21,
    val eveningMinute: Int = 0,
    val currencySymbol: String = "ر.س"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val PERIODIC_ENABLED = booleanPreferencesKey("periodic_enabled")
        val PERIODIC_INTERVAL_HOURS = intPreferencesKey("periodic_interval_hours")
        val EVENING_ENABLED = booleanPreferencesKey("evening_enabled")
        val EVENING_HOUR = intPreferencesKey("evening_hour")
        val EVENING_MINUTE = intPreferencesKey("evening_minute")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        UserSettings(
            periodicEnabled = prefs[Keys.PERIODIC_ENABLED] ?: false,
            periodicIntervalHours = (prefs[Keys.PERIODIC_INTERVAL_HOURS] ?: 2).coerceIn(1, 6),
            eveningEnabled = prefs[Keys.EVENING_ENABLED] ?: false,
            eveningHour = (prefs[Keys.EVENING_HOUR] ?: 21).coerceIn(0, 23),
            eveningMinute = (prefs[Keys.EVENING_MINUTE] ?: 0).coerceIn(0, 59),
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "ر.س"
        )
    }

    suspend fun getCurrentSettings(): UserSettings = settingsFlow.first()

    suspend fun setPeriodicEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PERIODIC_ENABLED] = enabled }
    }

    suspend fun setPeriodicIntervalHours(hours: Int) {
        context.settingsDataStore.edit { it[Keys.PERIODIC_INTERVAL_HOURS] = hours.coerceIn(1, 6) }
    }

    suspend fun setEveningEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.EVENING_ENABLED] = enabled }
    }

    suspend fun setEveningTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit {
            it[Keys.EVENING_HOUR] = hour.coerceIn(0, 23)
            it[Keys.EVENING_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.settingsDataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    companion object {
        val AVAILABLE_CURRENCIES = listOf("ر.س", "د.إ", "ج.م", "د.ك", "د.أ", "د.ب", "€", "$")
    }
}
