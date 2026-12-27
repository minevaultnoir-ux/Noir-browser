package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NightOverlayAmber
import com.example.ui.theme.NightOverlayDark
import com.example.ui.theme.NocturneTheme

@Composable
fun NocturneCanvasBackdrop(
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette
    val voidColor by animateColorAsState(palette.voidBg, tween(350), label = "voidBg")
    val glowAccent = palette.accent.copy(alpha = if (palette.isNightMode) 0.045f else 0.075f)
    val glowSecondary = palette.secondary.copy(alpha = if (palette.isNightMode) 0.03f else 0.055f)
    val dotColor = palette.inkSubtle.copy(alpha = if (palette.isNightMode) 0.16f else 0.20f)

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = voidColor)

        // Subtle atmospheric corner glows
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowAccent, Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.18f),
                radius = size.maxDimension * 0.55f
            ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * 0.85f, size.height * 0.18f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowSecondary, Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.82f),
                radius = size.maxDimension * 0.5f
            ),
            radius = size.maxDimension * 0.5f,
            center = Offset(size.width * 0.12f, size.height * 0.82f)
        )

        // Architectural dot grid for the spatial canvas feel
        val step = 28.dp.toPx()
        val cols = (size.width / step).toInt() + 1
        val rows = (size.height / step).toInt() + 1
        val dotRadius = 1.1.dp.toPx()
        for (r in 1 until rows) {
            val y = r * step
            for (c in 1 until cols) {
                val x = c * step
                drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, y))
            }
        }
    }
}

/**
 * Full-window warm amber dim overlay for Night Mode.
 * Pure visual wash — does not intercept touches or gestures.
 */
@Composable
fun NightModeWarmOverlay(
    enabled: Boolean,
    intensity: Float,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val clamped = intensity.coerceIn(0.08f, 0.45f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NightOverlayDark.copy(alpha = clamped * 0.72f))
            .background(NightOverlayAmber.copy(alpha = clamped * 0.28f))
    )
}
