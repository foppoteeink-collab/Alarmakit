package com.example.alarm

import android.content.Intent
import com.example.data.AlarmEntity
import com.example.model.AlarmMelody
import com.example.model.DismissChallengeType
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.VibrationPattern
import com.example.model.WaveformType

object AlarmExtras {
    const val ALARM_ID = "extra_alarm_id"
    const val LABEL = "extra_label"
    const val FREQUENCY_HZ = "extra_frequency_hz"
    const val SECONDARY_FREQUENCY_HZ = "extra_secondary_frequency_hz"
    const val WAVEFORM_NAME = "extra_waveform_name"
    const val CADENCE_NAME = "extra_cadence_name"
    const val MELODY_NAME = "extra_melody_name"
    const val TUNING_MODE_NAME = "extra_tuning_mode_name"
    const val HIGH_POWER_BOOST = "extra_high_power_boost"
    const val AUDIO_ENABLED = "extra_audio_enabled"
    const val GRADUAL_RAMP = "extra_gradual_ramp"
    const val VIBRATION_ENABLED = "extra_vibration_enabled"
    const val VIBRATION_PATTERN = "extra_vibration_pattern"
    const val VIBRATION_INTERVAL_SEC = "extra_vibration_interval_sec"
    const val SCREEN_FLASH = "extra_screen_flash"
    const val CAMERA_TORCH = "extra_camera_torch"
    const val ESCALATE_AFTER_30S = "extra_escalate_after_30s"
    const val HOLD_SECONDS = "extra_hold_seconds"
    const val SNOOZE_MINUTES = "extra_snooze_minutes"
    const val DISMISS_CHALLENGE = "extra_dismiss_challenge"
    const val WAKE_UP_CHECK_ENABLED = "extra_wake_up_check_enabled"
    const val IS_WAKE_UP_CHECK = "extra_is_wake_up_check"
    const val IS_TIMER = "extra_is_timer"
    const val IS_SNOOZE = "extra_is_snooze"
    const val IS_SIMULATION = "extra_is_simulation"
}

data class ActiveAlarmPayload(
    val alarmId: Long = -1L,
    val label: String = "Alarma Alarmakit",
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
    val snoozeMinutes: Int = 5,
    val dismissChallengeName: String = DismissChallengeType.HOLD.name,
    val wakeUpCheckEnabled: Boolean = false,
    val isWakeUpCheck: Boolean = false,
    val isTimer: Boolean = false,
    val isSnooze: Boolean = false,
    val isSimulation: Boolean = false
) {
    val waveform: WaveformType get() = WaveformType.fromName(waveformName)
    val cadence: PulseCadence get() = PulseCadence.fromName(cadenceName)
    val melody: AlarmMelody get() = AlarmMelody.fromName(melodyName)
    val tuningMode: MelodyTuningMode get() = MelodyTuningMode.fromName(tuningModeName)
    val vibrationPattern: VibrationPattern get() = VibrationPattern.fromName(vibrationPatternName)
    val dismissChallenge: DismissChallengeType get() = DismissChallengeType.fromName(dismissChallengeName)

    fun writeToIntent(intent: Intent): Intent = intent.apply {
        putExtra(AlarmExtras.ALARM_ID, alarmId)
        putExtra(AlarmExtras.LABEL, label)
        putExtra(AlarmExtras.FREQUENCY_HZ, frequencyHz)
        putExtra(AlarmExtras.SECONDARY_FREQUENCY_HZ, secondaryFrequencyHz)
        putExtra(AlarmExtras.WAVEFORM_NAME, waveformName)
        putExtra(AlarmExtras.CADENCE_NAME, cadenceName)
        putExtra(AlarmExtras.MELODY_NAME, melodyName)
        putExtra(AlarmExtras.TUNING_MODE_NAME, tuningModeName)
        putExtra(AlarmExtras.HIGH_POWER_BOOST, highPowerBoost)
        putExtra(AlarmExtras.AUDIO_ENABLED, audioEnabled)
        putExtra(AlarmExtras.GRADUAL_RAMP, gradualRamp)
        putExtra(AlarmExtras.VIBRATION_ENABLED, vibrationEnabled)
        putExtra(AlarmExtras.VIBRATION_PATTERN, vibrationPatternName)
        putExtra(AlarmExtras.VIBRATION_INTERVAL_SEC, vibrationIntervalSeconds)
        putExtra(AlarmExtras.SCREEN_FLASH, screenFlashEnabled)
        putExtra(AlarmExtras.CAMERA_TORCH, cameraTorchEnabled)
        putExtra(AlarmExtras.ESCALATE_AFTER_30S, escalateAfter30s)
        putExtra(AlarmExtras.HOLD_SECONDS, holdToDismissSeconds)
        putExtra(AlarmExtras.SNOOZE_MINUTES, snoozeMinutes)
        putExtra(AlarmExtras.DISMISS_CHALLENGE, dismissChallengeName)
        putExtra(AlarmExtras.WAKE_UP_CHECK_ENABLED, wakeUpCheckEnabled)
        putExtra(AlarmExtras.IS_WAKE_UP_CHECK, isWakeUpCheck)
        putExtra(AlarmExtras.IS_TIMER, isTimer)
        putExtra(AlarmExtras.IS_SNOOZE, isSnooze)
        putExtra(AlarmExtras.IS_SIMULATION, isSimulation)
    }

    companion object {
        fun fromAlarm(alarm: AlarmEntity, isSimulation: Boolean = false): ActiveAlarmPayload {
            return ActiveAlarmPayload(
                alarmId = alarm.id,
                label = alarm.label.ifBlank { "Alarma Alarmakit" },
                frequencyHz = alarm.frequencyHz,
                secondaryFrequencyHz = alarm.secondaryFrequencyHz,
                waveformName = alarm.waveformName,
                cadenceName = alarm.cadenceName,
                melodyName = alarm.melodyName,
                tuningModeName = alarm.tuningModeName,
                highPowerBoost = alarm.highPowerBoost,
                audioEnabled = alarm.audioEnabled,
                gradualRamp = alarm.gradualRamp,
                vibrationEnabled = alarm.vibrationEnabled,
                vibrationPatternName = alarm.vibrationPatternName,
                vibrationIntervalSeconds = alarm.vibrationIntervalSeconds,
                screenFlashEnabled = alarm.screenFlashEnabled,
                cameraTorchEnabled = alarm.cameraTorchEnabled,
                escalateAfter30s = alarm.escalateAfter30s,
                holdToDismissSeconds = alarm.holdToDismissSeconds.coerceIn(2, 6),
                snoozeMinutes = alarm.snoozeMinutes.coerceIn(1, 30),
                dismissChallengeName = alarm.dismissChallengeName,
                wakeUpCheckEnabled = alarm.wakeUpCheckEnabled,
                isWakeUpCheck = false,
                isTimer = false,
                isSnooze = false,
                isSimulation = isSimulation
            )
        }

        fun fromIntent(intent: Intent?): ActiveAlarmPayload {
            if (intent == null) return ActiveAlarmPayload()
            return ActiveAlarmPayload(
                alarmId = intent.getLongExtra(AlarmExtras.ALARM_ID, -1L),
                label = intent.getStringExtra(AlarmExtras.LABEL)?.takeIf { it.isNotBlank() } ?: "Alarma Alarmakit",
                frequencyHz = intent.getIntExtra(AlarmExtras.FREQUENCY_HZ, 500),
                secondaryFrequencyHz = intent.getIntExtra(AlarmExtras.SECONDARY_FREQUENCY_HZ, 850),
                waveformName = intent.getStringExtra(AlarmExtras.WAVEFORM_NAME) ?: WaveformType.HARMONIC_PULSE.name,
                cadenceName = intent.getStringExtra(AlarmExtras.CADENCE_NAME) ?: PulseCadence.RHYTHMIC.name,
                melodyName = intent.getStringExtra(AlarmExtras.MELODY_NAME) ?: AlarmMelody.CLASSIC_PULSE.name,
                tuningModeName = intent.getStringExtra(AlarmExtras.TUNING_MODE_NAME) ?: MelodyTuningMode.MUSICAL_CENTERED.name,
                highPowerBoost = intent.getBooleanExtra(AlarmExtras.HIGH_POWER_BOOST, false),
                audioEnabled = intent.getBooleanExtra(AlarmExtras.AUDIO_ENABLED, true),
                gradualRamp = intent.getBooleanExtra(AlarmExtras.GRADUAL_RAMP, true),
                vibrationEnabled = intent.getBooleanExtra(AlarmExtras.VIBRATION_ENABLED, true),
                vibrationPatternName = intent.getStringExtra(AlarmExtras.VIBRATION_PATTERN) ?: VibrationPattern.HEARTBEAT.name,
                vibrationIntervalSeconds = intent.getIntExtra(AlarmExtras.VIBRATION_INTERVAL_SEC, 2),
                screenFlashEnabled = intent.getBooleanExtra(AlarmExtras.SCREEN_FLASH, false),
                cameraTorchEnabled = intent.getBooleanExtra(AlarmExtras.CAMERA_TORCH, false),
                escalateAfter30s = intent.getBooleanExtra(AlarmExtras.ESCALATE_AFTER_30S, true),
                holdToDismissSeconds = intent.getIntExtra(AlarmExtras.HOLD_SECONDS, 3).coerceIn(2, 6),
                snoozeMinutes = intent.getIntExtra(AlarmExtras.SNOOZE_MINUTES, 5).coerceIn(1, 30),
                dismissChallengeName = intent.getStringExtra(AlarmExtras.DISMISS_CHALLENGE) ?: DismissChallengeType.HOLD.name,
                wakeUpCheckEnabled = intent.getBooleanExtra(AlarmExtras.WAKE_UP_CHECK_ENABLED, false),
                isWakeUpCheck = intent.getBooleanExtra(AlarmExtras.IS_WAKE_UP_CHECK, false),
                isTimer = intent.getBooleanExtra(AlarmExtras.IS_TIMER, false),
                isSnooze = intent.getBooleanExtra(AlarmExtras.IS_SNOOZE, false),
                isSimulation = intent.getBooleanExtra(AlarmExtras.IS_SIMULATION, false)
            )
        }
    }
}
