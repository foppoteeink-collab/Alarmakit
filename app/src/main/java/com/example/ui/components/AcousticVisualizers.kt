package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CALIBRATION_FREQUENCIES_HZ
import com.example.model.HearingRating
import com.example.model.WaveformType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RatingClearDark
import com.example.ui.theme.RatingClearLight
import com.example.ui.theme.RatingFaintDark
import com.example.ui.theme.RatingFaintLight
import com.example.ui.theme.RatingNoneDark
import com.example.ui.theme.RatingNoneLight
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.sin

/**
 * Real-time animated acoustic oscilloscope reflecting active frequency (Hz) and waveform shape.
 */
@Composable
fun LiveOscilloscopeCanvas(
    frequencyHz: Int,
    waveform: WaveformType,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary
) {
    val infiniteTransition = rememberInfiniteTransition(label = "oscilloscope_phase")
    val phaseShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 1100 else 3600,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_pulse"
    )

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Subtle precision studio grid lines
        drawLine(
            color = gridColor,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.2f
        )
        for (i in 1..3) {
            val x = w * (i / 4f)
            drawLine(
                color = gridColor.copy(alpha = 0.25f),
                start = Offset(x, h * 0.12f),
                end = Offset(x, h * 0.88f),
                strokeWidth = 1f
            )
        }

        // Map frequency (80..8000 Hz) logarithmically to visible wave cycles (1.8..10 cycles)
        val normFreq = ((ln(frequencyHz.coerceIn(80, 8000).toFloat()) - ln(80f)) /
            (ln(8000f) - ln(80f))).coerceIn(0f, 1f)
        val cycles = 1.8f + normFreq * 8.2f
        val amplitude = h * (if (isActive) 0.34f * pulseScale else 0.12f)

        val steps = 140
        val primaryPath = Path()
        val harmonicPath = Path()

        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = t * w
            // Taper edges cleanly so the wave floats gracefully inside its card
            val window = sin(t * PI).toFloat()
            val baseAngle = t * cycles * (2f * PI.toFloat()) - phaseShift

            val sample = when (waveform) {
                WaveformType.PURE_SINE -> sin(baseAngle)
                WaveformType.HARMONIC_PULSE ->
                    0.58f * sin(baseAngle) + 0.27f * sin(2f * baseAngle) + 0.15f * sin(3f * baseAngle)
                WaveformType.MODULATED_SWEEP -> {
                    val mod = 1f + 0.35f * sin(t * 2f * PI.toFloat() + phaseShift * 0.5f)
                    sin(baseAngle * mod)
                }
            }

            val y = midY - (sample * amplitude * window)
            val yGhost = midY - (sin(baseAngle * 0.5f + 0.9f) * amplitude * 0.55f * window)

            if (i == 0) {
                primaryPath.moveTo(x, y)
                harmonicPath.moveTo(x, yGhost)
            } else {
                primaryPath.lineTo(x, y)
                harmonicPath.lineTo(x, yGhost)
            }
        }

        // Secondary ambient overtone trace
        drawPath(
            path = harmonicPath,
            color = secondaryColor.copy(alpha = if (isActive) 0.42f else 0.20f),
            style = Stroke(width = if (isActive) 3.5f else 2f, cap = StrokeCap.Round)
        )

        // Primary luminous waveform stroke
        drawPath(
            path = primaryPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = if (isActive) 0.85f else 0.4f),
                    primaryColor,
                    secondaryColor.copy(alpha = if (isActive) 0.85f else 0.4f)
                )
            ),
            style = Stroke(width = if (isActive) 6.5f else 3.2f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Interactive 10-band visual audiogram displaying the user's perceived hearing profile.
 */
@Composable
fun AudiogramChart(
    ratings: Map<Int, HearingRating>,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val clearColor = if (isDark) RatingClearDark else RatingClearLight
    val faintColor = if (isDark) RatingFaintDark else RatingFaintLight
    val noneColor = if (isDark) RatingNoneDark else RatingNoneLight
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            val count = CALIBRATION_FREQUENCIES_HZ.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.56f).coerceIn(10f, 34f)
            val maxBarHeight = size.height - 16f

            CALIBRATION_FREQUENCIES_HZ.forEachIndexed { index, hz ->
                val rating = ratings[hz] ?: HearingRating.NOT_HEARD
                val left = index * slotWidth + (slotWidth - barWidth) / 2f

                // Background rail
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 8f),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )

                val fillFraction = when (rating) {
                    HearingRating.CLEAR -> 0.96f
                    HearingRating.FAINT -> 0.52f
                    HearingRating.NOT_HEARD -> 0.14f
                }
                val barColor = when (rating) {
                    HearingRating.CLEAR -> clearColor
                    HearingRating.FAINT -> faintColor
                    HearingRating.NOT_HEARD -> noneColor.copy(alpha = 0.45f)
                }
                val fillHeight = maxBarHeight * fillFraction
                val top = 8f + (maxBarHeight - fillHeight)

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, fillHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CALIBRATION_FREQUENCIES_HZ.forEach { hz ->
                val label = if (hz >= 1000) {
                    if (hz % 1000 == 0) "${hz / 1000}k" else "${hz / 1000}.${(hz % 1000) / 100}k"
                } else {
                    "$hz"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Tactile 3-second Hold-to-Dismiss circular control for the active alarm screen.
 * Prevents accidental dismissal while half-asleep and fires haptic ticks each second.
 */
@Composable
fun HoldToDismissButton(
    holdSeconds: Int,
    onTickSecond: () -> Unit,
    onDismissed: () -> Unit,
    onEarlyRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var secondsLeft by remember(holdSeconds) { mutableIntStateOf(holdSeconds) }

    val currentHoldSeconds by rememberUpdatedState(holdSeconds)
    val currentOnTick by rememberUpdatedState(onTickSecond)
    val currentOnDismissed by rememberUpdatedState(onDismissed)
    val currentOnEarlyRelease by rememberUpdatedState(onEarlyRelease)

    val ringTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val ringActiveColor = MaterialTheme.colorScheme.tertiary
    val accentGlow = MaterialTheme.colorScheme.primary

    val idlePulse = rememberInfiniteTransition(label = "dismiss_idle_pulse")
    val haloRadiusScale by idlePulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(228.dp)
            .testTag("hold_to_dismiss_button")
            .semantics {
                contentDescription = "Mantén presionado $holdSeconds segundos para apagar la alarma"
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isHolding = true
                    var completed = false
                    var holdJob: Job? = null

                    holdJob = scope.launch {
                        val totalMs = currentHoldSeconds * 1000L
                        val startTime = System.currentTimeMillis()
                        var lastSecondAnnounced = currentHoldSeconds
                        currentOnTick()

                        while (true) {
                            val elapsed = System.currentTimeMillis() - startTime
                            val frac = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                            progress.snapTo(frac)

                            val remaining = ceil(((totalMs - elapsed).coerceAtLeast(0L)) / 1000.0).toInt()
                                .coerceIn(0, currentHoldSeconds)
                            secondsLeft = remaining
                            if (remaining < lastSecondAnnounced && remaining > 0) {
                                lastSecondAnnounced = remaining
                                currentOnTick()
                            }

                            if (elapsed >= totalMs) {
                                completed = true
                                currentOnTick()
                                currentOnDismissed()
                                break
                            }
                            delay(16L)
                        }
                    }

                    waitForUpOrCancellation()
                    isHolding = false
                    holdJob.cancel()

                    if (!completed) {
                        secondsLeft = currentHoldSeconds
                        currentOnEarlyRelease()
                        scope.launch {
                            progress.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 14.dp.toPx()
            val inset = strokePx / 2f + 10.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

            // Outer breathing halo
            drawCircle(
                color = (if (isHolding) ringActiveColor else accentGlow).copy(alpha = if (isHolding) 0.22f else 0.14f),
                radius = (size.minDimension / 2f) * if (isHolding) 1.0f else haloRadiusScale
            )

            // Circular track
            drawArc(
                color = ringTrackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress sweep
            if (progress.value > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(accentGlow, ringActiveColor, accentGlow)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * progress.value,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        // Inner circular touch core
        Surface(
            shape = CircleShape,
            color = if (isHolding) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .size(168.dp)
                .border(
                    width = 2.dp,
                    color = if (isHolding) ringActiveColor else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape
                )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = if (isHolding) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isHolding) "${secondsLeft.coerceAtLeast(1)} s" else "APAGAR",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isHolding) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isHolding) "Sigue manteniendo" else "Mantén $holdSeconds s",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isHolding) {
                        MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun SensoryBadge(
    icon: ImageVector,
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor
        )
    }
}
