package com.example

import android.app.Application
import com.example.ai.AudiometryPhotoAnalyzer
import com.example.alarm.AlarmForegroundService
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmPreferences
import com.example.data.AlarmakitDatabase
import com.example.data.AlarmakitRepository
import com.example.engine.HapticEngine
import com.example.engine.ToneSynthesizer
import com.example.engine.TorchController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: AlarmakitDatabase = AlarmakitDatabase.getInstance(application)
    val preferences: AlarmPreferences = AlarmPreferences(application)
    val scheduler: AlarmScheduler = AlarmScheduler(application)
    val repository: AlarmakitRepository = AlarmakitRepository(
        alarmDao = database.alarmDao(),
        profileDao = database.hearingProfileDao(),
        calibrationDao = database.calibrationDao(),
        audiometryHistoryDao = database.audiometryHistoryDao(),
        preferences = preferences,
        scheduler = scheduler
    )
    val calibrationSynthesizer: ToneSynthesizer = ToneSynthesizer()
    val soundLabSynthesizer: ToneSynthesizer = ToneSynthesizer()
    val previewHaptics: HapticEngine = HapticEngine(application)
    val torchController: TorchController = TorchController(application)
    val audiometryPhotoAnalyzer: AudiometryPhotoAnalyzer = AudiometryPhotoAnalyzer()
}

class AlarmakitApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AlarmForegroundService.ensureNotificationChannel(this)
        appScope.launch {
            container.repository.ensureAcousticPresets()
        }
    }
}
