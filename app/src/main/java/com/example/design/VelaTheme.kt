package com.example.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.ThemeMode

private val VelaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun VelaTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val palette = if (useDark) DarkVelaColors else LightVelaColors
    val scheme = if (useDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.ink,
            background = palette.canvas,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.cardElevated,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.hairline,
            error = palette.destructive
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.ink,
            background = palette.canvas,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.cardElevated,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.hairline,
            error = palette.destructive
        )
    }

    val capabilities = rememberVelaCapabilities()
    CompositionLocalProvider(
        LocalVelaColors provides palette,
        LocalVelaCapabilities provides capabilities
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = VelaTypography,
            shapes = VelaShapes,
            content = content
        )
    }
}

object Vela {
    val colors: VelaColors
        @Composable get() = LocalVelaColors.current

    val capabilities: VelaCapabilities
        @Composable get() = LocalVelaCapabilities.current

    val motion: VelaMotion get() = VelaMotion
}
