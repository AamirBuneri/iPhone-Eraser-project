package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorTokenOnSecondary = androidx.compose.ui.graphics.Color(0xFF002114)
private val ColorTokenOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF1A2842)

private val EraserDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnCyan,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanGlow,
    secondary = NeonMint,
    onSecondary = ColorTokenOnSecondary,
    secondaryContainer = MintContainer,
    onSecondaryContainer = NeonMint,
    tertiary = SignalAmber,
    onTertiary = ObsidianDeep,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = SignalAmber,
    error = AlertCrimson,
    onError = TextPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = AlertCrimson,
    background = ObsidianDeep,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = ColorTokenOutlineSubtle
)

private val EraserShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EraserDarkColorScheme,
        typography = Typography,
        shapes = EraserShapes,
        content = content
    )
}
