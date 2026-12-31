package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudiometryRecordEntity
import com.example.model.AudioEarChannel
import com.example.model.HearingRating
import com.example.model.WaveformType
import com.example.ui.components.AudiogramChart
import com.example.ui.components.LiveOscilloscopeCanvas
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RatingClearDark
import com.example.ui.theme.RatingClearLight
import com.example.ui.theme.RatingFaintDark
import com.example.ui.theme.RatingFaintLight
import com.example.ui.theme.RatingNoneDark
import com.example.ui.theme.RatingNoneLight
import com.example.viewmodel.CalibrationPhase
import com.example.viewmodel.CalibrationUiState
import com.example.viewmodel.InAppTestMode
import com.example.viewmodel.TestVolumeLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CalibrationScreen(
    uiState: CalibrationUiState,
    onTestModeChange: (InAppTestMode) -> Unit,
    onTestVolumeChange: (TestVolumeLevel) -> Unit,
    onStartTest: () -> Unit,
    onOpenClinicalAudiometry: () -> Unit,
    onAnalyzeClinicalPhotos: (List<Uri>) -> Unit,
    onUpdateClinicalEarDb: (Boolean, Int, Int) -> Unit,
    onClinicalBoneChange: (Boolean) -> Unit,
    onClinicalProfileNameChange: (String) -> Unit,
    onPreviewClinicalRecommended: () -> Unit,
    onPreviewStandardCompare: () -> Unit,
    onSaveClinicalProfile: () -> Unit,
    onApplyHistoryRecord: (AudiometryRecordEntity) -> Unit,
    onDeleteHistoryRecord: (AudiometryRecordEntity) -> Unit,
    onReturnToIntro: () -> Unit,
    onToggleTone: () -> Unit,
    onStopTone: () -> Unit,
    onRecordRating: (HearingRating) -> Unit,
    onStepBack: () -> Unit,
    onProfileNameChange: (String) -> Unit,
    onPreviewRecommended: () -> Unit,
    onSaveProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        onDispose { onStopTone() }
    }

    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Prueba, 1 = Audiometría IA, 2 = Historial

    LaunchedEffect(uiState.phase) {
        if (uiState.phase == CalibrationPhase.CLINICAL_INPUT) {
            selectedSubTab = 1
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // During active step-by-step testing or results, show focused full-height view
            if (uiState.phase == CalibrationPhase.TESTING) {
                CalibrationTestingView(
                    uiState = uiState,
                    onTestVolumeChange = onTestVolumeChange,
                    onToggleTone = onToggleTone,
                    onRecordRating = onRecordRating,
                    onStepBack = onStepBack
                )
            } else if (uiState.phase == CalibrationPhase.RESULTS) {
                CalibrationResultsView(
                    uiState = uiState,
                    onProfileNameChange = onProfileNameChange,
                    onPreviewRecommended = onPreviewRecommended,
                    onPreviewStandardCompare = onPreviewStandardCompare,
                    onSaveProfile = onSaveProfile,
                    onRestart = onStartTest
                )
            } else {
                // Clean Header + 3-Segment Navigation (Prueba | Audiometría IA | Historial)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text(
                            text = "Tu Audición",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Prueba guiada, audiometría clínica e historial",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val subTabs = listOf("Prueba", "Audiometría IA", "Historial")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        subTabs.forEachIndexed { index, title ->
                            SegmentedButton(
                                selected = selectedSubTab == index,
                                onClick = {
                                    onStopTone()
                                    selectedSubTab = index
                                    if (index == 1) onOpenClinicalAudiometry() else onReturnToIntro()
                                },
                                shape = SegmentedButtonDefaults.itemShape(index, subTabs.size),
                                modifier = Modifier.testTag("calibration_subtab_$index")
                            ) {
                                Text(title, maxLines = 1)
                            }
                        }
                    }
                }

                when (selectedSubTab) {
                    0 -> CalibrationGuidedSetupView(
                        uiState = uiState,
                        onTestModeChange = onTestModeChange,
                        onTestVolumeChange = onTestVolumeChange,
                        onStartTest = onStartTest,
                        modifier = Modifier.weight(1f)
                    )

                    1 -> ClinicalAudiometryView(
                        uiState = uiState,
                        onAnalyzePhotos = onAnalyzeClinicalPhotos,
                        onUpdateEarDb = onUpdateClinicalEarDb,
                        onBoneConductionChange = onClinicalBoneChange,
                        onProfileNameChange = onClinicalProfileNameChange,
                        onPreviewRecommended = onPreviewClinicalRecommended,
                        onPreviewStandardCompare = onPreviewStandardCompare,
                        onSaveProfile = onSaveClinicalProfile,
                        modifier = Modifier.weight(1f)
                    )

                    2 -> AudiometryHistoryView(
                        history = uiState.audiometryHistory,
                        onApplyRecord = onApplyHistoryRecord,
                        onDeleteRecord = onDeleteHistoryRecord,
                        onGoToClinical = {
                            selectedSubTab = 1
                            onOpenClinicalAudiometry()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalibrationGuidedSetupView(
    uiState: CalibrationUiState,
    onTestModeChange: (InAppTestMode) -> Unit,
    onTestVolumeChange: (TestVolumeLevel) -> Unit,
    onStartTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode selector
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "1. ¿Cómo harás la prueba?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    InAppTestMode.entries.forEach { mode ->
                        val selected = uiState.testMode == mode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            onClick = { onTestModeChange(mode) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calibration_mode_${mode.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (mode == InAppTestMode.HEADPHONES_BINAURAL) {
                                        Icons.Rounded.Headphones
                                    } else {
                                        Icons.Rounded.Hearing
                                    },
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Volume selector
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "2. Intensidad inicial del tono",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TestVolumeLevel.entries.forEach { level ->
                            FilterChip(
                                selected = uiState.testVolume == level,
                                onClick = { onTestVolumeChange(level) },
                                label = { Text(level.label) },
                                modifier = Modifier.testTag("calibration_vol_${level.name}")
                            )
                        }
                    }
                    Text(
                        text = "Si tienes pérdida severa o no escuchas ningún tono, la app activará automáticamente el Modo Sordo (vibración + luz).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Last saved audiogram snapshot if exists
            if (uiState.savedPoints.isNotEmpty()) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Último mapa auditivo guardado",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        AudiogramChart(
                            ratings = uiState.savedPoints.associate {
                                it.frequencyHz to HearingRating.fromScore(it.ratingScore)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                        )
                    }
                }
            }
        }

        // Always-Visible Docked Start Button
        Surface(
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = onStartTest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_calibration_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_start_calibration),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibrationTestingView(
    uiState: CalibrationUiState,
    onTestVolumeChange: (TestVolumeLevel) -> Unit,
    onToggleTone: () -> Unit,
    onRecordRating: (HearingRating) -> Unit,
    onStepBack: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val progress = (uiState.currentStepIndex + 1).toFloat() / uiState.totalSteps.coerceAtLeast(1).toFloat()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top progress + live visual frequency readout
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onStepBack,
                    modifier = Modifier.testTag("calibration_step_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Paso anterior")
                }
                Text(
                    text = "Paso ${uiState.currentStepIndex + 1} de ${uiState.totalSteps}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = uiState.currentEarChannel.shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = uiState.currentEarChannel.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )

            Text(
                text = "${uiState.currentFrequencyHz} Hz",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )

            LiveOscilloscopeCanvas(
                frequencyHz = uiState.currentFrequencyHz,
                waveform = WaveformType.PURE_SINE,
                isActive = uiState.isPlayingTone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
            )

            // Quick volume selector right in test
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TestVolumeLevel.entries.forEach { level ->
                    FilterChip(
                        selected = uiState.testVolume == level,
                        onClick = { onTestVolumeChange(level) },
                        label = { Text(level.label) }
                    )
                }
            }
        }

        // ALWAYS-VISIBLE DOCKED TEST CONTROLS (Play/Stop + 3 Huge Response Buttons)
        Surface(
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onToggleTone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("calibration_toggle_tone_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isPlayingTone) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isPlayingTone) stringResource(R.string.btn_stop_tone) else stringResource(R.string.btn_play_tone),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Text(
                    text = "¿Cómo percibes este tono ahora?",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val noneColor = if (isDark) RatingNoneDark else RatingNoneLight
                    val faintColor = if (isDark) RatingFaintDark else RatingFaintLight
                    val clearColor = if (isDark) RatingClearDark else RatingClearLight

                    Button(
                        onClick = { onRecordRating(HearingRating.NOT_HEARD) },
                        colors = ButtonDefaults.buttonColors(containerColor = noneColor),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .testTag("rating_not_heard_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("No oigo", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }

                    Button(
                        onClick = { onRecordRating(HearingRating.FAINT) },
                        colors = ButtonDefaults.buttonColors(containerColor = faintColor),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .testTag("rating_faint_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Poco", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }

                    Button(
                        onClick = { onRecordRating(HearingRating.CLEAR) },
                        colors = ButtonDefaults.buttonColors(containerColor = clearColor),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .testTag("rating_clear_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Claro", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationResultsView(
    uiState: CalibrationUiState,
    onProfileNameChange: (String) -> Unit,
    onPreviewRecommended: () -> Unit,
    onPreviewStandardCompare: () -> Unit,
    onSaveProfile: () -> Unit,
    onRestart: () -> Unit
) {
    val rec = uiState.recommendation ?: return

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.calibration_result_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (rec.isDeafOptimized) "Perfil Táctil + Luz" else "Tu mejor frecuencia: ${rec.primaryHz} Hz",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = rec.summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudiogramChart(
                        ratings = uiState.ratings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    )
                }
            }

            OutlinedTextField(
                value = uiState.profileName,
                onValueChange = onProfileNameChange,
                label = { Text("Nombre del perfil") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calibration_profile_name_input")
            )

            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.btn_restart_calibration))
            }
        }

        // Docked A/B + Preview + Save bar
        Surface(
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPreviewStandardCompare,
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(Icons.Rounded.CompareArrows, contentDescription = "Comparar A/B", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("A/B")
                }
                FilledTonalButton(
                    onClick = onPreviewRecommended,
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isPlayingTone && !uiState.isPlayingStandardCompare) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Oír")
                }
                Button(
                    onClick = onSaveProfile,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_calibrated_profile_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar")
                }
            }
        }
    }
}

@Composable
private fun AudiometryHistoryView(
    history: List<AudiometryRecordEntity>,
    onApplyRecord: (AudiometryRecordEntity) -> Unit,
    onDeleteRecord: (AudiometryRecordEntity) -> Unit,
    onGoToClinical: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (history.isEmpty()) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Tu historial está vacío",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Cada vez que guardes una audiometría clínica o una prueba guiada, aparecerá aquí para comparar cambios con el tiempo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onGoToClinical,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Subir mi audiometría ahora")
                    }
                }
            }
        } else {
            // Comparison banner between latest 2 entries if available
            if (history.size >= 2) {
                val latest = history[0]
                val previous = history[1]
                val latestPta = latest.bestPtaDb()
                val prevPta = previous.bestPtaDb()
                val comparisonText = if (latestPta != null && prevPta != null) {
                    val diff = latestPta - prevPta
                    when {
                        diff == 0 -> "Tu promedio auditivo se mantiene estable (${latestPta} dB) respecto al registro anterior."
                        diff < 0 -> "Se observa una mejora de ${-diff} dB en tu mejor oído (${prevPta} → ${latestPta} dB)."
                        else -> "Se detecta un cambio de +$diff dB (${prevPta} → ${latestPta} dB). Conviene consultarlo con tu audiólogo."
                    }
                } else {
                    "Última frecuencia óptima: ${latest.recommendedHz} Hz (anterior: ${previous.recommendedHz} Hz)."
                }

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Comparación con tu prueba anterior",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = comparisonText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            history.forEach { record ->
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_record_${record.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = record.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${formatHistoryDate(record.recordedAt)} · ${sourceLabel(record.sourceType)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (record.isDeafOptimized) "Táctil+Luz" else "${record.recommendedHz} Hz",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (record.rightPtaDb >= 0 || record.leftPtaDb >= 0) {
                            Text(
                                text = "OD: ${record.rightPtaDb} dB · OI: ${record.leftPtaDb} dB",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        if (record.plainSummary.isNotBlank()) {
                            Text(
                                text = record.plainSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { onApplyRecord(record) },
                                modifier = Modifier.testTag("history_apply_${record.id}")
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Activar")
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { onDeleteRecord(record) },
                                modifier = Modifier.testTag("history_delete_${record.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar registro",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatHistoryDate(timestampMs: Long): String =
    SimpleDateFormat("d MMM yyyy · HH:mm", Locale("es", "ES")).format(Date(timestampMs))

private fun sourceLabel(sourceType: String): String = when (sourceType) {
    "CLINICAL_AI" -> "Audiometría IA"
    "CLINICAL_MANUAL" -> "Audiometría manual"
    "IN_APP_HEADPHONES" -> "Prueba audífonos"
    else -> "Prueba altavoz"
}
