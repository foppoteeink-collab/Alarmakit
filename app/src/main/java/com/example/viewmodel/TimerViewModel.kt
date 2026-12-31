package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.ActiveAlarmPayload
import com.example.alarm.AlarmForegroundService
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmakitRepository
import com.example.data.HearingProfileEntity
import com.example.model.AlarmMelody
import com.example.model.DismissChallengeType
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.VibrationPattern
import com.example.model.WaveformType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class TimerInternalState(
    val totalSeconds: Int = 600,
    val remainingSeconds: Int = 600,
    val isRunning: Boolean = false,
    val endTimeMillis: Long = 0L,
    val label: String = "Temporizador",
    val audioEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val screenFlashEnabled: Boolean = true,
    val cameraTorchEnabled: Boolean = false,
    val feedbackMessage: String? = null
)

data class TimerUiState(
    val totalSeconds: Int = 600,
    val remainingSeconds: Int = 600,
    val isRunning: Boolean = false,
    val label: String = "Temporizador",
    val audioEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val screenFlashEnabled: Boolean = true,
    val cameraTorchEnabled: Boolean = false,
    val activeProfile: HearingProfileEntity? = null,
    val feedbackMessage: String? = null
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}

class TimerViewModel(
    private val repository: AlarmakitRepository,
    private val scheduler: AlarmScheduler
) : ViewModel() {

    private val internalState = MutableStateFlow(TimerInternalState())
    private var tickerJob: Job? = null

    val uiState: StateFlow<TimerUiState> = combine(
        internalState,
        repository.activeProfile
    ) { state, profile ->
        TimerUiState(
            totalSeconds = state.totalSeconds,
            remainingSeconds = state.remainingSeconds,
            isRunning = state.isRunning,
            label = state.label,
            audioEnabled = state.audioEnabled,
            vibrationEnabled = state.vibrationEnabled,
            screenFlashEnabled = state.screenFlashEnabled,
            cameraTorchEnabled = state.cameraTorchEnabled,
            activeProfile = profile,
            feedbackMessage = state.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimerUiState()
    )

    fun selectPreset(minutes: Int, presetLabel: String) {
        stopTickerAndCancel()
        val secs = (minutes.coerceIn(1, 180)) * 60
        internalState.update {
            it.copy(
                totalSeconds = secs,
                remainingSeconds = secs,
                isRunning = false,
                endTimeMillis = 0L,
                label = presetLabel
            )
        }
    }

    fun adjustSeconds(deltaSeconds: Int) {
        if (internalState.value.isRunning) return
        internalState.update { state ->
            val updated = (state.totalSeconds + deltaSeconds).coerceIn(10, 180 * 60)
            state.copy(
                totalSeconds = updated,
                remainingSeconds = updated
            )
        }
    }

    fun setAudioEnabled(enabled: Boolean) {
        internalState.update { it.copy(audioEnabled = enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        internalState.update { it.copy(vibrationEnabled = enabled) }
    }

    fun setScreenFlashEnabled(enabled: Boolean) {
        internalState.update { it.copy(screenFlashEnabled = enabled) }
    }

    fun setCameraTorchEnabled(enabled: Boolean) {
        internalState.update { it.copy(cameraTorchEnabled = enabled) }
    }

    fun startOrPause() {
        val current = internalState.value
        if (current.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        val current = internalState.value
        val secondsToRun = if (current.remainingSeconds > 0) current.remainingSeconds else current.totalSeconds
        if (secondsToRun <= 0) return

        val profile = uiState.value.activeProfile
        val triggerAt = scheduler.scheduleTimer(
            durationMillis = secondsToRun * 1000L,
            label = current.label,
            profile = profile,
            audioEnabled = current.audioEnabled,
            vibrationEnabled = current.vibrationEnabled,
            screenFlashEnabled = current.screenFlashEnabled,
            cameraTorchEnabled = current.cameraTorchEnabled
        )

        internalState.update {
            it.copy(
                remainingSeconds = secondsToRun,
                isRunning = true,
                endTimeMillis = triggerAt,
                feedbackMessage = "Temporizador iniciado (${formatTimerReadout(secondsToRun)})"
            )
        }

        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                val endMs = internalState.value.endTimeMillis
                val rem = ((endMs - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
                internalState.update { it.copy(remainingSeconds = rem) }
                if (rem <= 0) {
                    internalState.update {
                        it.copy(
                            isRunning = false,
                            endTimeMillis = 0L,
                            remainingSeconds = it.totalSeconds
                        )
                    }
                    break
                }
                delay(500L)
            }
        }
    }

    private fun pauseTimer() {
        stopTickerAndCancel()
        internalState.update {
            it.copy(
                isRunning = false,
                endTimeMillis = 0L,
                feedbackMessage = "Temporizador en pausa"
            )
        }
    }

    fun resetTimer() {
        stopTickerAndCancel()
        internalState.update {
            it.copy(
                remainingSeconds = it.totalSeconds,
                isRunning = false,
                endTimeMillis = 0L
            )
        }
    }

    fun testTimerAlert(context: Context) {
        val state = uiState.value
        val profile = state.activeProfile
        val payload = ActiveAlarmPayload(
            alarmId = -301L,
            label = "Prueba · ${state.label}",
            frequencyHz = profile?.frequencyHz ?: 3250,
            secondaryFrequencyHz = profile?.secondaryFrequencyHz ?: 6000,
            waveformName = profile?.waveformName ?: WaveformType.HARMONIC_PULSE.name,
            cadenceName = profile?.cadenceName ?: PulseCadence.RHYTHMIC.name,
            melodyName = profile?.melodyName ?: AlarmMelody.MORNING_BIRDS.name,
            tuningModeName = profile?.tuningModeName ?: MelodyTuningMode.STRICT_BAND.name,
            highPowerBoost = profile?.highPowerBoost ?: true,
            audioEnabled = state.audioEnabled && (profile?.isDeafOptimized != true),
            gradualRamp = false,
            vibrationEnabled = state.vibrationEnabled,
            vibrationPatternName = VibrationPattern.HEARTBEAT.name,
            vibrationIntervalSeconds = 1,
            screenFlashEnabled = state.screenFlashEnabled,
            cameraTorchEnabled = state.cameraTorchEnabled,
            escalateAfter30s = false,
            holdToDismissSeconds = 2,
            snoozeMinutes = 5,
            dismissChallengeName = DismissChallengeType.HOLD.name,
            isTimer = true,
            isSimulation = true
        )
        AlarmForegroundService.startSimulation(context, payload)
    }

    fun clearFeedback() {
        internalState.update { it.copy(feedbackMessage = null) }
    }

    private fun stopTickerAndCancel() {
        tickerJob?.cancel()
        tickerJob = null
        scheduler.cancelTimer()
    }

    override fun onCleared() {
        tickerJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val repository: AlarmakitRepository,
        private val scheduler: AlarmScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TimerViewModel(repository, scheduler) as T
        }
    }
}

fun formatTimerReadout(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
