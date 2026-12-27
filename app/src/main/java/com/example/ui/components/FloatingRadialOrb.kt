package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.state.DomainPillState
import com.example.ui.state.WheelAction
import com.example.ui.theme.NocturneTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class WheelItem(
    val action: WheelAction,
    val icon: ImageVector,
    val label: String
)

private val WHEEL_ITEMS = listOf(
    WheelItem(WheelAction.SEARCH, Icons.Rounded.Search, "Search"),
    WheelItem(WheelAction.CARDS, Icons.Rounded.Layers, "Cards"),
    WheelItem(WheelAction.SAVE, Icons.Rounded.BookmarkAdd, "Save"),
    WheelItem(WheelAction.SETTINGS, Icons.Rounded.Tune, "Tune"),
    WheelItem(WheelAction.SHARE, Icons.Rounded.Share, "Share"),
    WheelItem(WheelAction.RELOAD, Icons.Rounded.Refresh, "Reload"),
    WheelItem(WheelAction.FORWARD, Icons.AutoMirrored.Rounded.ArrowForward, "Fwd"),
    WheelItem(WheelAction.BACK, Icons.AutoMirrored.Rounded.ArrowBack, "Back")
)

/**
 * The single floating control of Nocturne:
 * - Short tap toggles the radial thumb wheel in tap-to-pick mode.
 * - Hold (~185ms) and drag opens the radial wheel and selects by angle on release.
 * - Immediate drag repositions the orb vertically and snaps to either left or right edge.
 */
@Composable
fun FloatingRadialOrb(
    orbOnRight: Boolean,
    orbYFraction: Float,
    isWheelOpen: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    currentDomainPill: DomainPillState?,
    onWheelOpenChanged: (Boolean) -> Unit,
    onActionSelected: (WheelAction) -> Unit,
    onOrbMoved: (onRight: Boolean, yFraction: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isDraggingOrb by remember { mutableStateOf(false) }
    var dragOrbX by remember { mutableFloatStateOf(0f) }
    var dragOrbY by remember { mutableFloatStateOf(0f) }
    var hoveredAction by remember { mutableStateOf<WheelAction?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
        val containerW = with(density) { maxWidth.toPx() }
        val containerH = with(density) { maxHeight.toPx() }
        val orbSizePx = with(density) { 58.dp.toPx() }
        val edgeMarginPx = with(density) { 18.dp.toPx() }
        val wheelRadiusPx = with(density) { 126.dp.toPx() }
        val itemSizePx = with(density) { 52.dp.toPx() }
        val slopPx = with(density) { 14.dp.toPx() }

        val targetX = if (orbOnRight) {
            containerW - edgeMarginPx - orbSizePx / 2f
        } else {
            edgeMarginPx + orbSizePx / 2f
        }
        val targetY = (containerH * orbYFraction).coerceIn(
            with(density) { 96.dp.toPx() },
            (containerH - with(density) { 92.dp.toPx() }).coerceAtLeast(120f)
        )

        val orbCenterX by animateFloatAsState(
            targetValue = if (isDraggingOrb) dragOrbX else targetX,
            animationSpec = if (isDraggingOrb) spring(stiffness = Spring.StiffnessHigh) else spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "orbX"
        )
        val orbCenterY by animateFloatAsState(
            targetValue = if (isDraggingOrb) dragOrbY else targetY,
            animationSpec = if (isDraggingOrb) spring(stiffness = Spring.StiffnessHigh) else spring(
                dampingRatio = 0.76f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "orbY"
        )

        // When wheel opens, shift its center gently inward so all 8 radial items fit comfortably on-screen
        val wheelCenterX = if (orbOnRight) {
            (containerW - wheelRadiusPx - with(density) { 40.dp.toPx() }).coerceIn(wheelRadiusPx + 24f, containerW - 40f)
        } else {
            (wheelRadiusPx + with(density) { 40.dp.toPx() }).coerceIn(40f, containerW - wheelRadiusPx - 24f)
        }
        val wheelCenterY = orbCenterY.coerceIn(
            wheelRadiusPx + with(density) { 88.dp.toPx() },
            (containerH - wheelRadiusPx - with(density) { 44.dp.toPx() }).coerceAtLeast(wheelRadiusPx + 88f)
        )

        // Calculate angles for the 8 items fanning cleanly in a full 360 ring around wheelCenter
        fun angleForIndex(index: Int): Double {
            val step = (2.0 * PI) / WHEEL_ITEMS.size
            // Start at top (-PI/2) clockwise
            return -PI / 2.0 + index * step
        }

        fun pickActionForOffset(pointerInRoot: Offset): WheelAction? {
            val dx = pointerInRoot.x - wheelCenterX
            val dy = pointerInRoot.y - wheelCenterY
            val dist = hypot(dx, dy)
            if (dist < with(density) { 34.dp.toPx() }) return null
            var angle = atan2(dy.toDouble(), dx.toDouble()) + PI / 2.0
            if (angle < 0) angle += 2.0 * PI
            val step = (2.0 * PI) / WHEEL_ITEMS.size
            val idx = (((angle + step / 2.0) % (2.0 * PI)) / step).toInt().coerceIn(0, WHEEL_ITEMS.lastIndex)
            return WHEEL_ITEMS[idx].action
        }

        // Scrim when radial wheel is open
        AnimatedVisibility(
            visible = isWheelOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.voidBg.copy(alpha = 0.68f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        hoveredAction = null
                        onWheelOpenChanged(false)
                    }
            )
        }

        // Radial wheel track & items
        AnimatedVisibility(
            visible = isWheelOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Draw delicate concentric ring + connector arc
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.accent.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(wheelCenterX, wheelCenterY),
                            radius = wheelRadiusPx + 58.dp.toPx()
                        ),
                        radius = wheelRadiusPx + 58.dp.toPx(),
                        center = Offset(wheelCenterX, wheelCenterY)
                    )
                    drawCircle(
                        color = palette.borderGlow.copy(alpha = 0.55f),
                        radius = wheelRadiusPx,
                        center = Offset(wheelCenterX, wheelCenterY),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.25f),
                        radius = 44.dp.toPx(),
                        center = Offset(wheelCenterX, wheelCenterY),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Center readout shows hovered action label or current domain + lock indicator
                val centerLabelOffset = IntOffset(
                    (wheelCenterX - with(density) { 58.dp.toPx() }).roundToInt(),
                    (wheelCenterY - with(density) { 30.dp.toPx() }).roundToInt()
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { centerLabelOffset }
                        .size(width = 116.dp, height = 60.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            hoveredAction = null
                            onWheelOpenChanged(false)
                        }
                ) {
                    if (hoveredAction != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = hoveredAction!!.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = palette.accent
                            )
                            Text(
                                text = "release",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted
                            )
                        }
                    } else if (currentDomainPill != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (currentDomainPill.isSecure) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = if (currentDomainPill.isSecure) palette.secondary else palette.danger,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(2.dp))
                            Text(
                                text = currentDomainPill.domain.take(14),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted,
                                maxLines = 1
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_overlay),
                            tint = palette.inkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 8 radial action nodes
                WHEEL_ITEMS.forEachIndexed { index, item ->
                    val angle = angleForIndex(index)
                    val cx = wheelCenterX + (wheelRadiusPx * cos(angle)).toFloat()
                    val cy = wheelCenterY + (wheelRadiusPx * sin(angle)).toFloat()
                    val isHovered = hoveredAction == item.action
                    val isEnabled = when (item.action) {
                        WheelAction.BACK -> canGoBack
                        WheelAction.FORWARD -> canGoForward
                        else -> true
                    }
                    val nodeScale by animateFloatAsState(
                        targetValue = if (isHovered) 1.22f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                        label = "nodeScale_$index"
                    )

                    Surface(
                        shape = CircleShape,
                        color = when {
                            isHovered -> palette.accent
                            else -> palette.cardElevated.copy(alpha = 0.96f)
                        },
                        border = BorderStroke(
                            width = if (isHovered) 2.dp else 1.dp,
                            color = if (isHovered) palette.ink else palette.borderGlow
                        ),
                        shadowElevation = if (isHovered) 14.dp else 6.dp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (cx - itemSizePx / 2f).roundToInt(),
                                    (cy - itemSizePx / 2f).roundToInt()
                                )
                            }
                            .size(52.dp)
                            .scale(nodeScale)
                            .alpha(if (isEnabled) 1f else 0.42f)
                            .clickable(enabled = isEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                hoveredAction = null
                                onWheelOpenChanged(false)
                                onActionSelected(item.action)
                            }
                            .testTag("wheel_${item.action.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isHovered) palette.voidBg else palette.ink,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = if (isHovered) palette.voidBg else palette.inkMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // The single floating Orb itself
        val orbElevation by animateDpAsState(if (isDraggingOrb || isWheelOpen) 16.dp else 8.dp, label = "orbElev")

        Surface(
            shape = CircleShape,
            color = if (isWheelOpen) palette.accent else palette.deepPanel.copy(alpha = 0.95f),
            border = BorderStroke(
                width = if (isWheelOpen) 2.dp else 1.4.dp,
                color = if (isWheelOpen) palette.ink else palette.accent.copy(alpha = 0.85f)
            ),
            shadowElevation = orbElevation,
            modifier = Modifier
                .offset {
                    IntOffset(
                        (orbCenterX - orbSizePx / 2f).roundToInt(),
                        (orbCenterY - orbSizePx / 2f).roundToInt()
                    )
                }
                .size(58.dp)
                .testTag("floating_orb")
                .pointerInput(orbOnRight, orbYFraction, isWheelOpen) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startLocal = down.position
                        val startRoot = Offset(
                            orbCenterX - orbSizePx / 2f + startLocal.x,
                            orbCenterY - orbSizePx / 2f + startLocal.y
                        )
                        var longPressTriggered = false
                        var movedForReposition = false
                        var holdJob: Job? = null

                        if (!isWheelOpen) {
                            holdJob = scope.launch {
                                delay(190L)
                                if (!movedForReposition) {
                                    longPressTriggered = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onWheelOpenChanged(true)
                                }
                            }
                        }

                        var currentRoot = startRoot
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                currentRoot = Offset(
                                    orbCenterX - orbSizePx / 2f + change.position.x,
                                    orbCenterY - orbSizePx / 2f + change.position.y
                                )
                                val delta = change.position - startLocal
                                val dist = hypot(delta.x, delta.y)

                                if (!change.pressed) {
                                    holdJob?.cancel()
                                    if (longPressTriggered) {
                                        val picked = hoveredAction
                                        hoveredAction = null
                                        if (picked != null) {
                                            val enabled = when (picked) {
                                                WheelAction.BACK -> canGoBack
                                                WheelAction.FORWARD -> canGoForward
                                                else -> true
                                            }
                                            if (enabled) {
                                                onWheelOpenChanged(false)
                                                onActionSelected(picked)
                                            } else {
                                                onWheelOpenChanged(false)
                                            }
                                        }
                                    } else if (movedForReposition) {
                                        isDraggingOrb = false
                                        val snapRight = currentRoot.x >= containerW / 2f
                                        val newYFrac = (currentRoot.y / containerH).coerceIn(0.14f, 0.86f)
                                        onOrbMoved(snapRight, newYFrac)
                                    } else {
                                        // Clean short tap toggles radial wheel
                                        onWheelOpenChanged(!isWheelOpen)
                                    }
                                    change.consume()
                                    break
                                }

                                if (longPressTriggered) {
                                    val newHover = pickActionForOffset(currentRoot)
                                    if (newHover != hoveredAction) {
                                        hoveredAction = newHover
                                        if (newHover != null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    change.consume()
                                } else if (!isWheelOpen && dist > slopPx) {
                                    holdJob?.cancel()
                                    movedForReposition = true
                                    isDraggingOrb = true
                                    dragOrbX = currentRoot.x.coerceIn(edgeMarginPx, containerW - edgeMarginPx)
                                    dragOrbY = currentRoot.y.coerceIn(
                                        with(density) { 80.dp.toPx() },
                                        containerH - with(density) { 80.dp.toPx() }
                                    )
                                    change.consume()
                                }
                            }
                        } finally {
                            holdJob?.cancel()
                            isDraggingOrb = false
                        }
                    }
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isWheelOpen) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_overlay),
                        tint = palette.voidBg,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    // Custom minimalist radial dial emblem inside the orb
                    Canvas(modifier = Modifier.size(26.dp)) {
                        val c = center
                        val r = size.minDimension / 2f
                        drawCircle(
                            color = palette.accent.copy(alpha = 0.25f),
                            radius = r,
                            center = c
                        )
                        drawCircle(
                            color = palette.accent,
                            radius = r * 0.78f,
                            center = c,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        drawCircle(
                            color = palette.secondary,
                            radius = r * 0.28f,
                            center = c
                        )
                        // Small tick mark indicating active edge orientation
                        val tickAngle = if (orbOnRight) PI else 0.0
                        val tx = c.x + (r * 0.78f * cos(tickAngle)).toFloat()
                        val ty = c.y + (r * 0.78f * sin(tickAngle)).toFloat()
                        drawCircle(
                            color = palette.ink,
                            radius = 2.4.dp.toPx(),
                            center = Offset(tx, ty)
                        )
                    }
                }
            }
        }
    }
}
