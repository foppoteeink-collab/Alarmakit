package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.data.AlarmEntity
import com.example.ui.screens.AlarmEditorScreen
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.CalibrationScreen
import com.example.ui.screens.SoundLabScreen
import com.example.ui.theme.AlarmakitTheme
import com.example.viewmodel.AlarmListViewModel
import com.example.viewmodel.CalibrationViewModel
import com.example.viewmodel.SoundLabViewModel

const val ROUTE_ALARMS = "alarms"
const val ROUTE_CALIBRATION = "calibration"
const val ROUTE_SOUND_LAB = "sound_lab"
const val ROUTE_EDITOR_BASE = "editor"
const val ROUTE_EDITOR_PATTERN = "editor/{alarmId}"

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelTabs = listOf(
    TopLevelTab(
        route = ROUTE_ALARMS,
        labelRes = R.string.nav_alarms,
        selectedIcon = Icons.Rounded.Alarm,
        unselectedIcon = Icons.Outlined.Alarm,
        testTag = "nav_tab_alarms"
    ),
    TopLevelTab(
        route = ROUTE_CALIBRATION,
        labelRes = R.string.nav_calibration,
        selectedIcon = Icons.Rounded.Hearing,
        unselectedIcon = Icons.Outlined.Hearing,
        testTag = "nav_tab_calibration"
    ),
    TopLevelTab(
        route = ROUTE_SOUND_LAB,
        labelRes = R.string.nav_sound_lab,
        selectedIcon = Icons.Rounded.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq,
        testTag = "nav_tab_sound_lab"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val container = (application as AlarmakitApp).container

        setContent {
            AlarmakitTheme {
                AlarmakitMainShell(container = container)
            }
        }
    }
}

@Composable
private fun AlarmakitMainShell(container: AppContainer) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val alarmViewModel: AlarmListViewModel = viewModel(
        factory = AlarmListViewModel.Factory(container.repository, container.scheduler)
    )
    val calibrationViewModel: CalibrationViewModel = viewModel(
        factory = CalibrationViewModel.Factory(
            container.repository,
            container.calibrationSynthesizer,
            container.previewHaptics,
            container.audiometryPhotoAnalyzer
        )
    )
    val soundLabViewModel: SoundLabViewModel = viewModel(
        factory = SoundLabViewModel.Factory(
            container.repository,
            container.soundLabSynthesizer,
            container.previewHaptics
        )
    )

    val alarmState by alarmViewModel.uiState.collectAsStateWithLifecycle()
    val calibrationState by calibrationViewModel.uiState.collectAsStateWithLifecycle()
    val soundLabState by soundLabViewModel.uiState.collectAsStateWithLifecycle()

    var canScheduleExact by remember { mutableStateOf(container.scheduler.canScheduleExactAlarms()) }
    val hasFlashHardware = remember { container.torchController.hasFlashHardware() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canScheduleExact = container.scheduler.canScheduleExactAlarms()
    }

    // Unified snackbar feedback from any screen
    LaunchedEffect(alarmState.message) {
        alarmState.message?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            alarmViewModel.clearMessage()
        }
    }
    LaunchedEffect(calibrationState.savedMessage) {
        calibrationState.savedMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            calibrationViewModel.clearSavedMessage()
        }
    }
    LaunchedEffect(soundLabState.feedbackMessage) {
        soundLabState.feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            soundLabViewModel.clearFeedback()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_ALARMS
    val showTopLevelNav = currentRoute in topLevelTabs.map { it.route }

    val navigateToTab: (String) -> Unit = { route ->
        calibrationViewModel.stopTone()
        soundLabViewModel.stopAllPreviews()
        navController.navigate(route) {
            popUpTo(ROUTE_ALARMS) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_ALARMS,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_ALARMS) {
                            AlarmsScreen(
                                uiState = alarmState,
                                canScheduleExactAlarms = canScheduleExact,
                                onCreateAlarm = {
                                    navController.navigate("$ROUTE_EDITOR_BASE/-1")
                                },
                                onEditAlarm = { alarmId ->
                                    navController.navigate("$ROUTE_EDITOR_BASE/$alarmId")
                                },
                                onToggleAlarm = alarmViewModel::toggleAlarm,
                                onDeleteAlarm = alarmViewModel::deleteAlarm,
                                onTestAlarm = { alarm ->
                                    alarmViewModel.simulateAlarm(context, alarm)
                                },
                                onQuickDemoAlarm = {
                                    alarmViewModel.simulateQuickDemo(context)
                                },
                                onOpenCalibration = { navigateToTab(ROUTE_CALIBRATION) },
                                onOpenSoundLab = { navigateToTab(ROUTE_SOUND_LAB) }
                            )
                        }

                        composable(ROUTE_CALIBRATION) {
                            CalibrationScreen(
                                uiState = calibrationState,
                                onTestModeChange = calibrationViewModel::setTestMode,
                                onTestVolumeChange = calibrationViewModel::setTestVolume,
                                onStartTest = calibrationViewModel::startTest,
                                onOpenClinicalAudiometry = calibrationViewModel::openClinicalAudiometry,
                                onAnalyzeClinicalPhotos = { uris ->
                                    calibrationViewModel.analyzeClinicalPhotos(context, uris)
                                },
                                onUpdateClinicalEarDb = calibrationViewModel::updateClinicalEarDb,
                                onClinicalBoneChange = calibrationViewModel::setClinicalBoneConductionStrong,
                                onClinicalProfileNameChange = calibrationViewModel::updateClinicalProfileName,
                                onPreviewClinicalRecommended = calibrationViewModel::previewClinicalRecommended,
                                onSaveClinicalProfile = {
                                    calibrationViewModel.saveClinicalProfile()
                                },
                                onReturnToIntro = calibrationViewModel::returnToIntro,
                                onToggleTone = calibrationViewModel::toggleCurrentTone,
                                onStopTone = calibrationViewModel::stopTone,
                                onRecordRating = calibrationViewModel::recordRating,
                                onStepBack = calibrationViewModel::stepBack,
                                onProfileNameChange = calibrationViewModel::updateProfileName,
                                onPreviewRecommended = calibrationViewModel::previewRecommendedTone,
                                onSaveProfile = {
                                    calibrationViewModel.saveCalibratedProfile()
                                }
                            )
                        }

                        composable(ROUTE_SOUND_LAB) {
                            SoundLabScreen(
                                uiState = soundLabState,
                                hasFlashHardware = hasFlashHardware,
                                onFrequencyChange = soundLabViewModel::setFrequencyHz,
                                onAdjustFrequency = soundLabViewModel::adjustFrequencyBy,
                                onSecondaryFrequencyChange = soundLabViewModel::setSecondaryFrequencyHz,
                                onWaveformChange = soundLabViewModel::setWaveform,
                                onCadenceChange = soundLabViewModel::setCadence,
                                onMelodyChange = soundLabViewModel::setMelody,
                                onTuningModeChange = soundLabViewModel::setTuningMode,
                                onHighPowerBoostChange = soundLabViewModel::setHighPowerBoost,
                                onGradualRampChange = soundLabViewModel::setGradualRamp,
                                onUseAlarmStreamChange = soundLabViewModel::setUseAlarmStream,
                                onToggleSound = soundLabViewModel::toggleSoundPreview,
                                onVibrationPatternChange = soundLabViewModel::setVibrationPattern,
                                onVibrationIntervalChange = soundLabViewModel::setVibrationInterval,
                                onToggleVibration = soundLabViewModel::toggleVibrationPreview,
                                onScreenFlashChange = soundLabViewModel::setScreenFlashInSim,
                                onCameraTorchChange = soundLabViewModel::setCameraTorchInSim,
                                onEscalateAfter30sChange = soundLabViewModel::setEscalateAfter30sInSim,
                                onLoadProfile = soundLabViewModel::loadProfileIntoLab,
                                onCustomProfileNameChange = soundLabViewModel::setCustomProfileName,
                                onSaveCustomProfile = soundLabViewModel::saveCurrentAsProfile,
                                onSimulateFullAlarm = {
                                    soundLabViewModel.launchFullSimulation(context)
                                },
                                onStopAll = soundLabViewModel::stopAllPreviews
                            )
                        }

                        composable(
                            route = ROUTE_EDITOR_PATTERN,
                            arguments = listOf(
                                navArgument("alarmId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                }
                            )
                        ) { backStackEntry ->
                            val alarmId = backStackEntry.arguments?.getLong("alarmId") ?: -1L
                            var loadedAlarm by remember(alarmId) { mutableStateOf<AlarmEntity?>(null) }
                            var isLoaded by remember(alarmId) { mutableStateOf(alarmId <= 0L) }

                            LaunchedEffect(alarmId) {
                                if (alarmId > 0L) {
                                    loadedAlarm = alarmViewModel.loadAlarm(alarmId)
                                    isLoaded = true
                                }
                            }

                            if (isLoaded) {
                                AlarmEditorScreen(
                                    existingAlarm = loadedAlarm,
                                    profiles = alarmState.profiles,
                                    activeProfile = alarmState.activeProfile,
                                    defaults = alarmState.defaults,
                                    hasFlashHardware = hasFlashHardware,
                                    onSave = { entity ->
                                        alarmViewModel.saveAlarm(entity) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
