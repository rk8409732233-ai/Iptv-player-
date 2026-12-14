package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LiquidGlassColorScheme = darkColorScheme(
    primary = LiquidCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ColorTokens.PrimaryContainer,
    onPrimaryContainer = IceWhite,
    secondary = LiquidCobalt,
    onSecondary = IceWhite,
    secondaryContainer = ElevatedGlassNavy,
    onSecondaryContainer = IceWhite,
    tertiary = IridescentViolet,
    onTertiary = IceWhite,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = DeepGlassNavy,
    onSurface = IceWhite,
    surfaceVariant = ElevatedGlassNavy,
    onSurfaceVariant = FrostedSilver,
    outline = ColorTokens.GlassBorderSubtle,
    outlineVariant = ColorTokens.GlassBorderFaint,
    error = LivePulseRed,
    onError = IceWhite
)

private object ColorTokens {
    val PrimaryContainer = FrostedSlate
    val GlassBorderSubtle = androidx.compose.ui.graphics.Color(0x40FFFFFF)
    val GlassBorderFaint = androidx.compose.ui.graphics.Color(0x1FFFFFFF)
}

val LiquidShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun LuminaStreamTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LiquidGlassColorScheme,
        typography = AppTypography,
        shapes = LiquidShapes,
        content = content
    )
}
