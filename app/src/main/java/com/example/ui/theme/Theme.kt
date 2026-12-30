package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AlarmakitDarkColorScheme = darkColorScheme(
    primary = LuminousAmber,
    onPrimary = OnLuminousAmber,
    primaryContainer = LuminousAmberContainer,
    onPrimaryContainer = OnLuminousAmberContainer,
    secondary = AcousticTeal,
    onSecondary = OnAcousticTeal,
    secondaryContainer = AcousticTealContainer,
    onSecondaryContainer = OnAcousticTealContainer,
    tertiary = SignalCoral,
    onTertiary = OnSignalCoral,
    tertiaryContainer = SignalCoralContainer,
    onTertiaryContainer = OnSignalCoralContainer,
    error = SignalCoral,
    onError = OnSignalCoral,
    errorContainer = SignalCoralContainer,
    onErrorContainer = OnSignalCoralContainer,
    background = ObsidianBg,
    onBackground = OffWhiteText,
    surface = ObsidianSurface,
    onSurface = OffWhiteText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

private val AlarmakitLightColorScheme = lightColorScheme(
    primary = DeepAmber,
    onPrimary = OnDeepAmber,
    primaryContainer = DeepAmberContainer,
    onPrimaryContainer = OnDeepAmberContainer,
    secondary = DeepTeal,
    onSecondary = OnDeepTeal,
    secondaryContainer = DeepTealContainer,
    onSecondaryContainer = OnDeepTealContainer,
    tertiary = CrimsonAlert,
    onTertiary = OnCrimsonAlert,
    tertiaryContainer = CrimsonAlertContainer,
    onTertiaryContainer = OnCrimsonAlertContainer,
    error = CrimsonAlert,
    onError = OnCrimsonAlert,
    errorContainer = CrimsonAlertContainer,
    onErrorContainer = OnCrimsonAlertContainer,
    background = AlabasterBg,
    onBackground = InkText,
    surface = PureWhiteSurface,
    onSurface = InkText,
    surfaceVariant = WarmPaperSurface,
    onSurfaceVariant = CharcoalMutedText,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = AlabasterBg,
    surfaceContainer = PureWhiteSurface,
    surfaceContainerHigh = WarmPaperSurface,
    surfaceContainerHighest = WarmPaperHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

val AlarmakitShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun AlarmakitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AlarmakitDarkColorScheme else AlarmakitLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AlarmakitTypography,
        shapes = AlarmakitShapes,
        content = content
    )
}
