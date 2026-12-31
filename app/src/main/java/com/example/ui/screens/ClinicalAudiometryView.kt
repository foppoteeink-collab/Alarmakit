package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CLINICAL_FREQUENCIES_HZ
import com.example.ui.components.ClinicalAudiogramChart
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.CalibrationUiState

@Composable
fun ClinicalAudiometryView(
    uiState: CalibrationUiState,
    onAnalyzePhotos: (List<Uri>) -> Unit,
    onUpdateEarDb: (isRightEar: Boolean, frequencyHz: Int, db: Int) -> Unit,
    onBoneConductionChange: (Boolean) -> Unit,
    onProfileNameChange: (String) -> Unit,
    onPreviewRecommended: () -> Unit,
    onPreviewStandardCompare: () -> Unit,
    onSaveProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAnalyzePhotos(uris)
        }
    }

    var selectedEarEditor by remember { mutableIntStateOf(0) } // 0 = OD, 1 = OI
    val rec = uiState.clinicalRecommendation
    val audiogram = uiState.clinicalAudiogram

    Column(modifier = modifier.fillMaxSize()) {
        // Scrollable clinical content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // AI Photo Upload Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Lectura automática con foto (IA)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text(
                        text = "Sube 1 a 3 fotos de tu audiometría clínica (OD, OI y resumen) para llenar los decibelios automáticamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !uiState.isAnalyzingPhoto,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("clinical_upload_photos_button")
                    ) {
                        if (uiState.isAnalyzingPhoto) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analizando audiometría...")
                        } else {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Subir foto de audiometría")
                        }
                    }

                    uiState.analysisStatusMessage?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    uiState.analysisError?.let { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Plain-Language Explanation Card ("En palabras simples")
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "En palabras simples",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = uiState.clinicalPlainLanguageSummary.ifBlank { rec.explanationEs },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClinicalMetricBadge(
                            label = "Oído Der (OD)",
                            value = "${rec.rightPtaDb} dB",
                            accentColor = Color(0xFFEF5350),
                            modifier = Modifier.weight(1f)
                        )
                        ClinicalMetricBadge(
                            label = "Oído Izq (OI)",
                            value = "${rec.leftPtaDb} dB",
                            accentColor = Color(0xFF42A5F5),
                            modifier = Modifier.weight(1f)
                        )
                        ClinicalMetricBadge(
                            label = "Mejor Hz",
                            value = "${rec.primaryHz} Hz",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Clinical Audiogram Chart (Red O / Blue X)
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Curva clínica (O Rojo = OD · X Azul = OI)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ClinicalAudiogramChart(
                        audiogram = audiogram,
                        highlightHz = rec.primaryHz,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Compact OD / OI Manual Adjuster (Segmented so it never floods mobile screen!)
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
                        text = "Ajuste manual por oído (dB HL)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedEarEditor == 0,
                            onClick = { selectedEarEditor = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) {
                            Text("Oído Derecho (OD)")
                        }
                        SegmentedButton(
                            selected = selectedEarEditor == 1,
                            onClick = { selectedEarEditor = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) {
                            Text("Oído Izquierdo (OI)")
                        }
                    }

                    val isRight = selectedEarEditor == 0
                    val earMap = if (isRight) audiogram.rightEarDb else audiogram.leftEarDb

                    CLINICAL_FREQUENCIES_HZ.forEach { hz ->
                        val db = earMap[hz] ?: 70
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$hz Hz",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(80.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { onUpdateEarDb(isRight, hz, db - 5) },
                                    modifier = Modifier.testTag("clinical_minus_${if (isRight) "od" else "oi"}_$hz")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Bajar 5 dB")
                                }
                                Text(
                                    text = "$db dB",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (isRight) Color(0xFFEF5350) else Color(0xFF42A5F5),
                                    modifier = Modifier.width(56.dp)
                                )
                                IconButton(
                                    onClick = { onUpdateEarDb(isRight, hz, db + 5) },
                                    modifier = Modifier.testTag("clinical_plus_${if (isRight) "od" else "oi"}_$hz")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Subir 5 dB")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Buena conducción ósea en graves",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Refuerza vibración táctil en cama o almohada",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = (audiogram.rightBoneLowDb ?: 100) <= 45,
                            onCheckedChange = onBoneConductionChange
                        )
                    }

                    OutlinedTextField(
                        value = uiState.clinicalProfileName,
                        onValueChange = onProfileNameChange,
                        label = { Text("Nombre del perfil a guardar") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clinical_profile_name_input")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }

        // ALWAYS-VISIBLE DOCKED CLINICAL ACTION BAR (A/B Compare + Preview + Save)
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPreviewStandardCompare,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("clinical_compare_ab_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isPlayingTone && uiState.isPlayingStandardCompare) {
                            Icons.Rounded.Stop
                        } else {
                            Icons.Rounded.CompareArrows
                        },
                        contentDescription = "Comparar normal",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("A/B", maxLines = 1)
                }

                FilledTonalButton(
                    onClick = onPreviewRecommended,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("clinical_preview_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isPlayingTone && !uiState.isPlayingStandardCompare) {
                            Icons.Rounded.Stop
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (uiState.isPlayingTone && !uiState.isPlayingStandardCompare) "Parar" else "${rec.primaryHz} Hz",
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onSaveProfile,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("clinical_save_profile_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ClinicalMetricBadge(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}
