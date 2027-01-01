package com.example.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.tanh

/**
 * Smooth hyperbolic rubber-band curve approximating iOS UIScrollView resistance.
 */
fun rubberBandOffset(rawDelta: Float, maxPull: Float): Float {
    if (maxPull <= 0f) return 0f
    return (tanh((rawDelta / (maxPull * 1.45f)).toDouble()) * maxPull).toFloat()
}

/**
 * Reusable inertial rubber-band overscroll modifier for vertical Compose scroll containers.
 * Operates purely in GPU graphicsLayer with zero layout thrash and honors Reduce Motion.
 */
fun Modifier.rubberBandOverscroll(
    maxPullPx: Float = 180f,
    onOffsetChanged: ((Float) -> Unit)? = null
): Modifier = composed {
    val reduceMotion = Vela.capabilities.reduceMotion
    if (reduceMotion) return@composed this

    val scope = rememberCoroutineScope()
    val rawOverscroll = remember { Animatable(0f) }

    val connection = remember(maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val current = rawOverscroll.value
                // If already stretched and user drags back toward rest, absorb smoothly first
                if (source == NestedScrollSource.UserInput && abs(current) > 0.5f && available.y != 0f) {
                    if (current * available.y < 0f) {
                        val next = current + available.y
                        val clamped = if (next * current <= 0f) 0f else next
                        val consumedY = clamped - current
                        scope.launch {
                            rawOverscroll.snapTo(clamped)
                            onOffsetChanged?.invoke(rubberBandOffset(clamped, maxPullPx))
                        }
                        return Offset(0f, consumedY)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    val next = (rawOverscroll.value + available.y * 0.65f).coerceIn(-maxPullPx * 2.2f, maxPullPx * 2.2f)
                    scope.launch {
                        rawOverscroll.snapTo(next)
                        onOffsetChanged?.invoke(rubberBandOffset(next, maxPullPx))
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val current = rawOverscroll.value
                if (abs(available.y) > 250f && abs(current) < 12f) {
                    // Brief inertial overshoot from unconsumed fling velocity
                    val impulse = (available.y * 0.04f).coerceIn(-maxPullPx * 0.85f, maxPullPx * 0.85f)
                    rawOverscroll.snapTo(impulse)
                    onOffsetChanged?.invoke(rubberBandOffset(impulse, maxPullPx))
                }
                if (abs(rawOverscroll.value) > 0.25f) {
                    rawOverscroll.animateTo(
                        targetValue = 0f,
                        animationSpec = VelaMotion.gentleSpring()
                    ) {
                        onOffsetChanged?.invoke(rubberBandOffset(value, maxPullPx))
                    }
                } else {
                    rawOverscroll.snapTo(0f)
                    onOffsetChanged?.invoke(0f)
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer {
            val pulled = rubberBandOffset(rawOverscroll.value, maxPullPx)
            translationY = pulled
        }
}

/**
 * Subtle 3D perspective receding depth applied to the background canvas when overlays/sheets open.
 */
fun Modifier.velaDepthRecede(active: Boolean): Modifier = composed {
    val reduceMotion = Vela.capabilities.reduceMotion
    val lowEnd = Vela.capabilities.lowEndDevice
    val progress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = VelaMotion.floatOrReduced(
            reduceMotion = reduceMotion,
            dampingRatio = 0.86f,
            stiffness = 300f
        ),
        label = "depthRecedeProgress"
    )
    if (progress <= 0.001f || reduceMotion) {
        this
    } else {
        this.graphicsLayer {
            cameraDistance = 14f * density
            val scale = 1f - (0.045f * progress)
            scaleX = scale
            scaleY = scale
            if (!lowEnd) {
                rotationX = 2.4f * progress
                transformOrigin = TransformOrigin(0.5f, 0.45f)
            }
            alpha = 1f - (0.08f * progress)
        }
    }
}

/**
 * Subtle 3D perspective tilt + press lift for hero tiles and preview cards.
 */
fun Modifier.velaPressTilt(
    interactionSource: InteractionSource,
    tiltDegrees: Float = 5.5f
): Modifier = composed {
    val reduceMotion = Vela.capabilities.reduceMotion
    val lowEnd = Vela.capabilities.lowEndDevice
    if (reduceMotion || lowEnd) return@composed this

    val pressed by interactionSource.collectIsPressedAsState()
    val rotX by animateFloatAsState(
        targetValue = if (pressed) -tiltDegrees else 0f,
        animationSpec = VelaMotion.floatOrReduced(false, dampingRatio = 0.68f, stiffness = 600f),
        label = "pressTiltX"
    )
    this.graphicsLayer {
        cameraDistance = 12f * density
        rotationX = rotX
    }
}

/**
 * Subtle 3D perspective tilt driven by elastic vertical overscroll on card grids.
 */
fun Modifier.velaScrollDepth(
    overscrollPx: Float,
    maxDegrees: Float = 6f
): Modifier = composed {
    val reduceMotion = Vela.capabilities.reduceMotion
    val lowEnd = Vela.capabilities.lowEndDevice
    if (reduceMotion || lowEnd || abs(overscrollPx) < 0.5f) return@composed this

    val factor = (overscrollPx / 160f).coerceIn(-1f, 1f)
    this.graphicsLayer {
        cameraDistance = 14f * density
        rotationX = factor * maxDegrees
        val s = 1f - abs(factor) * 0.015f
        scaleX = s
        scaleY = s
    }
}

/**
 * Signed resistance curve helper for horizontal drag gestures like Address Pill tab switching.
 */
fun rubberBandHorizontal(rawDrag: Float, limit: Float = 64f): Float {
    return sign(rawDrag) * rubberBandOffset(abs(rawDrag), limit)
}
