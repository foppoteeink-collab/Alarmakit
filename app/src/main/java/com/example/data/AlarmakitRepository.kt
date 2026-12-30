package com.example.data

import com.example.alarm.AlarmScheduler
import com.example.model.PulseCadence
import com.example.model.WaveformType
import kotlinx.coroutines.flow.Flow

class AlarmakitRepository(
    private val alarmDao: AlarmDao,
    private val profileDao: HearingProfileDao,
    private val calibrationDao: CalibrationDao,
    private val preferences: AlarmPreferences,
    private val scheduler: AlarmScheduler
) {
    val alarms: Flow<List<AlarmEntity>> = alarmDao.observeAll()
    val profiles: Flow<List<HearingProfileEntity>> = profileDao.observeAll()
    val activeProfile: Flow<HearingProfileEntity?> = profileDao.observeActive()
    val calibrationPoints: Flow<List<CalibrationPointEntity>> = calibrationDao.observeAll()
    val defaults: Flow<UserAlarmDefaults> = preferences.defaults

    suspend fun ensureAcousticPresets() {
        if (profileDao.count() == 0) {
            val firstId = profileDao.upsert(
                HearingProfileEntity(
                    name = "Zona 3000–3500 Hz · Pájaros",
                    frequencyHz = 3250,
                    secondaryFrequencyHz = 6000,
                    waveformName = WaveformType.HARMONIC_PULSE.name,
                    cadenceName = PulseCadence.RHYTHMIC.name,
                    melodyName = com.example.model.AlarmMelody.MORNING_BIRDS.name,
                    tuningModeName = com.example.model.MelodyTuningMode.STRICT_BAND.name,
                    highPowerBoost = true,
                    isActive = true,
                    isDeafOptimized = false
                )
            )
            profileDao.upsert(
                HearingProfileEntity(
                    name = "Potencia Alta · Himno Alegría",
                    frequencyHz = 2600,
                    secondaryFrequencyHz = 6000,
                    waveformName = WaveformType.HARMONIC_PULSE.name,
                    cadenceName = PulseCadence.RHYTHMIC.name,
                    melodyName = com.example.model.AlarmMelody.ODE_TO_JOY.name,
                    tuningModeName = com.example.model.MelodyTuningMode.MUSICAL_CENTERED.name,
                    highPowerBoost = true,
                    isActive = false,
                    isDeafOptimized = false
                )
            )
            profileDao.upsert(
                HearingProfileEntity(
                    name = "Graves Resonantes",
                    frequencyHz = 320,
                    secondaryFrequencyHz = 560,
                    waveformName = WaveformType.HARMONIC_PULSE.name,
                    cadenceName = PulseCadence.RHYTHMIC.name,
                    melodyName = com.example.model.AlarmMelody.CLASSIC_PULSE.name,
                    tuningModeName = com.example.model.MelodyTuningMode.MUSICAL_CENTERED.name,
                    highPowerBoost = false,
                    isActive = false,
                    isDeafOptimized = false
                )
            )
            profileDao.upsert(
                HearingProfileEntity(
                    name = "Modo Sordo (Táctil + Luz)",
                    frequencyHz = 220,
                    secondaryFrequencyHz = 440,
                    waveformName = WaveformType.HARMONIC_PULSE.name,
                    cadenceName = PulseCadence.URGENT.name,
                    melodyName = com.example.model.AlarmMelody.CLASSIC_PULSE.name,
                    tuningModeName = com.example.model.MelodyTuningMode.MUSICAL_CENTERED.name,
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

    suspend fun deleteProfile(profileId: Long) {
        if (profileDao.count() <= 1) return
        val active = profileDao.getActive()
        profileDao.deleteById(profileId)
        if (active?.id == profileId) {
            // Activate another remaining profile if available
        }
    }

    suspend fun saveCalibrationResults(
        points: List<CalibrationPointEntity>,
        recommendedProfile: HearingProfileEntity
    ): Long {
        calibrationDao.clearAll()
        calibrationDao.upsertAll(points)
        val id = profileDao.upsert(recommendedProfile.copy(isActive = true))
        profileDao.setActiveProfile(id)
        return id
    }

    suspend fun updateDefaults(holdSeconds: Int, snoozeMinutes: Int) {
        preferences.updateDefaults(holdSeconds, snoozeMinutes)
    }
}
