package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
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
    onSaveClinicalProfile: () -> Unit,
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

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = uiState.phase,
            label = "calibration_phase_transition",
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) { phase ->
            when (phase) {
                CalibrationPhase.INTRO -> CalibrationIntroView(
                    uiState = uiState,
                    onTestModeChange = onTestModeChange,
                    onTestVolumeChange = onTestVolumeChange,
                    onStartTest = onStartTest,
                    onOpenClinicalAudiometry = onOpenClinicalAudiometry,
                    onAnalyzeClinicalPhotos = onAnalyzeClinicalPhotos
                )
                CalibrationPhase.TESTING -> CalibrationTestingView(
                    uiState = uiState,
                    onTestVolumeChange = onTestVolumeChange,
                    onToggleTone = onToggleTone,
                    onRecordRating = onRecordRating,
                    onStepBack = onStepBack
                )
                CalibrationPhase.RESULTS -> CalibrationResultsView(
                    uiState = uiState,
                    onProfileNameChange = onProfileNameChange,
                    onPreviewRecommended = onPreviewRecommended,
                    onSaveProfile = onSaveProfile,
                    onRestart = onStartTest
                )
                CalibrationPhase.CLINICAL_INPUT -> ClinicalAudiometryView(
                    uiState = uiState,
                    onAnalyzePhotos = onAnalyzeClinicalPhotos,
                    onUpdateEarDb = onUpdateClinicalEarDb,
                    onBoneConductionChange = onClinicalBoneChange,
                    onProfileNameChange = onClinicalProfileNameChange,
                    onPreviewRecommended = onPreviewClinicalRecommended,
                    onSaveProfile = onSaveClinicalProfile,
                    onBack = onReturnToIntro
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalibrationIntroView(
    uiState: CalibrationUiState,
    onTestModeChange: (InAppTestMode) -> Unit,
    onTestVolumeChange: (TestVolumeLevel) -> Unit,
    onStartTest: () -> Unit,
    onOpenClinicalAudiometry: () -> Unit,
    onAnalyzeClinicalPhotos: (List<Uri>) -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_acoustic_hero_1798586882292)
    } else {
        null
    }

    val quickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAnalyzeClinicalPhotos(uris)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.calibration_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Sube tu audiometría clínica o haz la prueba auditiva guiada",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Option 1: Upload Clinical Audiometry (AI Photo or Manual OD/OI)
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "¿Tienes una audiometría clínica?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    text = "Sube fotos de tu examen (oído derecho e izquierdo) o ingresa tus dB para equilibrar automáticamente la frecuencia y potencia de tus alarmas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f)
                )

                Button(
                    onClick = {
                        quickPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("intro_upload_audiometry_button")
                ) {
                    Icon(imageVector = Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Subir fotos de audiometría (IA)",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                OutlinedButton(
                    onClick = onOpenClinicalAudiometry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("intro_manual_audiometry_button")
                ) {
                    Icon(imageVector = Icons.Rounded.EditNote, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Ingresar mis dB manualmente (OD / OI)")
                }
            }
        }

        // Option 2: Guided In-App Audiometry Test (Speaker or Headphones L/R)
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 8f)
                ) {
                    AsyncImage(
                        model = R.drawable.img_acoustic_hero_1798586882292,
                        contentDescription = "Ondas de calibración auditiva",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = if (uiState.testMode == InAppTestMode.HEADPHONES_BINAURAL) {
                                "14 pasos · OI y OD por separado"
                            } else {
                                "10 bandas · 125 Hz a 6 000 Hz"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.calibration_intro_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.calibration_intro_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Modo de prueba",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InAppTestMode.entries.forEach { mode ->
                            FilterChip(
                                selected = uiState.testMode == mode,
                                onClick = { onTestModeChange(mode) },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("test_mode_${mode.name}")
                            )
                        }
                    }

                    Text(
                        text = "Intensidad de tonos de prueba",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TestVolumeLevel.entries.forEach { level ->
                            FilterChip(
                                selected = uiState.testVolume == level,
                                onClick = { onTestVolumeChange(level) },
                                label = { Text(level.label) },
                                modifier = Modifier.testTag("test_vol_${level.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onStartTest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_calibration_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Hearing, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.savedPoints.isEmpty()) {
                                stringResource(R.string.btn_start_calibration)
                            } else {
                                stringResource(R.string.btn_restart_calibration)
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        // Display saved audiogram if user has completed a test before
        if (uiState.savedPoints.isNotEmpty()) {
            val savedMap = uiState.savedPoints.associate {
                it.frequencyHz to HearingRating.fromScore(it.ratingScore)
            }
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Tu último mapa auditivo guardado",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AudiogramChart(ratings = savedMap, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(12.dp))
                    AudiogramLegend()
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalibrationTestingView(
    uiState: CalibrationUiState,
    onTestVolumeChange: (TestVolumeLevel) -> Unit,
    onToggleTone: () -> Unit,
    onRecordRating: (HearingRating) -> Unit,
    onStepBack: () -> Unit
) {
    val stepNum = uiState.currentStepIndex + 1
    val progress = stepNum.toFloat() / uiState.totalSteps.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onStepBack,
                modifier = Modifier.testTag("calibration_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Paso anterior"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Paso $stepNum de ${uiState.totalSteps} · ${uiState.currentEarChannel.displayName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        if (uiState.currentEarChannel != AudioEarChannel.BOTH) {
            val earColor = if (uiState.currentEarChannel == AudioEarChannel.RIGHT) {
                Color(0xFFE53935)
            } else {
                Color(0xFF1E88E5)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = earColor.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = earColor
                    )
                    Text(
                        text = "Probando solo ${uiState.currentEarChannel.displayName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = earColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Oscilloscope & Hz Readout Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = describeFrequencyBand(uiState.currentFrequencyHz),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${uiState.currentFrequencyHz} Hz",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(12.dp))

                LiveOscilloscopeCanvas(
                    frequencyHz = uiState.currentFrequencyHz,
                    waveform = WaveformType.PURE_SINE,
                    isActive = uiState.isPlayingTone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TestVolumeLevel.entries.forEach { level ->
                        FilterChip(
                            selected = uiState.testVolume == level,
                            onClick = { onTestVolumeChange(level) },
                            label = { Text("Vol. ${level.label}") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                FilledTonalButton(
                    onClick = onToggleTone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("calibration_toggle_tone_button"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (uiState.isPlayingTone) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (uiState.isPlayingTone) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                ) {
                    Icon(
                        imageVector = if (uiState.isPlayingTone) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isPlayingTone) {
                            stringResource(R.string.btn_stop_tone)
                        } else {
                            stringResource(R.string.btn_play_tone)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        Text(
            text = "¿Cómo percibes este tono?",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { onRecordRating(HearingRating.CLEAR) },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ),
            contentPadding = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rating_clear_button")
        ) {
            Icon(imageVector = Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.rating_clear),
                style = MaterialTheme.typography.titleMedium
            )
        }

        Button(
            onClick = { onRecordRating(HearingRating.FAINT) },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rating_faint_button")
        ) {
            Icon(imageVector = Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.rating_faint),
                style = MaterialTheme.typography.titleMedium
            )
        }

        OutlinedButton(
            onClick = { onRecordRating(HearingRating.NOT_HEARD) },
            contentPadding = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rating_not_heard_button")
        ) {
            Icon(imageVector = Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.rating_not_heard),
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun CalibrationResultsView(
    uiState: CalibrationUiState,
    onProfileNameChange: (String) -> Unit,
    onPreviewRecommended: () -> Unit,
    onSaveProfile: () -> Unit,
    onRestart: () -> Unit
) {
    val rec = uiState.recommendation ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.calibration_result_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                AudiogramChart(ratings = uiState.ratings, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                AudiogramLegend()
            }
        }

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.calibration_recommended_hz),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (rec.highPowerBoost) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Potencia Alta",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${rec.primaryHz} Hz",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = rec.melody.shortName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = rec.summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(14.dp))
                FilledTonalButton(
                    onClick = onPreviewRecommended,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_recommended_tone_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isPlayingTone) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (uiState.isPlayingTone) "Detener prueba" else "Escuchar tono recomendado")
                }
            }
        }

        OutlinedTextField(
            value = uiState.profileName,
            onValueChange = onProfileNameChange,
            label = { Text("Nombre de tu perfil auditivo") },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("calibrated_profile_name_input")
        )

        Button(
            onClick = onSaveProfile,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("save_calibrated_profile_button")
        ) {
            Text(
                text = stringResource(R.string.btn_save_profile),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = onRestart,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("restart_calibration_button")
        ) {
            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.btn_restart_calibration))
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun AudiogramLegend() {
    val isDark = isSystemInDarkTheme()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        LegendDot(color = if (isDark) RatingClearDark else RatingClearLight, label = "Claro")
        LegendDot(color = if (isDark) RatingFaintDark else RatingFaintLight, label = "Poco")
        LegendDot(color = if (isDark) RatingNoneDark else RatingNoneLight, label = "No oído")
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun describeFrequencyBand(hz: Int): String = when {
    hz <= 250 -> "Graves profundos · Resonancia táctil"
    hz <= 750 -> "Graves y medios-bajos cálidos"
    hz <= 2000 -> "Frecuencias medias de voz"
    hz <= 4000 -> "Medios-agudos de presencia"
    else -> "Agudos brillantes"
}
