package com.example.data

import com.example.alarm.AlarmScheduler
import com.example.model.AlarmMelody
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.WaveformType
import kotlinx.coroutines.flow.Flow

class AlarmakitRepository(
    private val alarmDao: AlarmDao,
    private val profileDao: HearingProfileDao,
    private val calibrationDao: CalibrationDao,
    private val audiometryHistoryDao: AudiometryHistoryDao,
    private val preferences: AlarmPreferences,
    private val scheduler: AlarmScheduler
) {
    val alarms: Flow<List<AlarmEntity>> = alarmDao.observeAll()
    val profiles: Flow<List<HearingProfileEntity>> = profileDao.observeAll()
    val activeProfile: Flow<HearingProfileEntity?> = profileDao.observeActive()
    val calibrationPoints: Flow<List<CalibrationPointEntity>> = calibrationDao.observeAll()
    val audiometryHistory: Flow<List<AudiometryRecordEntity>> = audiometryHistoryDao.observeAll()
    val defaults: Flow<UserAlarmDefaults> = preferences.defaults

    suspend fun ensureAcousticPresets() {
        if (profileDao.count() == 0) {
            val firstId = profileDao.upsert(
                HearingProfileEntity(
                    name = "Sin audífonos (Cama · 3250 Hz)",
                    frequencyHz = 3250,
                    secondaryFrequencyHz = 6000,
                    waveformName = WaveformType.HARMONIC_PULSE.name,
                    cadenceName = PulseCadence.RHYTHMIC.name,
                    melodyName = AlarmMelody.MORNING_BIRDS.name,
                    tuningModeName = MelodyTuningMode.STRICT_BAND.name,
                    highPowerBoost = true,
                    isActive = true,
                    isDeafOptimized = false
                )
            )
            profileDao.upsert(
                HearingProfileEntity(
                    name = "Con audífonos (Suave · 2400 Hz)",
                    frequencyHz = 2400,
                    secondaryFrequencyHz = 4000,
                    waveformName = WaveformType.HARMONIC_PULSE.name,
                    cadenceName = PulseCadence.RHYTHMIC.name,
                    melodyName = AlarmMelody.ODE_TO_JOY.name,
                    tuningModeName = MelodyTuningMode.MUSICAL_CENTERED.name,
                    highPowerBoost = false,
                    isActive = false,
                    isDeafOptimized = false
                )
            )
            profileDao.upsert(
                HearingProfileEntity(
                    name = "Modo Sordo (Vibración + Luz)",
                    frequencyHz = 220,
                    secondaryFrequencyHz = 440,
                    waveformName = WaveformType.HARMONIC_PULSE.name,
                    cadenceName = PulseCadence.URGENT.name,
                    melodyName = AlarmMelody.CLASSIC_PULSE.name,
                    tuningModeName = MelodyTuningMode.STRICT_BAND.name,
                    highPowerBoost = true,
                    isActive = false,
                    isDeafOptimized = true
                )
            )
            profileDao.setActiveProfile(firstId)
        }
    }

    suspend fun getAlarmById(id: Long): AlarmEntity? = alarmDao.getById(id)

    suspend fun saveAlarm(alarm: AlarmEntity): Pair<Long, Long?> {
        val savedId = alarmDao.upsert(alarm)
        val persisted = alarm.copy(id = savedId)
        val nextTrigger = if (persisted.isEnabled) {
            scheduler.scheduleAlarm(persisted)
        } else {
            scheduler.cancelAlarm(savedId)
            null
        }
        return savedId to nextTrigger
    }

    suspend fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean): Long? {
        alarmDao.setEnabled(alarm.id, enabled)
        val updated = alarm.copy(isEnabled = enabled)
        return if (enabled) {
            scheduler.scheduleAlarm(updated)
        } else {
            scheduler.cancelAlarm(alarm.id)
            null
        }
    }

    suspend fun deleteAlarm(alarmId: Long) {
        scheduler.cancelAlarm(alarmId)
        alarmDao.deleteById(alarmId)
    }

    suspend fun saveProfileAndActivate(profile: HearingProfileEntity): Long {
        val id = profileDao.upsert(profile.copy(isActive = true))
        profileDao.setActiveProfile(id)
        return id
    }

    suspend fun activateProfile(profileId: Long) {
        profileDao.setActiveProfile(profileId)
    }

    suspend fun deleteProfile(profileId: Long): Boolean {
        if (profileDao.count() <= 1) return false
        val active = profileDao.getActive()
        profileDao.deleteById(profileId)
        if (active?.id == profileId) {
            profileDao.getFirstRemaining()?.let { fallback ->
                profileDao.setActiveProfile(fallback.id)
            }
        }
        return true
    }

    suspend fun saveCalibrationResults(
        points: List<CalibrationPointEntity>,
        recommendedProfile: HearingProfileEntity,
        historyRecord: AudiometryRecordEntity? = null
    ): Long {
        calibrationDao.clearAll()
        calibrationDao.upsertAll(points)
        val id = profileDao.upsert(recommendedProfile.copy(isActive = true))
        profileDao.setActiveProfile(id)
        if (historyRecord != null) {
            audiometryHistoryDao.insert(historyRecord)
        }
        return id
    }

    suspend fun deleteAudiometryRecord(id: Long) {
        audiometryHistoryDao.deleteById(id)
    }

    suspend fun updateDefaults(holdSeconds: Int, snoozeMinutes: Int) {
        preferences.updateDefaults(holdSeconds, snoozeMinutes)
    }

    suspend fun setAutoBoostAlarmVolume(enabled: Boolean) {
        preferences.setAutoBoostAlarmVolume(enabled)
    }

    suspend fun setDefaultWakeUpCheck(enabled: Boolean) {
        preferences.setDefaultWakeUpCheck(enabled)
    }
}
