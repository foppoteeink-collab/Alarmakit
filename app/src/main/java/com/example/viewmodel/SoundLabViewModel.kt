package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.ActiveAlarmPayload
import com.example.alarm.AlarmForegroundService
import com.example.data.AlarmakitRepository
import com.example.data.HearingProfileEntity
import com.example.engine.HapticEngine
import com.example.engine.MelodyCatalog
import com.example.engine.ToneConfig
import com.example.engine.ToneSynthesizer
import com.example.model.AlarmMelody
import com.example.model.DismissChallengeType
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.VibrationPattern
import com.example.model.WaveformType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class SoundLabInternalState(
    val frequencyHz: Int = 3250,
    val secondaryFrequencyHz: Int = 6000,
    val waveform: WaveformType = WaveformType.HARMONIC_PULSE,
    val cadence: PulseCadence = PulseCadence.RHYTHMIC,
    val melody: AlarmMelody = AlarmMelody.ODE_TO_JOY,
    val tuningMode: MelodyTuningMode = MelodyTuningMode.MUSICAL_CENTERED,
    val highPowerBoost: Boolean = true,
    val gradualRamp: Boolean = false,
    val useAlarmStream: Boolean = false,
    val isPlayingSound: Boolean = false,
    val isComparingStandardAudio: Boolean = false,
    val vibrationPattern: VibrationPattern = VibrationPattern.HEARTBEAT,
    val vibrationIntervalSeconds: Int = 2,
    val isTestingVibration: Boolean = false,
    val screenFlashInSim: Boolean = true,
    val cameraTorchInSim: Boolean = false,
    val escalateAfter30sInSim: Boolean = true,
    val dismissChallengeInSim: DismissChallengeType = DismissChallengeType.HOLD,
    val customProfileName: String = "",
    val feedbackMessage: String? = null
)

data class SoundLabUiState(
    val frequencyHz: Int = 3250,
    val secondaryFrequencyHz: Int = 6000,
    val waveform: WaveformType = WaveformType.HARMONIC_PULSE,
    val cadence: PulseCadence = PulseCadence.RHYTHMIC,
    val melody: AlarmMelody = AlarmMelody.ODE_TO_JOY,
    val tuningMode: MelodyTuningMode = MelodyTuningMode.MUSICAL_CENTERED,
    val effectiveMinHz: Int = 3000,
    val effectiveMaxHz: Int = 3500,
    val highPowerBoost: Boolean = true,
    val gradualRamp: Boolean = false,
    val useAlarmStream: Boolean = false,
    val isPlayingSound: Boolean = false,
    val isComparingStandardAudio: Boolean = false,
    val vibrationPattern: VibrationPattern = VibrationPattern.HEARTBEAT,
    val vibrationIntervalSeconds: Int = 2,
    val isTestingVibration: Boolean = false,
    val hasVibratorHardware: Boolean = true,
    val screenFlashInSim: Boolean = true,
    val cameraTorchInSim: Boolean = false,
    val escalateAfter30sInSim: Boolean = true,
    val dismissChallengeInSim: DismissChallengeType = DismissChallengeType.HOLD,
    val customProfileName: String = "",
    val profiles: List<HearingProfileEntity> = emptyList(),
    val feedbackMessage: String? = null
)

class SoundLabViewModel(
    private val repository: AlarmakitRepository,
    private val synthesizer: ToneSynthesizer,
    private val haptics: HapticEngine
) : ViewModel() {

    private val internalState = MutableStateFlow(SoundLabInternalState())
    private val vibratorPresent: Boolean = haptics.hasVibrator()

    val uiState: StateFlow<SoundLabUiState> = combine(
        internalState,
        repository.profiles
    ) { state, profiles ->
        val (minHz, maxHz) = MelodyCatalog.computeEffectiveRangeHz(
            melody = state.melody,
            centerHz = state.frequencyHz,
            tuningMode = state.tuningMode
        )
        SoundLabUiState(
            frequencyHz = state.frequencyHz,
            secondaryFrequencyHz = state.secondaryFrequencyHz,
            waveform = state.waveform,
            cadence = state.cadence,
            melody = state.melody,
            tuningMode = state.tuningMode,
            effectiveMinHz = minHz,
            effectiveMaxHz = maxHz,
            highPowerBoost = state.highPowerBoost,
            gradualRamp = state.gradualRamp,
            useAlarmStream = state.useAlarmStream,
            isPlayingSound = state.isPlayingSound,
            isComparingStandardAudio = state.isComparingStandardAudio,
            vibrationPattern = state.vibrationPattern,
            vibrationIntervalSeconds = state.vibrationIntervalSeconds,
            isTestingVibration = state.isTestingVibration,
            hasVibratorHardware = vibratorPresent,
            screenFlashInSim = state.screenFlashInSim,
            cameraTorchInSim = state.cameraTorchInSim,
            escalateAfter30sInSim = state.escalateAfter30sInSim,
            dismissChallengeInSim = state.dismissChallengeInSim,
            customProfileName = state.customProfileName,
            profiles = profiles,
            feedbackMessage = state.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SoundLabUiState(hasVibratorHardware = vibratorPresent)
    )

    fun setFrequencyHz(hz: Int) {
        val clamped = hz.coerceIn(80, 8000)
        internalState.update { it.copy(frequencyHz = clamped, isComparingStandardAudio = false) }
        syncLiveAudio()
    }

    fun adjustFrequencyBy(deltaHz: Int) {
        haptics.pulseTick(22L, 120)
        setFrequencyHz(internalState.value.frequencyHz + deltaHz)
    }

    fun setSecondaryFrequencyHz(hz: Int) {
        val clamped = hz.coerceIn(100, 8000)
        internalState.update { it.copy(secondaryFrequencyHz = clamped, isComparingStandardAudio = false) }
        syncLiveAudio()
    }

    fun setWaveform(waveform: WaveformType) {
        internalState.update { it.copy(waveform = waveform, isComparingStandardAudio = false) }
        syncLiveAudio()
    }

    fun setCadence(cadence: PulseCadence) {
        internalState.update { it.copy(cadence = cadence, isComparingStandardAudio = false) }
        syncLiveAudio()
    }

    fun setMelody(melody: AlarmMelody) {
        internalState.update { it.copy(melody = melody, isComparingStandardAudio = false) }
        syncLiveAudio()
    }

    fun setTuningMode(mode: MelodyTuningMode) {
        internalState.update { it.copy(tuningMode = mode, isComparingStandardAudio = false) }
        syncLiveAudio()
    }

    fun setHighPowerBoost(enabled: Boolean) {
        internalState.update { it.copy(highPowerBoost = enabled, isComparingStandardAudio = false) }
        syncLiveAudio()
    }

    fun setGradualRamp(enabled: Boolean) {
        internalState.update { it.copy(gradualRamp = enabled) }
        syncLiveAudio()
    }

    fun setUseAlarmStream(enabled: Boolean) {
        internalState.update { it.copy(useAlarmStream = enabled) }
        val state = internalState.value
        if (state.isPlayingSound) {
            synthesizer.start(buildToneConfig(state))
        }
    }

    fun toggleABComparison() {
        val state = internalState.value
        val nextStandard = !state.isComparingStandardAudio
        internalState.update {
            it.copy(
                isComparingStandardAudio = nextStandard,
                isPlayingSound = true,
                feedbackMessage = if (nextStandard) {
                    "Comparando: Alarma normal (1000 Hz estándar)"
                } else {
                    "Comparando: Tu perfil calibrado (${state.frequencyHz} Hz)"
                }
            )
        }
        val updated = internalState.value
        synthesizer.start(buildToneConfig(updated))
    }

    fun setVibrationPattern(pattern: VibrationPattern) {
        internalState.update { it.copy(vibrationPattern = pattern) }
        if (internalState.value.isTestingVibration) {
            haptics.startPattern(pattern, internalState.value.vibrationIntervalSeconds)
        }
    }

    fun setVibrationInterval(seconds: Int) {
        val clamped = seconds.coerceIn(1, 8)
        internalState.update { it.copy(vibrationIntervalSeconds = clamped) }
        if (internalState.value.isTestingVibration) {
            haptics.startPattern(internalState.value.vibrationPattern, clamped)
        }
    }

    fun setScreenFlashInSim(enabled: Boolean) {
        internalState.update { it.copy(screenFlashInSim = enabled) }
    }

    fun setCameraTorchInSim(enabled: Boolean) {
        internalState.update { it.copy(cameraTorchInSim = enabled) }
    }

    fun setEscalateAfter30sInSim(enabled: Boolean) {
        internalState.update { it.copy(escalateAfter30sInSim = enabled) }
    }

    fun setDismissChallengeInSim(challenge: DismissChallengeType) {
        internalState.update { it.copy(dismissChallengeInSim = challenge) }
    }

    fun setCustomProfileName(name: String) {
        internalState.update { it.copy(customProfileName = name) }
    }

    fun loadProfileIntoLab(profile: HearingProfileEntity) {
        internalState.update {
            it.copy(
                frequencyHz = profile.frequencyHz,
                secondaryFrequencyHz = profile.secondaryFrequencyHz,
                waveform = profile.waveform,
                cadence = profile.cadence,
                melody = profile.melody,
                tuningMode = profile.tuningMode,
                highPowerBoost = profile.highPowerBoost,
                screenFlashInSim = profile.isDeafOptimized || it.screenFlashInSim,
                isComparingStandardAudio = false,
                feedbackMessage = "Cargado: ${profile.name} (${profile.frequencyHz} Hz)"
            )
        }
        syncLiveAudio()
    }

    fun activateProfile(profile: HearingProfileEntity) {
        loadProfileIntoLab(profile)
        viewModelScope.launch {
            repository.activateProfile(profile.id)
            internalState.update {
                it.copy(feedbackMessage = "Perfil activo: ${profile.name}")
            }
        }
    }

    fun deleteProfile(profile: HearingProfileEntity) {
        viewModelScope.launch {
            val deleted = repository.deleteProfile(profile.id)
            internalState.update {
                it.copy(
                    feedbackMessage = if (deleted) {
                        "Perfil \"${profile.name}\" eliminado"
                    } else {
                        "Debes mantener al menos un perfil activo"
                    }
                )
            }
        }
    }

    fun toggleSoundPreview() {
        val state = internalState.value
        if (state.isPlayingSound) {
            synthesizer.stop()
            internalState.update { it.copy(isPlayingSound = false, isComparingStandardAudio = false) }
        } else {
            synthesizer.start(buildToneConfig(state))
            internalState.update { it.copy(isPlayingSound = true) }
        }
    }

    fun toggleVibrationPreview() {
        val state = internalState.value
        if (state.isTestingVibration) {
            haptics.stop()
            internalState.update { it.copy(isTestingVibration = false) }
        } else {
            haptics.startPattern(state.vibrationPattern, state.vibrationIntervalSeconds)
            internalState.update { it.copy(isTestingVibration = true) }
        }
    }

    fun stopAllPreviews() {
        synthesizer.stop()
        haptics.stop()
        internalState.update {
            it.copy(
                isPlayingSound = false,
                isTestingVibration = false,
                isComparingStandardAudio = false
            )
        }
    }

    fun saveCurrentAsProfile(isDeafMode: Boolean = false) {
        val state = internalState.value
        val name = state.customProfileName.trim().ifBlank {
            if (isDeafMode) "Modo Sordo · Táctil + Luz" else "${state.melody.shortName} · ${state.frequencyHz} Hz"
        }
        val entity = HearingProfileEntity(
            name = name,
            frequencyHz = state.frequencyHz,
            secondaryFrequencyHz = state.secondaryFrequencyHz,
            waveformName = state.waveform.name,
            cadenceName = state.cadence.name,
            melodyName = state.melody.name,
            tuningModeName = state.tuningMode.name,
            highPowerBoost = state.highPowerBoost,
            isActive = true,
            isDeafOptimized = isDeafMode
        )
        viewModelScope.launch {
            repository.saveProfileAndActivate(entity)
            internalState.update {
                it.copy(
                    customProfileName = "",
                    feedbackMessage = "Perfil \"$name\" guardado y activado"
                )
            }
        }
    }

    fun launchFullSimulation(context: Context) {
        stopAllPreviews()
        val state = internalState.value
        val payload = ActiveAlarmPayload(
            alarmId = -100L,
            label = "${state.melody.shortName} · ${state.frequencyHz} Hz",
            frequencyHz = state.frequencyHz,
            secondaryFrequencyHz = state.secondaryFrequencyHz,
            waveformName = state.waveform.name,
            cadenceName = state.cadence.name,
            melodyName = state.melody.name,
            tuningModeName = state.tuningMode.name,
            highPowerBoost = state.highPowerBoost,
            audioEnabled = true,
            gradualRamp = state.gradualRamp,
            vibrationEnabled = true,
            vibrationPatternName = state.vibrationPattern.name,
            vibrationIntervalSeconds = state.vibrationIntervalSeconds,
            screenFlashEnabled = state.screenFlashInSim,
            cameraTorchEnabled = state.cameraTorchInSim,
            escalateAfter30s = state.escalateAfter30sInSim,
            holdToDismissSeconds = 3,
            snoozeMinutes = 5,
            dismissChallengeName = state.dismissChallengeInSim.name,
            isSimulation = true
        )
        AlarmForegroundService.startSimulation(context, payload)
    }

    fun clearFeedback() {
        internalState.update { it.copy(feedbackMessage = null) }
    }

    private fun syncLiveAudio() {
        val state = internalState.value
        if (state.isPlayingSound) {
            synthesizer.updateConfig(buildToneConfig(state))
        }
    }

    private fun buildToneConfig(state: SoundLabInternalState): ToneConfig {
        if (state.isComparingStandardAudio) {
            return ToneConfig(
                frequencyHz = 1000,
                secondaryFrequencyHz = 1000,
                waveform = WaveformType.PURE_SINE,
                cadence = PulseCadence.RHYTHMIC,
                melody = AlarmMelody.CLASSIC_PULSE,
                tuningMode = MelodyTuningMode.MUSICAL_CENTERED,
                highPowerBoost = false,
                gradualRamp = false,
                useAlarmStream = state.useAlarmStream,
                maxGain = 0.65
            )
        }
        return ToneConfig(
            frequencyHz = state.frequencyHz,
            secondaryFrequencyHz = state.secondaryFrequencyHz,
            waveform = state.waveform,
            cadence = state.cadence,
            melody = state.melody,
            tuningMode = state.tuningMode,
            highPowerBoost = state.highPowerBoost,
            gradualRamp = state.gradualRamp,
            useAlarmStream = state.useAlarmStream,
            maxGain = if (state.highPowerBoost) 0.96 else 0.88
        )
    }

    override fun onCleared() {
        stopAllPreviews()
        super.onCleared()
    }

    class Factory(
        private val repository: AlarmakitRepository,
        private val synthesizer: ToneSynthesizer,
        private val haptics: HapticEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SoundLabViewModel(repository, synthesizer, haptics) as T
        }
    }
}
