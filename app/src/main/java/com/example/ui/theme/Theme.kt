package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FFRewardsDarkColorScheme = darkColorScheme(
    primary = NeonOrange,
    onPrimary = DeepBlack,
    primaryContainer = NeonOrangeDeep,
    onPrimaryContainer = TextPrimary,
    secondary = GoldenYellow,
    onSecondary = DeepBlack,
    secondaryContainer = GoldenDeep,
    onSecondaryContainer = TextPrimary,
    tertiary = DiamondCyan,
    onTertiary = DeepBlack,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderLight,
    outlineVariant = GlassBorderOrange,
    error = CrimsonError,
    onError = TextPrimary
)

val FFRewardsShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FFRewardsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FFRewardsDarkColorScheme,
        typography = FFRewardsTypography,
        shapes = FFRewardsShapes,
        content = content
    )
}
