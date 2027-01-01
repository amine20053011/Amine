package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val TipsByAmineColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = EmeraldBright,
    secondary = GoldAccent,
    onSecondary = OnGold,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldShimmer,
    tertiary = EmeraldBright,
    onTertiary = OnEmerald,
    background = StadiumNightBg,
    onBackground = TextPrimary,
    surface = PitchSurface,
    onSurface = TextPrimary,
    surfaceVariant = PitchSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = StadiumNightBg,
    surfaceContainerLow = PitchSurface,
    surfaceContainer = PitchSurfaceHigh,
    surfaceContainerHigh = PitchSurfaceHighest,
    surfaceContainerHighest = PitchBorder,
    outline = PitchBorder,
    outlineVariant = PitchSurfaceHighest,
    error = StatusLost,
    onError = TextPrimary,
    errorContainer = StatusLostBg,
    onErrorContainer = StatusLost
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TipsByAmineTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = TipsByAmineColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
