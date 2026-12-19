package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorElevatedHighest = androidx.compose.ui.graphics.Color(0xFF2B3140)
private val ColorDivider = androidx.compose.ui.graphics.Color(0xFF202531)

private val RoyalDarkColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianBg,
    primaryContainer = RoyalGoldContainer,
    onPrimaryContainer = RoyalGoldBright,
    secondary = SlateText,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = IvoryText,
    tertiary = LiveRuby,
    onTertiary = IvoryText,
    tertiaryContainer = LiveRubyContainer,
    onTertiaryContainer = IvoryText,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = SlateText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ColorElevatedHighest,
    outline = SubtleBorder,
    outlineVariant = ColorDivider,
    error = LiveRuby,
    onError = IvoryText,
    errorContainer = LiveRubyContainer,
    onErrorContainer = IvoryText
)

val RoyalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RoiIptvTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoyalDarkColorScheme,
        typography = Typography,
        shapes = RoyalShapes,
        content = content
    )
}
