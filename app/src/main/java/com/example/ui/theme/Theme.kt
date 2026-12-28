package com.example.ui.theme

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
val LocalReducedEffects = staticCompositionLocalOf { false }

// Cards 16dp, Sheets 28dp, Pills fully round
private val PothShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    appearanceMode: String = "light",
    nightMode: Boolean? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when {
        nightMode != null -> nightMode
        appearanceMode == "dark" -> true
        appearanceMode == "light" -> false
        else -> systemDark
    }
    val context = LocalContext.current
    val lowRam = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true
    }

    val colors = if (useDark) DarkPalette else LightPalette
    val colorScheme = if (useDark) {
        darkColorScheme(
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

    CompositionLocalProvider(
        LocalPothColors provides colors,
        LocalReducedEffects provides lowRam
    ) {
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
