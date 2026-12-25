package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = OutlineDark.copy(alpha = 0.55f)

private val DidehbanDarkColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = OnAmberPrimary,
    primaryContainer = AmberPrimaryContainer,
    onPrimaryContainer = AmberPrimary,
    secondary = SafeEmerald,
    onSecondary = BackgroundDark,
    secondaryContainer = SafeEmeraldContainer,
    onSecondaryContainer = SafeEmerald,
    tertiary = AnimalCyan,
    onTertiary = BackgroundDark,
    tertiaryContainer = AnimalCyanContainer,
    onTertiaryContainer = AnimalCyan,
    error = DangerRed,
    onError = TextPrimary,
    errorContainer = DangerRedContainer,
    onErrorContainer = DangerRed,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = BackgroundDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighest,
    surfaceContainerHighest = SurfaceHighest,
    outline = OutlineDark,
    outlineVariant = ColorOutlineSubtle
)

val DidehbanShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun DidehbanTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DidehbanDarkColorScheme,
        typography = Typography,
        shapes = DidehbanShapes,
        content = content
    )
}
