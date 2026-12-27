package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class NocturnePalette(
    val isNightMode: Boolean,
    val voidBg: Color,
    val deepPanel: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val border: Color,
    val borderGlow: Color,
    val accent: Color,
    val accentDim: Color,
    val secondary: Color,
    val secondaryDim: Color,
    val danger: Color,
    val dangerDim: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val noteTints: List<Color>,
    val groupColors: List<Color>
)

private val DefaultNocturnePalette = NocturnePalette(
    isNightMode = false,
    voidBg = ObsidianVoid,
    deepPanel = ObsidianDeep,
    cardSurface = ObsidianSurface,
    cardElevated = ObsidianElevated,
    border = ObsidianBorder,
    borderGlow = ObsidianBorderGlow,
    accent = NocturneAmber,
    accentDim = NocturneAmberDim,
    secondary = NocturneTeal,
    secondaryDim = NocturneTealDim,
    danger = NocturneCoral,
    dangerDim = NocturneCoralDim,
    ink = InkBright,
    inkMuted = InkMuted,
    inkSubtle = InkSubtle,
    noteTints = NoteTints,
    groupColors = GroupColors
)

private val WarmNightPalette = NocturnePalette(
    isNightMode = true,
    voidBg = NightVoid,
    deepPanel = NightDeep,
    cardSurface = NightSurface,
    cardElevated = NightElevated,
    border = NightBorder,
    borderGlow = NightBorderGlow,
    accent = NightAmber,
    accentDim = NightAmberDim,
    secondary = NightSage,
    secondaryDim = NightSageDim,
    danger = NightClay,
    dangerDim = NightClayDim,
    ink = NightInkBright,
    inkMuted = NightInkMuted,
    inkSubtle = NightInkSubtle,
    noteTints = NightNoteTints,
    groupColors = NightGroupColors
)

val LocalNocturnePalette = staticCompositionLocalOf { DefaultNocturnePalette }

private val NocturneShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun MyApplicationTheme(
    nightMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (nightMode) WarmNightPalette else DefaultNocturnePalette
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.voidBg,
        primaryContainer = palette.accentDim,
        onPrimaryContainer = palette.ink,
        secondary = palette.secondary,
        onSecondary = palette.voidBg,
        secondaryContainer = palette.secondaryDim,
        onSecondaryContainer = palette.ink,
        background = palette.voidBg,
        onBackground = palette.ink,
        surface = palette.cardSurface,
        onSurface = palette.ink,
        surfaceVariant = palette.cardElevated,
        onSurfaceVariant = palette.inkMuted,
        outline = palette.border,
        error = palette.danger,
        onError = palette.voidBg
    )

    CompositionLocalProvider(LocalNocturnePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NocturneTypography,
            shapes = NocturneShapes,
            content = content
        )
    }
}

object NocturneTheme {
    val palette: NocturnePalette
        @Composable get() = LocalNocturnePalette.current
}
