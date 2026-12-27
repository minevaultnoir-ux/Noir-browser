package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PothColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val privateBg: Color,
    val privateInk: Color
)

private val LightPalette = PothColors(
    isDark = false,
    bg = LightBg,
    surface = LightSurface,
    surfaceElevated = LightSurfaceElevated,
    border = LightBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    accent = LightAccent,
    accentSoft = LightAccentSoft,
    danger = LightDanger,
    dangerSoft = LightDangerSoft,
    privateBg = LightPrivateBg,
    privateInk = LightPrivateInk
)

private val DarkPalette = PothColors(
    isDark = true,
    bg = DarkBg,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    border = DarkBorder,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    accent = DarkAccent,
    accentSoft = DarkAccentSoft,
    danger = DarkDanger,
    dangerSoft = DarkDangerSoft,
    privateBg = DarkPrivateBg,
    privateInk = DarkPrivateInk
)

val LocalPothColors = staticCompositionLocalOf { LightPalette }

private val PothShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun MyApplicationTheme(
    nightMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (nightMode) DarkPalette else LightPalette
    val colorScheme = if (nightMode) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.bg,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.textPrimary,
            background = colors.bg,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.danger
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            primaryContainer = colors.accentSoft,
            onPrimaryContainer = colors.textPrimary,
            background = colors.bg,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.danger
        )
    }

    CompositionLocalProvider(LocalPothColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PothTypography,
            shapes = PothShapes,
            content = content
        )
    }
}

object PothTheme {
    val colors: PothColors
        @Composable get() = LocalPothColors.current
}
