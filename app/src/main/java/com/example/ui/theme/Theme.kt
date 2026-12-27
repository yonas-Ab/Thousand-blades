package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KiloBladeColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = VoidBlack,
    primaryContainer = AbyssalNavy,
    onPrimaryContainer = CyberCyan,
    secondary = CyberMagenta,
    onSecondary = WhiteHot,
    secondaryContainer = PlasmaVioletDim,
    onSecondaryContainer = WhiteHot,
    tertiary = PlasmaViolet,
    onTertiary = WhiteHot,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = GlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = HairlineSlate,
    outlineVariant = CyberCyanDim,
    error = CrimsonOverdrive,
    onError = WhiteHot,
)

private val KiloBladeShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun KiloBladeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KiloBladeColorScheme,
        typography = KiloBladeTypography,
        shapes = KiloBladeShapes,
        content = content,
    )
}
