package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JungleDarkColorScheme = darkColorScheme(
    primary = TempleGold,
    onPrimary = JungleObsidian,
    primaryContainer = TempleGoldDeep,
    onPrimaryContainer = IvorySand,
    secondary = EmeraldGlow,
    onSecondary = JungleObsidian,
    secondaryContainer = JungleSurfaceVariant,
    onSecondaryContainer = IvorySand,
    tertiary = WaterfallCyan,
    onTertiary = JungleObsidian,
    background = JungleObsidian,
    onBackground = IvorySand,
    surface = JungleSurface,
    onSurface = IvorySand,
    surfaceVariant = JungleSurfaceVariant,
    onSurfaceVariant = MutedMoss,
    outline = JungleCardBorder,
    error = TorchCrimson,
    onError = IvorySand
)

private val JungleShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun JungleEscapeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JungleDarkColorScheme,
        typography = JungleTypography,
        shapes = JungleShapes,
        content = content
    )
}
