package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LastLightColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = NightBg,
    primaryContainer = PanelSurfaceElevated,
    onPrimaryContainer = BeamWhite,
    secondary = BeamBlue,
    onSecondary = NightBg,
    secondaryContainer = PanelSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = BeamGreen,
    onTertiary = NightBg,
    background = NightBg,
    onBackground = TextPrimary,
    surface = PanelSurface,
    onSurface = TextPrimary,
    surfaceVariant = PanelSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = PanelBorder,
    error = DangerRose,
    onError = NightBg,
)

private val LastLightShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun LastLightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LastLightColorScheme,
        typography = LastLightTypography,
        shapes = LastLightShapes,
        content = content,
    )
}
