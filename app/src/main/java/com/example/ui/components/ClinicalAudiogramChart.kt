package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ClinicalAudiogram
import com.example.model.CLINICAL_FREQUENCIES_HZ

/**
 * Standard clinical audiogram Canvas rendering Right Ear (OD = Red O) and Left Ear (OI = Blue X)
 * air-conduction curves from 0 dB HL (top) to 120 dB HL (bottom) across 250–8000 Hz.
 */
@Composable
fun ClinicalAudiogramChart(
    audiogram: ClinicalAudiogram,
    highlightHz: Int? = null,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val normalBandColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    val rightEarColor = Color(0xFFE53935) // Standard clinical OD Red
    val leftEarColor = Color(0xFF1E88E5)  // Standard clinical OI Blue

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left dB HL axis labels
            Column(
                modifier = Modifier
                    .width(34.dp)
                    .height(176.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf("0", "30", "60", "90", "120").forEach { dbLabel ->
                    Text(
                        text = dbLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(176.dp)
            ) {
                val w = size.width
                val h = size.height
                val padX = 14f
                val padY = 10f
                val plotW = (w - padX * 2f).coerceAtLeast(1f)
                val plotH = (h - padY * 2f).coerceAtLeast(1f)

                fun dbToY(db: Int): Float {
                    val clamped = db.coerceIn(0, 120)
                    return padY + (clamped / 120f) * plotH
                }

                fun idxToX(idx: Int): Float {
                    val count = CLINICAL_FREQUENCIES_HZ.size
                    return padX + (idx.toFloat() / (count - 1).coerceAtLeast(1)) * plotW
                }

                // Normal hearing zone (0-20 dB HL)
                drawRect(
                    color = normalBandColor,
                    topLeft = Offset(padX, dbToY(0)),
                    size = Size(plotW, dbToY(20) - dbToY(0))
                )

                // Highlight optimal alarm frequency column if available
                if (highlightHz != null) {
                    val nearestIdx = CLINICAL_FREQUENCIES_HZ.indices.minByOrNull { idx ->
                        kotlin.math.abs(CLINICAL_FREQUENCIES_HZ[idx] - highlightHz)
                    }
                    if (nearestIdx != null) {
                        val cx = idxToX(nearestIdx)
                        val bandW = plotW / CLINICAL_FREQUENCIES_HZ.size.toFloat()
                        drawRect(
                            color = highlightColor,
                            topLeft = Offset((cx - bandW / 2f).coerceAtLeast(padX), padY),
                            size = Size(bandW, plotH)
                        )
                    }
                }

                // Horizontal dB grid lines (0, 20, 40, 60, 80, 100, 120)
                listOf(0, 20, 40, 60, 80, 100, 120).forEach { db ->
                    val y = dbToY(db)
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, y),
                        end = Offset(padX + plotW, y),
                        strokeWidth = if (db == 60) 1.6f else 1f
                    )
                }

                // Vertical frequency grid lines
                CLINICAL_FREQUENCIES_HZ.indices.forEach { idx ->
                    val x = idxToX(idx)
                    drawLine(
                        color = gridColor.copy(alpha = 0.65f),
                        start = Offset(x, padY),
                        end = Offset(x, padY + plotH),
                        strokeWidth = 1f
                    )
                }

                // Draw OI (Left Ear - Blue X) curve
                val leftPath = Path()
                CLINICAL_FREQUENCIES_HZ.forEachIndexed { idx, hz ->
                    val db = audiogram.leftEarDb[hz] ?: 60
                    val x = idxToX(idx)
                    val y = dbToY(db)
                    if (idx == 0) leftPath.moveTo(x, y) else leftPath.lineTo(x, y)
                }
                drawPath(
                    path = leftPath,
                    color = leftEarColor,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )

                // Draw OD (Right Ear - Red O) curve
                val rightPath = Path()
                CLINICAL_FREQUENCIES_HZ.forEachIndexed { idx, hz ->
                    val db = audiogram.rightEarDb[hz] ?: 60
                    val x = idxToX(idx)
                    val y = dbToY(db)
                    if (idx == 0) rightPath.moveTo(x, y) else rightPath.lineTo(x, y)
                }
                drawPath(
                    path = rightPath,
                    color = rightEarColor,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )

                // Draw standard audiometric markers (X for Left, O for Right)
                val markerR = 7.5f
                CLINICAL_FREQUENCIES_HZ.forEachIndexed { idx, hz ->
                    val x = idxToX(idx)
                    val leftY = dbToY(audiogram.leftEarDb[hz] ?: 60)
                    drawLine(
                        color = leftEarColor,
                        start = Offset(x - markerR, leftY - markerR),
                        end = Offset(x + markerR, leftY + markerR),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = leftEarColor,
                        start = Offset(x + markerR, leftY - markerR),
                        end = Offset(x - markerR, leftY + markerR),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )

                    val rightY = dbToY(audiogram.rightEarDb[hz] ?: 60)
                    drawCircle(
                        color = rightEarColor,
                        radius = markerR,
                        center = Offset(x, rightY),
                        style = Stroke(width = 3f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Frequency axis labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 40.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CLINICAL_FREQUENCIES_HZ.forEach { hz ->
                val label = if (hz >= 1000) "${hz / 1000}k" else "$hz"
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Clinical Legend (Red O = OD, Blue X = OI)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClinicalLegendItem(color = rightEarColor, symbol = "O", label = "Oído Derecho (OD)")
            ClinicalLegendItem(color = leftEarColor, symbol = "X", label = "Oído Izquierdo (OI)")
        }
    }
}

@Composable
private fun ClinicalLegendItem(color: Color, symbol: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.18f))
        ) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = color
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
