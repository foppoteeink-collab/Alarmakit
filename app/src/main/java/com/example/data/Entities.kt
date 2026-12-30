package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AlarmMelody
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.VibrationPattern
import com.example.model.WaveformType

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val label: String = "Despertar",
    val daysMask: Int = 0,
    val isEnabled: Boolean = true,
    val profileId: Long? = null,
    val profileName: String = "Perfil Personal",
    val frequencyHz: Int = 500,
    val secondaryFrequencyHz: Int = 850,
    val waveformName: String = WaveformType.HARMONIC_PULSE.name,
    val cadenceName: String = PulseCadence.RHYTHMIC.name,
    val melodyName: String = AlarmMelody.CLASSIC_PULSE.name,
    val tuningModeName: String = MelodyTuningMode.MUSICAL_CENTERED.name,
    val highPowerBoost: Boolean = false,
    val audioEnabled: Boolean = true,
    val gradualRamp: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val vibrationPatternName: String = VibrationPattern.HEARTBEAT.name,
    val vibrationIntervalSeconds: Int = 2,
    val screenFlashEnabled: Boolean = false,
    val cameraTorchEnabled: Boolean = false,
    val escalateAfter30s: Boolean = true,
    val holdToDismissSeconds: Int = 3,
    val snoozeMinutes: Int = 5
) {
    val waveform: WaveformType
        get() = WaveformType.fromName(waveformName)

    val cadence: PulseCadence
        get() = PulseCadence.fromName(cadenceName)

    val melody: AlarmMelody
        get() = AlarmMelody.fromName(melodyName)

    val tuningMode: MelodyTuningMode
        get() = MelodyTuningMode.fromName(tuningModeName)

    val vibrationPattern: VibrationPattern
        get() = VibrationPattern.fromName(vibrationPatternName)
}

@Entity(tableName = "hearing_profiles")
data class HearingProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val frequencyHz: Int,
    val secondaryFrequencyHz: Int = 900,
    val waveformName: String = WaveformType.HARMONIC_PULSE.name,
    val cadenceName: String = PulseCadence.RHYTHMIC.name,
    val melodyName: String = AlarmMelody.CLASSIC_PULSE.name,
    val tuningModeName: String = MelodyTuningMode.MUSICAL_CENTERED.name,
    val highPowerBoost: Boolean = false,
    val isActive: Boolean = false,
    val isDeafOptimized: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val waveform: WaveformType
        get() = WaveformType.fromName(waveformName)

    val cadence: PulseCadence
        get() = PulseCadence.fromName(cadenceName)

    val melody: AlarmMelody
        get() = AlarmMelody.fromName(melodyName)

    val tuningMode: MelodyTuningMode
        get() = MelodyTuningMode.fromName(tuningModeName)
}

@Entity(tableName = "calibration_points")
data class CalibrationPointEntity(
    @PrimaryKey val frequencyHz: Int,
    val ratingScore: Int,
    val testedAt: Long = System.currentTimeMillis()
)
