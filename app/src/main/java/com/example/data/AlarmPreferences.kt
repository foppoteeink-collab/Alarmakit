package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.alarmakitDataStore by preferencesDataStore(name = "alarmakit_prefs")

data class UserAlarmDefaults(
    val holdToDismissSeconds: Int = 3,
    val snoozeMinutes: Int = 5
)

class AlarmPreferences(private val context: Context) {

    private val holdSecondsKey = intPreferencesKey("default_hold_seconds")
    private val snoozeMinutesKey = intPreferencesKey("default_snooze_minutes")

    val defaults: Flow<UserAlarmDefaults> = context.alarmakitDataStore.data.map { prefs ->
        UserAlarmDefaults(
            holdToDismissSeconds = (prefs[holdSecondsKey] ?: 3).coerceIn(2, 6),
            snoozeMinutes = (prefs[snoozeMinutesKey] ?: 5).coerceIn(1, 30)
        )
    }

    suspend fun updateDefaults(holdSeconds: Int, snoozeMinutes: Int) {
        context.alarmakitDataStore.edit { prefs ->
            prefs[holdSecondsKey] = holdSeconds.coerceIn(2, 6)
            prefs[snoozeMinutesKey] = snoozeMinutes.coerceIn(1, 30)
        }
    }
}
