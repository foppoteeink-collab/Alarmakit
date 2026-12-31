package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AudiometryPhotoAnalyzer
import com.example.data.AlarmakitRepository
import com.example.data.AudiometryRecordEntity
import com.example.data.CalibrationPointEntity
import com.example.data.HearingProfileEntity
import com.example.engine.ClinicalAudiogram
import com.example.engine.ClinicalAudiometryEngine
import com.example.engine.ClinicalProfileRecommendation
import com.example.engine.HapticEngine
import com.example.engine.ToneConfig
import com.example.engine.ToneSynthesizer
import com.example.model.AlarmMelody
import com.example.model.AudioEarChannel
import com.example.model.CALIBRATION_FREQUENCIES_HZ
import com.example.model.HearingRating
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.WaveformType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CalibrationViewModel"

enum class CalibrationPhase {
    INTRO,
    TESTING,
    RESULTS,
    CLINICAL_INPUT
}

enum class InAppTestMode(val displayName: String, val subtitle: String) {
    SPEAKER_BOTH("Altavoz (Ambos)", "10 frecuencias con el parlante del celular"),
    HEADPHONES_BINAURAL("Audífonos (OI y OD)", "Mide primero oído izquierdo y luego derecho")
}

enum class TestVolumeLevel(val label: String, val gain: Double) {
    SOFT("Suave", 0.42),
    MEDIUM("Medio", 0.72),
    HIGH("Fuerte", 0.96)
}

data class TestStepSpec(
    val frequencyHz: Int,
    val earChannel: AudioEarChannel
)

data class CalibrationRecommendation(
    val primaryHz: Int,
    val secondaryHz: Int,
    val waveform: WaveformType,
    val melody: AlarmMelody,
    val tuningMode: MelodyTuningMode,
    val highPowerBoost: Boolean,
    val isDeafOptimized: Boolean,
    val summaryText: String
)

private val HEADPHONE_BINAURAL_BANDS = listOf(250, 500, 1000, 2000, 3000, 4000, 6000)

private data class CalibrationInternalState(
    val phase: CalibrationPhase = CalibrationPhase.INTRO,
    val testMode: InAppTestMode = InAppTestMode.SPEAKER_BOTH,
    val testVolume: TestVolumeLevel = TestVolumeLevel.MEDIUM,
    val currentStepIndex: Int = 0,
    val isPlayingTone: Boolean = false,
    val isPlayingStandardCompare: Boolean = false,
    val ratings: Map<Int, HearingRating> = emptyMap(),
    val leftEarRatings: Map<Int, HearingRating> = emptyMap(),
    val rightEarRatings: Map<Int, HearingRating> = emptyMap(),
    val profileName: String = "Mi Perfil Auditivo",
    val clinicalAudiogram: ClinicalAudiogram = ClinicalAudiogram(),
    val clinicalProfileName: String = "Mi Audiometría Clínica",
    val lastClinicalSource: String = "CLINICAL_MANUAL",
    val isAnalyzingPhoto: Boolean = false,
    val analysisStatusMessage: String? = null,
    val analysisError: String? = null,
    val savedMessage: String? = null
)

data class CalibrationUiState(
    val phase: CalibrationPhase = CalibrationPhase.INTRO,
    val testMode: InAppTestMode = InAppTestMode.SPEAKER_BOTH,
    val testVolume: TestVolumeLevel = TestVolumeLevel.MEDIUM,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = CALIBRATION_FREQUENCIES_HZ.size,
    val currentFrequencyHz: Int = CALIBRATION_FREQUENCIES_HZ.first(),
    val currentEarChannel: AudioEarChannel = AudioEarChannel.BOTH,
    val isPlayingTone: Boolean = false,
    val isPlayingStandardCompare: Boolean = false,
    val ratings: Map<Int, HearingRating> = emptyMap(),
    val leftEarRatings: Map<Int, HearingRating> = emptyMap(),
    val rightEarRatings: Map<Int, HearingRating> = emptyMap(),
    val savedPoints: List<CalibrationPointEntity> = emptyList(),
    val audiometryHistory: List<AudiometryRecordEntity> = emptyList(),
    val recommendation: CalibrationRecommendation? = null,
    val profileName: String = "Mi Perfil Auditivo",
    val clinicalAudiogram: ClinicalAudiogram = ClinicalAudiogram(),
    val clinicalRecommendation: ClinicalProfileRecommendation = ClinicalAudiometryEngine.computeOptimalProfile(ClinicalAudiogram()),
    val clinicalPlainLanguageSummary: String = "",
    val clinicalProfileName: String = "Mi Audiometría Clínica",
    val isAnalyzingPhoto: Boolean = false,
    val analysisStatusMessage: String? = null,
    val analysisError: String? = null,
    val savedMessage: String? = null
)

class CalibrationViewModel(
    private val repository: AlarmakitRepository,
    private val synthesizer: ToneSynthesizer,
    private val haptics: HapticEngine,
    private val photoAnalyzer: AudiometryPhotoAnalyzer
) : ViewModel() {

    private val internalState = MutableStateFlow(CalibrationInternalState())

    private fun buildSteps(mode: InAppTestMode): List<TestStepSpec> = when (mode) {
        InAppTestMode.SPEAKER_BOTH -> CALIBRATION_FREQUENCIES_HZ.map {
            TestStepSpec(it, AudioEarChannel.BOTH)
        }
        InAppTestMode.HEADPHONES_BINAURAL -> {
            HEADPHONE_BINAURAL_BANDS.map { TestStepSpec(it, AudioEarChannel.LEFT) } +
                HEADPHONE_BINAURAL_BANDS.map { TestStepSpec(it, AudioEarChannel.RIGHT) }
        }
    }

    val uiState: StateFlow<CalibrationUiState> = combine(
        internalState,
        repository.calibrationPoints,
        repository.audiometryHistory
    ) { state, savedPoints, history ->
        val steps = buildSteps(state.testMode)
        val step = steps.getOrElse(state.currentStepIndex) { steps.first() }
        val recommendation = if (state.phase == CalibrationPhase.RESULTS) {
            computeInAppRecommendation(
                testMode = state.testMode,
                testVolume = state.testVolume,
                combinedRatings = state.ratings,
                leftRatings = state.leftEarRatings,
                rightRatings = state.rightEarRatings
            )
        } else {
            null
        }
        val clinicalRec = ClinicalAudiometryEngine.computeOptimalProfile(state.clinicalAudiogram)
        val plainSummary = buildPlainLanguageSummary(state.clinicalAudiogram, clinicalRec)

        CalibrationUiState(
            phase = state.phase,
            testMode = state.testMode,
            testVolume = state.testVolume,
            currentStepIndex = state.currentStepIndex,
            totalSteps = steps.size,
            currentFrequencyHz = step.frequencyHz,
            currentEarChannel = step.earChannel,
            isPlayingTone = state.isPlayingTone,
            isPlayingStandardCompare = state.isPlayingStandardCompare,
            ratings = state.ratings,
            leftEarRatings = state.leftEarRatings,
            rightEarRatings = state.rightEarRatings,
            savedPoints = savedPoints,
            audiometryHistory = history,
            recommendation = recommendation,
            profileName = state.profileName,
            clinicalAudiogram = state.clinicalAudiogram,
            clinicalRecommendation = clinicalRec,
            clinicalPlainLanguageSummary = plainSummary,
            clinicalProfileName = state.clinicalProfileName,
            isAnalyzingPhoto = state.isAnalyzingPhoto,
            analysisStatusMessage = state.analysisStatusMessage,
            analysisError = state.analysisError,
            savedMessage = state.savedMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalibrationUiState()
    )

    // --- In-App Guided Hearing Test ---

    fun setTestMode(mode: InAppTestMode) {
        internalState.update { it.copy(testMode = mode) }
    }

    fun setTestVolume(level: TestVolumeLevel) {
        internalState.update { it.copy(testVolume = level) }
        if (internalState.value.phase == CalibrationPhase.TESTING && internalState.value.isPlayingTone) {
            playCurrentTone()
        }
    }

    fun startTest() {
        stopTone()
        val mode = internalState.value.testMode
        val vol = internalState.value.testVolume
        internalState.update {
            it.copy(
                phase = CalibrationPhase.TESTING,
                testMode = mode,
                testVolume = vol,
                currentStepIndex = 0,
                isPlayingTone = false,
                isPlayingStandardCompare = false,
                ratings = emptyMap(),
                leftEarRatings = emptyMap(),
                rightEarRatings = emptyMap(),
                profileName = "Mi Perfil Auditivo"
            )
        }
        playCurrentTone()
    }

    fun toggleCurrentTone() {
        if (internalState.value.isPlayingTone) {
            stopTone()
        } else {
            playCurrentTone()
        }
    }

    private fun playCurrentTone() {
        val state = internalState.value
        val steps = buildSteps(state.testMode)
        val step = steps.getOrElse(state.currentStepIndex) { steps.first() }
        synthesizer.stop()
        synthesizer.start(
            ToneConfig(
                frequencyHz = step.frequencyHz,
                secondaryFrequencyHz = step.frequencyHz,
                waveform = WaveformType.PURE_SINE,
                cadence = PulseCadence.RHYTHMIC,
                melody = AlarmMelody.CLASSIC_PULSE,
                highPowerBoost = state.testVolume == TestVolumeLevel.HIGH,
                earChannel = step.earChannel,
                gradualRamp = false,
                useAlarmStream = false,
                maxGain = state.testVolume.gain
            )
        )
        internalState.update { it.copy(isPlayingTone = true, isPlayingStandardCompare = false) }
    }

    fun stopTone() {
        synthesizer.stop()
        internalState.update { it.copy(isPlayingTone = false, isPlayingStandardCompare = false) }
    }

    fun recordRating(rating: HearingRating) {
        haptics.pulseTick(35L, 170)
        stopTone()
        val state = internalState.value
        val steps = buildSteps(state.testMode)
        val step = steps.getOrElse(state.currentStepIndex) { return }

        val updatedLeft = if (step.earChannel == AudioEarChannel.LEFT) {
            state.leftEarRatings + (step.frequencyHz to rating)
        } else {
            state.leftEarRatings
        }
        val updatedRight = if (step.earChannel == AudioEarChannel.RIGHT) {
            state.rightEarRatings + (step.frequencyHz to rating)
        } else {
            state.rightEarRatings
        }

        val updatedCombined = when (step.earChannel) {
            AudioEarChannel.BOTH -> state.ratings + (step.frequencyHz to rating)
            AudioEarChannel.LEFT, AudioEarChannel.RIGHT -> {
                val bestScore = maxOf(
                    updatedLeft[step.frequencyHz]?.score ?: 0,
                    updatedRight[step.frequencyHz]?.score ?: 0
                )
                state.ratings + (step.frequencyHz to HearingRating.fromScore(bestScore))
            }
        }

        if (state.currentStepIndex + 1 < steps.size) {
            internalState.update {
                it.copy(
                    ratings = updatedCombined,
                    leftEarRatings = updatedLeft,
                    rightEarRatings = updatedRight,
                    currentStepIndex = it.currentStepIndex + 1,
                    isPlayingTone = false
                )
            }
            playCurrentTone()
        } else {
            val rec = computeInAppRecommendation(
                testMode = state.testMode,
                testVolume = state.testVolume,
                combinedRatings = updatedCombined,
                leftRatings = updatedLeft,
                rightRatings = updatedRight
            )
            val suggestedName = if (rec.isDeafOptimized) {
                "Perfil Táctil + Luz"
            } else {
                "Mi Zona ${rec.primaryHz} Hz"
            }
            internalState.update {
                it.copy(
                    ratings = updatedCombined,
                    leftEarRatings = updatedLeft,
                    rightEarRatings = updatedRight,
                    phase = CalibrationPhase.RESULTS,
                    profileName = suggestedName,
                    isPlayingTone = false
                )
            }
        }
    }

    fun stepBack() {
        stopTone()
        val idx = internalState.value.currentStepIndex
        if (idx > 0) {
            internalState.update { it.copy(currentStepIndex = idx - 1, isPlayingTone = false) }
            playCurrentTone()
        } else {
            internalState.update { it.copy(phase = CalibrationPhase.INTRO, isPlayingTone = false) }
        }
    }

    fun updateProfileName(name: String) {
        internalState.update { it.copy(profileName = name) }
    }

    fun previewRecommendedTone() {
        val state = internalState.value
        val rec = computeInAppRecommendation(
            testMode = state.testMode,
            testVolume = state.testVolume,
            combinedRatings = state.ratings,
            leftRatings = state.leftEarRatings,
            rightRatings = state.rightEarRatings
        )
        if (state.isPlayingTone && !state.isPlayingStandardCompare) {
            stopTone()
        } else {
            synthesizer.stop()
            synthesizer.start(
                ToneConfig(
                    frequencyHz = rec.primaryHz,
                    secondaryFrequencyHz = rec.secondaryHz,
                    waveform = rec.waveform,
                    cadence = PulseCadence.RHYTHMIC,
                    melody = rec.melody,
                    tuningMode = rec.tuningMode,
                    highPowerBoost = rec.highPowerBoost,
                    gradualRamp = false,
                    useAlarmStream = false,
                    maxGain = if (rec.highPowerBoost) 0.96 else 0.84
                )
            )
            internalState.update { it.copy(isPlayingTone = true, isPlayingStandardCompare = false) }
        }
    }

    fun previewStandardComparisonTone() {
        val state = internalState.value
        if (state.isPlayingTone && state.isPlayingStandardCompare) {
            stopTone()
        } else {
            synthesizer.stop()
            synthesizer.start(
                ToneConfig(
                    frequencyHz = 1000,
                    secondaryFrequencyHz = 1000,
                    waveform = WaveformType.PURE_SINE,
                    cadence = PulseCadence.RHYTHMIC,
                    melody = AlarmMelody.CLASSIC_PULSE,
                    tuningMode = MelodyTuningMode.MUSICAL_CENTERED,
                    highPowerBoost = false,
                    gradualRamp = false,
                    useAlarmStream = false,
                    maxGain = 0.65
                )
            )
            internalState.update { it.copy(isPlayingTone = true, isPlayingStandardCompare = true) }
        }
    }

    fun saveCalibratedProfile(onComplete: () -> Unit = {}) {
        stopTone()
        val state = internalState.value
        val rec = computeInAppRecommendation(
            testMode = state.testMode,
            testVolume = state.testVolume,
            combinedRatings = state.ratings,
            leftRatings = state.leftEarRatings,
            rightRatings = state.rightEarRatings
        )
        val entities = CALIBRATION_FREQUENCIES_HZ.map { hz ->
            CalibrationPointEntity(
                frequencyHz = hz,
                ratingScore = (state.ratings[hz] ?: HearingRating.NOT_HEARD).score
            )
        }
        val cleanName = state.profileName.trim().ifBlank { "Mi Perfil ${rec.primaryHz} Hz" }
        val profile = HearingProfileEntity(
            name = cleanName,
            frequencyHz = rec.primaryHz,
            secondaryFrequencyHz = rec.secondaryHz,
            waveformName = rec.waveform.name,
            cadenceName = if (rec.isDeafOptimized) PulseCadence.URGENT.name else PulseCadence.RHYTHMIC.name,
            melodyName = rec.melody.name,
            tuningModeName = rec.tuningMode.name,
            highPowerBoost = rec.highPowerBoost,
            isActive = true,
            isDeafOptimized = rec.isDeafOptimized
        )
        val historyRecord = AudiometryRecordEntity(
            title = cleanName,
            sourceType = if (state.testMode == InAppTestMode.HEADPHONES_BINAURAL) "IN_APP_HEADPHONES" else "IN_APP_SPEAKER",
            rightPtaDb = -1,
            leftPtaDb = -1,
            recommendedHz = rec.primaryHz,
            secondaryHz = rec.secondaryHz,
            highPowerRecommended = rec.highPowerBoost,
            isDeafOptimized = rec.isDeafOptimized,
            plainSummary = rec.summaryText
        )
        viewModelScope.launch {
            repository.saveCalibrationResults(entities, profile, historyRecord)
            internalState.update {
                it.copy(
                    phase = CalibrationPhase.INTRO,
                    savedMessage = "Perfil \"${profile.name}\" guardado en tu historial y activado"
                )
            }
            onComplete()
        }
    }

    // --- Clinical Audiometry Upload (AI Photo + Manual OD/OI Entry) ---

    fun openClinicalAudiometry() {
        stopTone()
        internalState.update {
            it.copy(
                phase = CalibrationPhase.CLINICAL_INPUT,
                analysisError = null
            )
        }
    }

    fun returnToIntro() {
        stopTone()
        internalState.update {
            it.copy(
                phase = CalibrationPhase.INTRO,
                isPlayingTone = false,
                isPlayingStandardCompare = false,
                analysisError = null
            )
        }
    }

    fun updateClinicalEarDb(isRightEar: Boolean, frequencyHz: Int, db: Int) {
        val clamped = db.coerceIn(0, 120)
        internalState.update { state ->
            val current = state.clinicalAudiogram
            val updated = if (isRightEar) {
                current.copy(rightEarDb = current.rightEarDb + (frequencyHz to clamped))
            } else {
                current.copy(leftEarDb = current.leftEarDb + (frequencyHz to clamped))
            }
            state.copy(clinicalAudiogram = updated)
        }
    }

    fun setClinicalBoneConductionStrong(strong: Boolean) {
        internalState.update { state ->
            val current = state.clinicalAudiogram
            state.copy(
                clinicalAudiogram = current.copy(
                    rightBoneLowDb = if (strong) 35 else null
                )
            )
        }
    }

    fun updateClinicalProfileName(name: String) {
        internalState.update { it.copy(clinicalProfileName = name) }
    }

    fun analyzeClinicalPhotos(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        stopTone()
        viewModelScope.launch {
            internalState.update {
                it.copy(
                    phase = CalibrationPhase.CLINICAL_INPUT,
                    isAnalyzingPhoto = true,
                    analysisError = null,
                    analysisStatusMessage = "Leyendo curvas OD y OI de tu audiometría..."
                )
            }
            try {
                val result = photoAnalyzer.analyzePhotos(
                    context = context.applicationContext,
                    uris = uris,
                    currentAudiogram = internalState.value.clinicalAudiogram
                )
                val rec = ClinicalAudiometryEngine.computeOptimalProfile(result.audiogram)
                internalState.update {
                    it.copy(
                        clinicalAudiogram = result.audiogram,
                        clinicalProfileName = "Mi Audiometría · ${rec.primaryHz} Hz",
                        lastClinicalSource = "CLINICAL_AI",
                        isAnalyzingPhoto = false,
                        analysisStatusMessage = result.summaryEs,
                        analysisError = null
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audiometry photo analysis timed out", e)
                internalState.update {
                    it.copy(
                        isAnalyzingPhoto = false,
                        analysisStatusMessage = null,
                        analysisError = "El análisis tardó demasiado. Intenta con una foto más clara o ajusta los dB manualmente."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audiometry photo analysis failed", e)
                internalState.update {
                    it.copy(
                        isAnalyzingPhoto = false,
                        analysisStatusMessage = null,
                        analysisError = e.localizedMessage
                            ?: "No se pudo leer la imagen. Puedes ajustar tus dB manualmente aquí abajo."
                    )
                }
            }
        }
    }

    fun previewClinicalRecommended() {
        val state = internalState.value
        val rec = ClinicalAudiometryEngine.computeOptimalProfile(state.clinicalAudiogram)
        if (state.isPlayingTone && !state.isPlayingStandardCompare) {
            stopTone()
        } else {
            synthesizer.stop()
            synthesizer.start(
                ToneConfig(
                    frequencyHz = rec.primaryHz,
                    secondaryFrequencyHz = rec.secondaryHz,
                    waveform = rec.waveform,
                    cadence = PulseCadence.RHYTHMIC,
                    melody = rec.melody,
                    tuningMode = rec.tuningMode,
                    highPowerBoost = rec.highPowerBoost,
                    trebleHarmonicHz = rec.secondaryHz.takeIf { it >= 4000 } ?: 0,
                    gradualRamp = false,
                    useAlarmStream = false,
                    maxGain = if (rec.highPowerBoost) 0.98 else 0.85
                )
            )
            internalState.update { it.copy(isPlayingTone = true, isPlayingStandardCompare = false) }
        }
    }

    fun saveClinicalProfile(onComplete: () -> Unit = {}) {
        stopTone()
        val state = internalState.value
        val audiogram = state.clinicalAudiogram
        val rec = ClinicalAudiometryEngine.computeOptimalProfile(audiogram)
        val plainSummary = buildPlainLanguageSummary(audiogram, rec)

        val points = CALIBRATION_FREQUENCIES_HZ.map { hz ->
            val nearestClinicalHz = audiogram.leftEarDb.keys.minByOrNull { kotlin.math.abs(it - hz) } ?: 1000
            val bestDb = minOf(
                audiogram.rightEarDb[nearestClinicalHz] ?: 75,
                audiogram.leftEarDb[nearestClinicalHz] ?: 75
            )
            val score = when {
                bestDb <= 45 -> HearingRating.CLEAR.score
                bestDb <= 75 -> HearingRating.FAINT.score
                else -> HearingRating.NOT_HEARD.score
            }
            CalibrationPointEntity(frequencyHz = hz, ratingScore = score)
        }

        val cleanName = state.clinicalProfileName.trim().ifBlank { "Mi Audiometría · ${rec.primaryHz} Hz" }
        val profile = HearingProfileEntity(
            name = cleanName,
            frequencyHz = rec.primaryHz,
            secondaryFrequencyHz = rec.secondaryHz,
            waveformName = rec.waveform.name,
            cadenceName = if (rec.isDeafOptimized) PulseCadence.URGENT.name else PulseCadence.RHYTHMIC.name,
            melodyName = rec.melody.name,
            tuningModeName = rec.tuningMode.name,
            highPowerBoost = rec.highPowerBoost,
            isActive = true,
            isDeafOptimized = rec.isDeafOptimized
        )

        val historyRecord = AudiometryRecordEntity(
            title = cleanName,
            sourceType = state.lastClinicalSource,
            rightPtaDb = rec.rightPtaDb,
            leftPtaDb = rec.leftPtaDb,
            recommendedHz = rec.primaryHz,
            secondaryHz = rec.secondaryHz,
            highPowerRecommended = rec.highPowerBoost,
            isDeafOptimized = rec.isDeafOptimized,
            plainSummary = plainSummary,
            rightEarSerialized = serializeEarMap(audiogram.rightEarDb),
            leftEarSerialized = serializeEarMap(audiogram.leftEarDb)
        )

        viewModelScope.launch {
            repository.saveCalibrationResults(points, profile, historyRecord)
            internalState.update {
                it.copy(
                    phase = CalibrationPhase.INTRO,
                    savedMessage = "Audiometría guardada en tu historial y activada (${rec.primaryHz} Hz)"
                )
            }
            onComplete()
        }
    }

    fun applyHistoryRecord(record: AudiometryRecordEntity) {
        viewModelScope.launch {
            val profile = HearingProfileEntity(
                name = record.title,
                frequencyHz = record.recommendedHz,
                secondaryFrequencyHz = record.secondaryHz,
                waveformName = WaveformType.HARMONIC_PULSE.name,
                cadenceName = if (record.isDeafOptimized) PulseCadence.URGENT.name else PulseCadence.RHYTHMIC.name,
                melodyName = if (record.isDeafOptimized) AlarmMelody.CLASSIC_PULSE.name else AlarmMelody.MORNING_BIRDS.name,
                tuningModeName = MelodyTuningMode.STRICT_BAND.name,
                highPowerBoost = record.highPowerRecommended,
                isActive = true,
                isDeafOptimized = record.isDeafOptimized
            )
            repository.saveProfileAndActivate(profile)
            internalState.update {
                it.copy(savedMessage = "Calibración \"${record.title}\" (${record.recommendedHz} Hz) activada")
            }
        }
    }

    fun deleteHistoryRecord(record: AudiometryRecordEntity) {
        viewModelScope.launch {
            repository.deleteAudiometryRecord(record.id)
            internalState.update {
                it.copy(savedMessage = "Registro eliminado del historial")
            }
        }
    }

    fun clearSavedMessage() {
        internalState.update { it.copy(savedMessage = null) }
    }

    private fun serializeEarMap(map: Map<Int, Int>): String =
        map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

    private fun buildPlainLanguageSummary(
        audiogram: ClinicalAudiogram,
        rec: ClinicalProfileRecommendation
    ): String {
        val betterEarText = when {
            rec.leftPtaDb + 5 < rec.rightPtaDb -> "Tu oído izquierdo (${rec.leftPtaDb} dB) percibe mejor que el derecho (${rec.rightPtaDb} dB)."
            rec.rightPtaDb + 5 < rec.leftPtaDb -> "Tu oído derecho (${rec.rightPtaDb} dB) percibe mejor que el izquierdo (${rec.leftPtaDb} dB)."
            else -> "Ambos oídos están en un nivel similar (OD ${rec.rightPtaDb} dB / OI ${rec.leftPtaDb} dB)."
        }

        val severityPlain = when {
            rec.isDeafOptimized -> "Como los umbrales son muy profundos, no dependemos solo del sonido: activamos vibración fuerte, parpadeo de pantalla y flash como señal principal."
            rec.highPowerBoost -> "Al tener pérdida moderada-severa, una alarma común suele pasar desapercibida. Por eso enfocamos la energía en ${rec.primaryHz} Hz con Potencia Alta y refuerzo en ${rec.secondaryHz} Hz."
            else -> "Tus oídos responden bien en la zona de ${rec.primaryHz} Hz; adaptamos las melodías a ese rango para despertar con claridad sin lastimar."
        }

        val boneNote = if ((audiogram.rightBoneLowDb ?: 100) <= 45) {
            " Además, tu buena conducción ósea ayuda a que la vibración del celular en la almohada o mesa te despierte con seguridad."
        } else {
            ""
        }

        return "$betterEarText $severityPlain$boneNote"
    }

    private fun computeInAppRecommendation(
        testMode: InAppTestMode,
        testVolume: TestVolumeLevel,
        combinedRatings: Map<Int, HearingRating>,
        leftRatings: Map<Int, HearingRating>,
        rightRatings: Map<Int, HearingRating>
    ): CalibrationRecommendation {
        val testedFreqs = if (testMode == InAppTestMode.HEADPHONES_BINAURAL) {
            HEADPHONE_BINAURAL_BANDS
        } else {
            CALIBRATION_FREQUENCIES_HZ
        }
        val clearBands = testedFreqs.filter { combinedRatings[it] == HearingRating.CLEAR }
        val faintBands = testedFreqs.filter { combinedRatings[it] == HearingRating.FAINT }

        val earBalanceSummary = if (testMode == InAppTestMode.HEADPHONES_BINAURAL) {
            val leftScore = leftRatings.values.sumOf { it.score }
            val rightScore = rightRatings.values.sumOf { it.score }
            when {
                leftScore > rightScore + 1 -> "Tu oído izquierdo (OI) respondió con mayor claridad; calibramos la alarma a esa curva. "
                rightScore > leftScore + 1 -> "Tu oído derecho (OD) respondió con mayor claridad; calibramos la alarma a esa curva. "
                else -> "Ambos oídos respondieron de forma equilibrada. "
            }
        } else {
            ""
        }

        val needsHighPower = testVolume == TestVolumeLevel.HIGH || clearBands.size <= 2

        return when {
            clearBands.size >= 2 -> {
                val speakerFriendly = clearBands.filter { it in 1500..4000 }
                val primary = if (speakerFriendly.isNotEmpty()) {
                    speakerFriendly[speakerFriendly.size / 2]
                } else {
                    clearBands[clearBands.size / 2]
                }
                val secondary = clearBands.lastOrNull { it != primary } ?: (primary + 500).coerceAtMost(6000)
                CalibrationRecommendation(
                    primaryHz = primary,
                    secondaryHz = secondary,
                    waveform = WaveformType.HARMONIC_PULSE,
                    melody = AlarmMelody.ODE_TO_JOY,
                    tuningMode = MelodyTuningMode.MUSICAL_CENTERED,
                    highPowerBoost = needsHighPower,
                    isDeafOptimized = false,
                    summaryText = "${earBalanceSummary}Escuchas con claridad ${clearBands.size} bandas (${clearBands.first()}–${clearBands.last()} Hz). Centramos la melodía en $primary Hz" +
                        if (needsHighPower) " con Modo Potencia Alta." else "."
                )
            }
            clearBands.size == 1 -> {
                val primary = clearBands.first()
                val secondary = faintBands.firstOrNull() ?: (primary * 3 / 2).coerceAtMost(6000)
                CalibrationRecommendation(
                    primaryHz = primary,
                    secondaryHz = secondary,
                    waveform = WaveformType.HARMONIC_PULSE,
                    melody = AlarmMelody.ODE_TO_JOY,
                    tuningMode = MelodyTuningMode.STRICT_BAND,
                    highPowerBoost = true,
                    isDeafOptimized = false,
                    summaryText = "${earBalanceSummary}Tu banda más clara es $primary Hz. Aplicamos Rango Estricto (±250 Hz) y Modo Potencia Alta justo en esa ventana."
                )
            }
            faintBands.isNotEmpty() -> {
                val primary = faintBands.firstOrNull { it in 1500..4000 } ?: faintBands.first()
                val secondary = faintBands.lastOrNull()?.takeIf { it != primary } ?: (primary * 2).coerceAtMost(6000)
                CalibrationRecommendation(
                    primaryHz = primary,
                    secondaryHz = secondary,
                    waveform = WaveformType.HARMONIC_PULSE,
                    melody = AlarmMelody.CLASSIC_PULSE,
                    tuningMode = MelodyTuningMode.STRICT_BAND,
                    highPowerBoost = true,
                    isDeafOptimized = false,
                    summaryText = "${earBalanceSummary}Percibes tonos suaves alrededor de $primary Hz. Activamos Modo Potencia Alta con Pulso Armónico y vibración intensa."
                )
            }
            else -> {
                CalibrationRecommendation(
                    primaryHz = 220,
                    secondaryHz = 440,
                    waveform = WaveformType.HARMONIC_PULSE,
                    melody = AlarmMelody.CLASSIC_PULSE,
                    tuningMode = MelodyTuningMode.STRICT_BAND,
                    highPowerBoost = true,
                    isDeafOptimized = true,
                    summaryText = "${earBalanceSummary}No se marcaron tonos audibles en la prueba. Activamos el perfil táctil (vibración intensa + parpadeo visual de pantalla)."
                )
            }
        }
    }

    override fun onCleared() {
        stopTone()
        super.onCleared()
    }

    class Factory(
        private val repository: AlarmakitRepository,
        private val synthesizer: ToneSynthesizer,
        private val haptics: HapticEngine,
        private val photoAnalyzer: AudiometryPhotoAnalyzer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalibrationViewModel(repository, synthesizer, haptics, photoAnalyzer) as T
        }
    }
}
