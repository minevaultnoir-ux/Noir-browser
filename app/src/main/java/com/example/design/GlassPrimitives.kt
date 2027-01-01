package com.example.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R

enum class GlassTone {
    CHROME,
    CARD,
    SHEET,
    ACCENT,
    PRIVATE
}

/**
 * Classic iOS 27 Liquid Glass surface:
 * - Soft directional shadow
 * - Multi-stop vertical optical refraction gradient
 * - Whisper-thin inner top specular highlight
 * - Diagonal jewel-like rim bevel stroke
 *
 * Uses pure Compose Canvas/Brush rendering (zero RenderEffect stalls) for locked 120Hz fluidity.
 */
@Composable
fun Modifier.liquidGlass(
    tone: GlassTone = GlassTone.CHROME,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 10.dp,
    borderWidth: Dp = 1.dp,
    accentRim: Color? = null,
    sheenShift: Float = 0f
): Modifier {
    val c = Vela.colors
    val capabilities = Vela.capabilities
    val colorSpec = tween<Color>(durationMillis = if (capabilities.reduceMotion) VelaMotion.REDUCED_DURATION_MS else 260)

    val (rawTop, rawBottom, rawRimStart, rawRimMid, rawRimEnd, rawSpec) = when (tone) {
        GlassTone.CHROME -> GlassSpec(c.glassTop, c.glassBottom, c.glassRimStart, c.glassRimMid, c.glassRimEnd, c.glassInnerSpec)
        GlassTone.CARD -> GlassSpec(c.cardGlassTop, c.cardGlassBottom, c.glassRimStart, c.glassRimMid, c.glassRimEnd, c.glassInnerSpec.copy(alpha = c.glassInnerSpec.alpha * 0.7f))
        GlassTone.SHEET -> GlassSpec(c.sheetGlassTop, c.sheetGlassBottom, c.glassRimStart, c.glassRimMid, c.glassRimEnd, c.glassInnerSpec)
        GlassTone.ACCENT -> GlassSpec(c.accentTop, c.accentBottom, Color(0xCCFFFFFF), Color(0x44FFFFFF), Color(0x22003080), Color(0x70FFFFFF))
        GlassTone.PRIVATE -> GlassSpec(c.privateGlassTop, c.privateGlassBottom, c.privateRimStart, c.glassRimMid, c.glassRimEnd, c.glassInnerSpec)
    }

    val topColor by animateColorAsState(rawTop, colorSpec, label = "glassTop")
    val bottomColor by animateColorAsState(rawBottom, colorSpec, label = "glassBottom")
    val rimStart by animateColorAsState(rawRimStart, colorSpec, label = "glassRimStart")
    val rimMid by animateColorAsState(rawRimMid, colorSpec, label = "glassRimMid")
    val rimEnd by animateColorAsState(rawRimEnd, colorSpec, label = "glassRimEnd")
    val specColor by animateColorAsState(rawSpec, colorSpec, label = "glassSpec")

    val effectiveRim = if (accentRim != null) {
        Brush.linearGradient(
            colors = listOf(accentRim.copy(alpha = 0.85f), rimStart.copy(alpha = 0.65f), accentRim.copy(alpha = 0.45f)),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(rimStart, rimMid, rimEnd),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    val effectiveElevation = if (capabilities.lowEndDevice) (elevation * 0.4f).coerceAtMost(4.dp) else elevation
    val ambient = if (c.isDark) Color(0x66000000) else Color(0x220A2044)
    val spot = if (tone == GlassTone.ACCENT) c.accent.copy(alpha = 0.35f) else if (c.isDark) Color(0x88000000) else Color(0x1F0A2044)
    val drawSheen = !capabilities.lowEndDevice

    return this
        .shadow(elevation = effectiveElevation, shape = shape, clip = false, ambientColor = ambient, spotColor = spot)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
        .then(
            if (drawSheen) {
                Modifier.drawWithContent {
                    drawContent()
                    // Subtle inner top specular reflection sheen
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(specColor.copy(alpha = specColor.alpha * 0.42f), Color.Transparent),
                            startY = 0f,
                            endY = (size.height * 0.36f).coerceAtMost(28.dp.toPx())
                        )
                    )
                    // Dynamic gliding specular reflection responding to drag/tilt/mode
                    if (kotlin.math.abs(sheenShift) > 0.01f && !capabilities.reduceMotion) {
                        val centerX = size.width * (0.5f + sheenShift.coerceIn(-1f, 1f) * 0.45f)
                        val bandWidth = (size.width * 0.42f).coerceAtLeast(48f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    specColor.copy(alpha = specColor.alpha * 0.55f),
                                    Color.Transparent
                                ),
                                startX = centerX - bandWidth / 2f,
                                endX = centerX + bandWidth / 2f
                            )
                        )
                    }
                }
            } else {
                Modifier
            }
        )
        .border(width = borderWidth, brush = effectiveRim, shape = shape)
}

private data class GlassSpec(
    val top: Color,
    val bottom: Color,
    val rimStart: Color,
    val rimMid: Color,
    val rimEnd: Color,
    val innerSpec: Color
)

/**
 * Compatibility helper routed to the upgraded iOS 27 Liquid Glass renderer.
 */
@Composable
fun Modifier.velaGlassSurface(
    fill: Color,
    border: Color,
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 6.dp
): Modifier {
    val c = Vela.colors
    val tone = when {
        fill == c.accent || fill == c.privateAccent -> GlassTone.ACCENT
        fill == c.privateGlass -> GlassTone.PRIVATE
        fill == c.card -> GlassTone.CARD
        else -> GlassTone.CHROME
    }
    return this.liquidGlass(tone = tone, shape = shape, elevation = elevation)
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrivate: Boolean = false,
    tint: Color? = null,
    testTag: String = ""
) {
    val colors = Vela.colors
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val accent = if (isPrivate) colors.privateAccent else colors.accent

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .velaPressScale(interactionSource = interaction, pressedScale = 0.90f, pressedAlpha = 0.85f)
            .liquidGlass(
                tone = if (isPrivate) GlassTone.PRIVATE else GlassTone.CHROME,
                shape = CircleShape,
                elevation = 8.dp
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        val reduceMotion = Vela.capabilities.reduceMotion
        AnimatedContent(
            targetState = icon,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(VelaMotion.REDUCED_DURATION_MS)) togetherWith fadeOut(tween(VelaMotion.REDUCED_DURATION_MS))
                } else {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.65f, animationSpec = VelaMotion.bouncySpring())) togetherWith
                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.65f))
                }
            },
            label = "glassIconMorph"
        ) { targetIcon ->
            Icon(
                imageVector = targetIcon,
                contentDescription = contentDescription,
                tint = tint ?: accent,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
fun SheetSurface(
    testTag: String = "",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .liquidGlass(
                tone = GlassTone.SHEET,
                shape = RoundedCornerShape(32.dp),
                elevation = 22.dp,
                borderWidth = 1.1.dp
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .navigationBarsPadding()
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        content = content
    )
}

@Composable
fun SheetHandle() {
    val colors = Vela.colors
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.5.dp)
                .clip(CircleShape)
                .background(colors.inkSecondary.copy(alpha = if (colors.isDark) 0.48f else 0.30f))
        )
    }
}

@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    elevation: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(
                tone = GlassTone.CARD,
                shape = RoundedCornerShape(22.dp),
                elevation = elevation,
                borderWidth = 0.85.dp
            ),
        content = content
    )
}

/**
 * Sliding iOS Liquid Glass segmented control with a spring-driven floating pill thumb.
 */
@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTags: List<String> = emptyList()
) {
    if (options.isEmpty()) return
    val colors = Vela.colors
    val reduceMotion = Vela.capabilities.reduceMotion
    val haptics = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(if (colors.isDark) Color(0x1EFFFFFF) else Color(0x14000000))
            .border(
                width = 0.65.dp,
                color = colors.glassRimStart.copy(alpha = if (colors.isDark) 0.25f else 0.7f),
                shape = CircleShape
            )
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size
        val thumbPos by animateFloatAsState(
            targetValue = safeIndex.toFloat(),
            animationSpec = VelaMotion.floatOrReduced(reduceMotion, dampingRatio = 0.72f, stiffness = 360f),
            label = "segmentThumbPos"
        )
        // Volume-preserving liquid morph stretch peaking mid-travel between tabs
        val fractional = kotlin.math.abs(thumbPos - safeIndex.toFloat())
        val midMorph = if (reduceMotion) 0f else (fractional * 2f).coerceIn(0f, 1f)
        val thumbScaleX = 1f + (0.09f * midMorph)
        val thumbScaleY = 1f - (0.06f * midMorph)
        val thumbOffset = segmentWidth * thumbPos

        // Floating liquid accent thumb sliding smoothly behind the labels
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = thumbScaleX
                    scaleY = thumbScaleY
                }
                .liquidGlass(
                    tone = GlassTone.ACCENT,
                    shape = CircleShape,
                    elevation = 5.dp,
                    borderWidth = 0.8.dp,
                    sheenShift = (thumbPos - safeIndex.toFloat()).coerceIn(-1f, 1f)
                )
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) Color.White else colors.ink,
                    animationSpec = tween(durationMillis = if (reduceMotion) 80 else 180),
                    label = "segmentLabelColor"
                )
                val tag = testTags.getOrNull(idx).orEmpty()
                val interaction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .velaPressScale(interactionSource = interaction, pressedScale = 0.96f, pressedAlpha = 0.85f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (idx != safeIndex) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(idx)
                            }
                        )
                        .let { if (tag.isNotEmpty()) it.testTag(tag) else it }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    val colors = Vela.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun VelaDivider(startPadding: Dp = 16.dp) {
    HorizontalDivider(
        color = Vela.colors.hairline,
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = startPadding)
    )
}

@Composable
fun SheetSpacer(height: Dp = 12.dp) = Spacer(Modifier.height(height))

@Composable
fun VelaLogoMark(
    size: Dp = 44.dp,
    cornerRadius: Dp = size * 0.25f,
    modifier: Modifier = Modifier
) {
    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.vela_logo) else null
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color(0x33007AFF),
                spotColor = Color(0x335856D6)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White)
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White, Color(0x66007AFF), Color(0x558A5CFF))
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
    ) {
        AsyncImage(
            model = R.drawable.vela_logo,
            contentDescription = stringResource(R.string.app_name),
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }
}
