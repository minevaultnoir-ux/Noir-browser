package com.example.design

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * Shared spring presets and motion rules for Vela.
 * All motion automatically adapts when the system "Reduce Motion" setting is enabled.
 */
object VelaMotion {
    const val REDUCED_DURATION_MS = 120
    const val QUICK_DURATION_MS = 180
    const val STANDARD_DURATION_MS = 280

    fun <T> snappySpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = 580f,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> liquidSpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = 380f,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> bouncySpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.62f,
        stiffness = 440f,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> gentleSpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.86f,
        stiffness = 300f,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> floatSpring(
        dampingRatio: Float = 0.78f,
        stiffness: Float = Spring.StiffnessMediumLow
    ): FiniteAnimationSpec<T> = spring(dampingRatio = dampingRatio, stiffness = stiffness)

    fun <T> specOrReduced(
        reduceMotion: Boolean,
        normal: FiniteAnimationSpec<T>
    ): FiniteAnimationSpec<T> = if (reduceMotion) tween(REDUCED_DURATION_MS) else normal

    fun floatOrReduced(
        reduceMotion: Boolean,
        dampingRatio: Float = 0.72f,
        stiffness: Float = 580f
    ): FiniteAnimationSpec<Float> = if (reduceMotion) {
        tween(REDUCED_DURATION_MS)
    } else {
        spring(dampingRatio = dampingRatio, stiffness = stiffness)
    }

    fun dpOrReduced(
        reduceMotion: Boolean,
        dampingRatio: Float = 0.78f,
        stiffness: Float = 380f
    ): FiniteAnimationSpec<Dp> = if (reduceMotion) {
        tween(REDUCED_DURATION_MS)
    } else {
        spring(dampingRatio = dampingRatio, stiffness = stiffness)
    }
}

/**
 * Applies smooth GPU-only press feedback (scale + slight opacity shift) using the shared spring presets.
 * Safe to stack on any clickable/combinedClickable element without affecting layout bounds.
 */
fun Modifier.velaPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    pressedAlpha: Float = 0.88f
): Modifier = composed {
    val reduceMotion = Vela.capabilities.reduceMotion
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = VelaMotion.floatOrReduced(
            reduceMotion = reduceMotion,
            dampingRatio = 0.68f,
            stiffness = 650f
        ),
        label = "velaPressScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedAlpha else 1f,
        animationSpec = tween(durationMillis = if (pressed) 70 else 140),
        label = "velaPressAlpha"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

/**
 * Convenience overload for containers that track press state inside a dedicated source.
 */
@Composable
fun rememberVelaInteractionSource(): MutableInteractionSource =
    androidx.compose.runtime.remember { MutableInteractionSource() }
