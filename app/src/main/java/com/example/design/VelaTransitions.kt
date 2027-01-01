package com.example.design

import androidx.activity.BackEventCompat
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.core.BrowserDestination

/**
 * Shared element / matched geometry identifiers reused across Vela screens.
 */
object VelaSharedKeys {
    const val ADDRESS_PILL = "shared_address_pill"
    const val GROUP_CHIP = "shared_group_chip"
    fun tabCard(tabId: String): String = "shared_tab_card_$tabId"
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Attaches a shared-bounds matched-geometry transition when inside a SharedTransitionLayout
 * and when system Reduce Motion is disabled. Zero-cost no-op otherwise.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.velaSharedBounds(
    key: String,
    cornerRadiusDp: Float = 22f
): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val visibilityScope = LocalAnimatedVisibilityScope.current
    val reduceMotion = Vela.capabilities.reduceMotion
    if (sharedScope == null || visibilityScope == null || reduceMotion) {
        this
    } else {
        with(sharedScope) {
            val boundsTransform = BoundsTransform { _, _ -> VelaMotion.liquidSpring() }
            this@composed.sharedBounds(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = visibilityScope,
                boundsTransform = boundsTransform,
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(cornerRadiusDp.dp))
            )
        }
    }
}

/**
 * Attaches a shared-element transition when inside a SharedTransitionLayout
 * and when system Reduce Motion is disabled. Zero-cost no-op otherwise.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.velaSharedElement(
    key: String
): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val visibilityScope = LocalAnimatedVisibilityScope.current
    val reduceMotion = Vela.capabilities.reduceMotion
    if (sharedScope == null || visibilityScope == null || reduceMotion) {
        this
    } else {
        with(sharedScope) {
            val boundsTransform = BoundsTransform { _, _ -> VelaMotion.liquidSpring() }
            this@composed.sharedElement(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = visibilityScope,
                boundsTransform = boundsTransform
            )
        }
    }
}

/**
 * GPU-only interactive swipe-back preview driven by PredictiveBackHandler progress (0f..1f).
 * Smoothly shrinks the active screen, translates it with the drag direction, and rounds corners.
 */
fun Modifier.interactiveBackPreview(
    progress: Float,
    swipeEdge: Int
): Modifier = composed {
    val reduceMotion = Vela.capabilities.reduceMotion
    if (progress <= 0.001f || reduceMotion) {
        this
    } else {
        val clamped = progress.coerceIn(0f, 1f)
        val direction = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
        this.graphicsLayer {
            val s = 1f - (0.09f * clamped)
            scaleX = s
            scaleY = s
            translationX = direction * (size.width * 0.14f * clamped)
            alpha = 1f - (0.12f * clamped)
            shape = RoundedCornerShape((28f * clamped).dp)
            clip = true
        }
    }
}

/**
 * Unified destination transitions for START_PAGE, WEB_VIEW, and TAB_GRID.
 */
fun destinationTransform(
    from: BrowserDestination,
    to: BrowserDestination,
    reduceMotion: Boolean
): ContentTransform {
    if (reduceMotion) {
        return fadeIn(tween(VelaMotion.REDUCED_DURATION_MS)) togetherWith
            fadeOut(tween(VelaMotion.REDUCED_DURATION_MS))
    }

    return when {
        to == BrowserDestination.TAB_GRID -> {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.93f, animationSpec = VelaMotion.liquidSpring())) togetherWith
                (fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = VelaMotion.gentleSpring()))
        }
        from == BrowserDestination.TAB_GRID -> {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.91f, animationSpec = VelaMotion.liquidSpring())) togetherWith
                (fadeOut(tween(170)) + scaleOut(targetScale = 0.94f, animationSpec = VelaMotion.snappySpring()))
        }
        from == BrowserDestination.START_PAGE && to == BrowserDestination.WEB_VIEW -> {
            (fadeIn(tween(220)) + slideInHorizontally(VelaMotion.liquidSpring()) { it / 6 } +
                scaleIn(initialScale = 0.97f, animationSpec = VelaMotion.liquidSpring())) togetherWith
                (fadeOut(tween(180)) + slideOutHorizontally(VelaMotion.gentleSpring()) { -it / 10 })
        }
        else -> {
            (fadeIn(tween(220)) + slideInHorizontally(VelaMotion.liquidSpring()) { -it / 6 }) togetherWith
                (fadeOut(tween(180)) + slideOutHorizontally(VelaMotion.gentleSpring()) { it / 10 } +
                    scaleOut(targetScale = 0.97f, animationSpec = VelaMotion.snappySpring()))
        }
    }
}
