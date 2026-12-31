package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.alarmakitDataStore by preferencesDataStore(name = "alarmakit_prefs")

data class UserAlarmDefaults(
    val holdToDismissSeconds: Int = 3,
    val snoozeMinutes: Int = 5,
    val autoBoostAlarmVolume: Boolean = true,
    val defaultWakeUpCheck: Boolean = false
)

class AlarmPreferences(private val context: Context) {

    private val holdSecondsKey = intPreferencesKey("default_hold_seconds")
    private val snoozeMinutesKey = intPreferencesKey("default_snooze_minutes")
    private val autoBoostAlarmVolumeKey = booleanPreferencesKey("auto_boost_alarm_volume")
    private val defaultWakeUpCheckKey = booleanPreferencesKey("default_wake_up_check")

    val defaults: Flow<UserAlarmDefaults> = context.alarmakitDataStore.data.map { prefs ->
        UserAlarmDefaults(
            holdToDismissSeconds = (prefs[holdSecondsKey] ?: 3).coerceIn(2, 6),
            snoozeMinutes = (prefs[snoozeMinutesKey] ?: 5).coerceIn(1, 30),
            autoBoostAlarmVolume = prefs[autoBoostAlarmVolumeKey] ?: true,
            defaultWakeUpCheck = prefs[defaultWakeUpCheckKey] ?: false
        )
    }

    suspend fun getSnapshot(): UserAlarmDefaults = defaults.first()

    suspend fun updateDefaults(holdSeconds: Int, snoozeMinutes: Int) {
        context.alarmakitDataStore.edit { prefs ->
            prefs[holdSecondsKey] = holdSeconds.coerceIn(2, 6)
            prefs[snoozeMinutesKey] = snoozeMinutes.coerceIn(1, 30)
        }
    }

    suspend fun setAutoBoostAlarmVolume(enabled: Boolean) {
        context.alarmakitDataStore.edit { prefs ->
            prefs[autoBoostAlarmVolumeKey] = enabled
        }
    }

    suspend fun setDefaultWakeUpCheck(enabled: Boolean) {
        context.alarmakitDataStore.edit { prefs ->
            prefs[defaultWakeUpCheckKey] = enabled
        }
    }
}
