package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.ActiveAlarmPayload
import com.example.alarm.AlarmForegroundService
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.data.AlarmakitRepository
import com.example.data.HearingProfileEntity
import com.example.data.UserAlarmDefaults
import com.example.model.AlarmTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NextAlarmSummary(
    val alarm: AlarmEntity,
    val triggerAtMillis: Long,
    val countdownText: String
)

data class AlarmListUiState(
    val alarms: List<AlarmEntity> = emptyList(),
    val profiles: List<HearingProfileEntity> = emptyList(),
    val activeProfile: HearingProfileEntity? = null,
    val defaults: UserAlarmDefaults = UserAlarmDefaults(),
    val nextAlarm: NextAlarmSummary? = null,
    val message: String? = null
)

class AlarmListViewModel(
    private val repository: AlarmakitRepository,
    val scheduler: AlarmScheduler
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AlarmListUiState> = combine(
        repository.alarms,
        repository.profiles,
        repository.activeProfile,
        repository.defaults,
        _message
    ) { alarms, profiles, activeProfile, defaults, message ->
        val nextSummary = alarms
            .filter { it.isEnabled }
            .map { alarm ->
                val nextMs = AlarmTimeUtils.calculateNextTriggerMillis(
                    hour = alarm.hour,
                    minute = alarm.minute,
                    daysMask = alarm.daysMask
                )
                NextAlarmSummary(
                    alarm = alarm,
                    triggerAtMillis = nextMs,
                    countdownText = AlarmTimeUtils.formatCountdown(nextMs)
                )
            }
            .minByOrNull { it.triggerAtMillis }

        AlarmListUiState(
            alarms = alarms,
            profiles = profiles,
            activeProfile = activeProfile ?: profiles.firstOrNull(),
            defaults = defaults,
            nextAlarm = nextSummary,
            message = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlarmListUiState()
    )

    suspend fun loadAlarm(id: Long): AlarmEntity? = repository.getAlarmById(id)

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            val triggerMs = repository.toggleAlarm(alarm, enabled)
            _message.value = if (enabled && triggerMs != null) {
                "Alarma activada · ${AlarmTimeUtils.formatCountdown(triggerMs)}"
            } else {
                "Alarma desactivada"
            }
        }
    }

    fun saveAlarm(alarm: AlarmEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val (_, triggerMs) = repository.saveAlarm(alarm)
            repository.updateDefaults(alarm.holdToDismissSeconds, alarm.snoozeMinutes)
            _message.value = if (alarm.isEnabled && triggerMs != null) {
                "Alarma guardada · ${AlarmTimeUtils.formatCountdown(triggerMs)}"
            } else {
                "Alarma guardada"
            }
            onSaved()
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            repository.deleteAlarm(alarm.id)
            _message.value = "Alarma eliminada"
        }
    }

    fun activateProfile(profile: HearingProfileEntity) {
        viewModelScope.launch {
            repository.activateProfile(profile.id)
            _message.value = "Perfil activo: ${profile.name}"
        }
    }

    fun setAutoBoostAlarmVolume(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoBoostAlarmVolume(enabled)
            _message.value = if (enabled) {
                "Volumen automático de alarma activado"
            } else {
                "Volumen automático desactivado"
            }
        }
    }

    fun setDefaultWakeUpCheck(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDefaultWakeUpCheck(enabled)
        }
    }

    fun simulateAlarm(context: Context, alarm: AlarmEntity) {
        val payload = ActiveAlarmPayload.fromAlarm(alarm, isSimulation = true)
        AlarmForegroundService.startSimulation(context, payload)
    }

    fun simulateQuickDemo(context: Context) {
        val profile = uiState.value.activeProfile
        val defaults = uiState.value.defaults
        val payload = ActiveAlarmPayload(
            alarmId = -99L,
            label = "Prueba · ${profile?.name ?: "Alarmakit"}",
            frequencyHz = profile?.frequencyHz ?: 3250,
            secondaryFrequencyHz = profile?.secondaryFrequencyHz ?: 6000,
            waveformName = profile?.waveformName ?: "HARMONIC_PULSE",
            cadenceName = profile?.cadenceName ?: "RHYTHMIC",
            melodyName = profile?.melodyName ?: "MORNING_BIRDS",
            tuningModeName = profile?.tuningModeName ?: "STRICT_BAND",
            highPowerBoost = profile?.highPowerBoost ?: true,
            audioEnabled = profile?.isDeafOptimized != true,
            gradualRamp = false,
            vibrationEnabled = true,
            vibrationPatternName = "HEARTBEAT",
            vibrationIntervalSeconds = 2,
            screenFlashEnabled = profile?.isDeafOptimized == true,
            cameraTorchEnabled = false,
            escalateAfter30s = true,
            holdToDismissSeconds = defaults.holdToDismissSeconds,
            snoozeMinutes = defaults.snoozeMinutes,
            isSimulation = true
        )
        AlarmForegroundService.startSimulation(context, payload)
    }

    fun clearMessage() {
        _message.value = null
    }

    class Factory(
        private val repository: AlarmakitRepository,
        private val scheduler: AlarmScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AlarmListViewModel(repository, scheduler) as T
        }
    }
}
