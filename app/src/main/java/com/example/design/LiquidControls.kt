package com.example.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlin.math.abs

/**
 * iOS-inspired Liquid Glass toggle switch.
 * Features a sliding glossy pill thumb that gently stretches mid-transition and settles with spring physics.
 */
@Composable
fun LiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val colors = Vela.colors
    val reduceMotion = Vela.capabilities.reduceMotion
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }

    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = VelaMotion.floatOrReduced(
            reduceMotion = reduceMotion,
            dampingRatio = 0.68f,
            stiffness = 460f
        ),
        label = "liquidSwitchProgress"
    )
    // Mid-flight stretch peaks at progress = 0.5 for a fluid droplet feel
    val midStretch = if (reduceMotion) 0f else (1f - abs(progress - 0.5f) * 2f).coerceIn(0f, 1f)
    val trackWidth = 54.dp
    val trackHeight = 32.dp
    val thumbHeight = 26.dp
    val baseThumbWidth = 26.dp
    val stretchExtra = 8.dp * midStretch
    val thumbWidth = baseThumbWidth + stretchExtra
    val maxTravel = trackWidth - 6.dp - thumbWidth
    val thumbX = 3.dp + (maxTravel * progress.coerceIn(0f, 1f))

    val offTrack = if (colors.isDark) Color(0x33FFFFFF) else Color(0x1F000000)
    val trackStart by animateColorAsState(
        targetValue = if (checked) colors.accentTop else offTrack,
        animationSpec = tween(durationMillis = if (reduceMotion) 90 else 210),
        label = "liquidSwitchStart"
    )
    val trackEnd by animateColorAsState(
        targetValue = if (checked) colors.accentBottom else offTrack,
        animationSpec = tween(durationMillis = if (reduceMotion) 90 else 210),
        label = "liquidSwitchEnd"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .velaPressScale(interactionSource = interaction, enabled = enabled, pressedScale = 0.94f, pressedAlpha = 0.92f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
            )
            .semantics { stateDescription = if (checked) "On" else "Off" }
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Box(
            modifier = Modifier
                .size(width = trackWidth, height = trackHeight)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(trackStart, trackEnd)))
                .border(
                    width = 0.75.dp,
                    color = if (checked) Color(0x55FFFFFF) else colors.glassRimStart.copy(alpha = if (colors.isDark) 0.25f else 0.7f),
                    shape = CircleShape
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = thumbX)
                    .size(width = thumbWidth, height = thumbHeight)
                    .graphicsLayer {
                        scaleY = 1f - (0.07f * midStretch)
                    }
                    .shadow(
                        elevation = if (Vela.capabilities.lowEndDevice) 2.dp else 5.dp,
                        shape = CircleShape,
                        ambientColor = Color(0x33000000),
                        spotColor = Color(0x33000000)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFFFFFF), Color(0xFFF0F4FC))
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White, colors.accentSoft.copy(alpha = 0.5f * midStretch + 0.1f))
                        ),
                        shape = CircleShape
                    )
            )
        }
    }
}

/**
 * Custom Liquid Glass slider with spring-growing floating glossy thumb.
 */
@Composable
fun LiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier
) {
    val colors = Vela.colors
    val reduceMotion = Vela.capabilities.reduceMotion
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging && !reduceMotion) 1.22f else 1f,
        animationSpec = VelaMotion.floatOrReduced(reduceMotion, dampingRatio = 0.65f, stiffness = 500f),
        label = "liquidSliderThumbScale"
    )

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    BoxWithConstraints(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + span * frac)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + span * frac)
                    }
                )
            }
    ) {
        val thumbSize = 24.dp
        val trackHeight = 6.dp
        val usableWidth = (maxWidth - thumbSize).coerceAtLeast(1.dp)
        val thumbOffsetX = usableWidth * fraction
        val activeWidth = (thumbOffsetX + thumbSize / 2).coerceAtMost(maxWidth)

        // Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(if (colors.isDark) Color(0x28FFFFFF) else Color(0x18000000))
                .border(0.5.dp, colors.hairline, CircleShape)
        )
        // Active optical fill
        Box(
            modifier = Modifier
                .width(activeWidth)
                .height(trackHeight)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(colors.accentTop, colors.accent)))
        )
        // Glossy floating thumb
        Box(
            modifier = Modifier
                .offset { IntOffset(with(density) { thumbOffsetX.roundToPx() }, 0) }
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(
                    elevation = if (Vela.capabilities.lowEndDevice) 3.dp else 7.dp,
                    shape = CircleShape,
                    ambientColor = colors.accent.copy(alpha = 0.25f),
                    spotColor = Color(0x40000000)
                )
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF2F5FA))))
                .border(0.9.dp, colors.glassRimStart, CircleShape)
        )
    }
}

/**
 * Glossy rounded capsule progress bar replacing flat LinearProgressIndicator.
 */
@Composable
fun LiquidProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp
) {
    val colors = Vela.colors
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = VelaMotion.floatOrReduced(Vela.capabilities.reduceMotion, dampingRatio = 0.9f, stiffness = 260f),
        label = "liquidProgress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(if (colors.isDark) Color(0x22FFFFFF) else Color(0x14000000))
    ) {
        if (animated > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(colors.accentTop, colors.accent)))
            )
        }
    }
}

/**
 * Primary or secondary Liquid Glass capsule button with spring press-scale and haptics.
 */
@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    destructive: Boolean = false,
    testTag: String = ""
) {
    val colors = Vela.colors
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val tone = when {
        primary && !destructive -> GlassTone.ACCENT
        else -> GlassTone.CHROME
    }
    val textColor = when {
        !enabled -> colors.inkSecondary.copy(alpha = 0.45f)
        destructive -> if (primary) colors.destructive else colors.destructive
        primary -> Color.White
        else -> colors.ink
    }
    val rim = when {
        destructive && primary -> colors.destructive.copy(alpha = 0.7f)
        else -> null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .velaPressScale(interactionSource = interaction, enabled = enabled, pressedScale = 0.94f)
            .liquidGlass(
                tone = tone,
                shape = CircleShape,
                elevation = if (primary) 8.dp else 4.dp,
                borderWidth = 0.9.dp,
                accentRim = rim
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 20.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1
        )
    }
}

/**
 * Clean Liquid Glass capsule input field used inside dialogs and popups.
 */
@Composable
fun LiquidGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = Vela.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .liquidGlass(
                tone = GlassTone.CARD,
                shape = RoundedCornerShape(16.dp),
                elevation = 3.dp,
                borderWidth = 0.85.dp
            )
            .padding(horizontal = 14.dp)
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Floating iOS-inspired Liquid Glass modal dialog replacing standard Material AlertDialog.
 */
@Composable
fun LiquidGlassDialog(
    title: String,
    onDismiss: () -> Unit,
    icon: ImageVector? = null,
    iconTint: Color = Vela.colors.accent,
    actions: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = Vela.colors
    val reduceMotion = Vela.capabilities.reduceMotion
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = if (reduceMotion) {
                    fadeIn(tween(VelaMotion.REDUCED_DURATION_MS))
                } else {
                    fadeIn(tween(170)) + scaleIn(
                        initialScale = 0.90f,
                        animationSpec = VelaMotion.liquidSpring()
                    )
                },
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.94f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                        .liquidGlass(
                            tone = GlassTone.SHEET,
                            shape = RoundedCornerShape(28.dp),
                            elevation = 22.dp,
                            borderWidth = 1.1.dp
                        )
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    if (icon != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(iconTint.copy(alpha = 0.14f))
                        ) {
                            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                        color = colors.ink
                    )
                    Spacer(Modifier.height(10.dp))
                    content()
                    Spacer(Modifier.height(18.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        actions()
                    }
                }
            }
        }
    }
}

/**
 * Floating iOS-inspired Liquid Glass popup menu replacing standard Material DropdownMenu.
 */
@Composable
fun LiquidGlassMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return
    val reduceMotion = Vela.capabilities.reduceMotion
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) { shown = expanded }

    Popup(
        alignment = Alignment.TopEnd,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visible = shown,
            enter = if (reduceMotion) {
                fadeIn(tween(VelaMotion.REDUCED_DURATION_MS))
            } else {
                fadeIn(tween(140)) + scaleIn(
                    initialScale = 0.86f,
                    transformOrigin = TransformOrigin(0.9f, 0.05f),
                    animationSpec = VelaMotion.snappySpring()
                )
            },
            exit = fadeOut(tween(100))
        ) {
            Column(
                modifier = modifier
                    .padding(top = 6.dp)
                    .widthIn(min = 180.dp, max = 240.dp)
                    .liquidGlass(
                        tone = GlassTone.SHEET,
                        shape = RoundedCornerShape(20.dp),
                        elevation = 16.dp,
                        borderWidth = 1.dp
                    )
                    .padding(vertical = 4.dp),
                content = content
            )
        }
    }
}

@Composable
fun LiquidGlassMenuItem(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    destructive: Boolean = false
) {
    val colors = Vela.colors
    val tint = if (destructive) colors.destructive else colors.ink
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .velaPressScale(interactionSource = interaction, pressedScale = 0.96f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 16.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Floating Liquid Glass toast/snackbar pill replacing flat Material Snackbar.
 */
@Composable
fun LiquidGlassToast(
    data: SnackbarData,
    modifier: Modifier = Modifier
) {
    val colors = Vela.colors
    val actionLabel = data.visuals.actionLabel
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .liquidGlass(
                tone = GlassTone.SHEET,
                shape = CircleShape,
                elevation = 16.dp,
                borderWidth = 1.dp
            )
            .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Text(
            text = data.visuals.message,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(vertical = 8.dp)
        )
        if (!actionLabel.isNullOrBlank()) {
            Spacer(Modifier.width(10.dp))
            val interaction = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(40.dp)
                    .minimumInteractiveComponentSize()
                    .velaPressScale(interaction, pressedScale = 0.92f)
                    .liquidGlass(tone = GlassTone.ACCENT, shape = CircleShape, elevation = 4.dp, borderWidth = 0.8.dp)
                    .clickable(interactionSource = interaction, indication = null) { data.performAction() }
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
        }
    }
}
