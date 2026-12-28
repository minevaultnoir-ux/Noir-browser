package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Safari-inspired frosted translucent surface tokens.
 * Falls back cleanly to plain translucent fills on low-RAM devices.
 */
enum class NoirGlassTier {
    BAR,
    CARD,
    OVERLAY,
    ACCENT,
    PRIVATE,
    DANGER
}

@Immutable
data class NoirGlassTokens(
    val fillBrush: Brush,
    val plainFill: Color,
    val rimBrush: Brush,
    val sheenColor: Color,
    val ambientShadow: Color,
    val spotShadow: Color,
    val elevation: Dp,
    val borderWidth: Dp
)

@Composable
fun rememberNoirGlassTokens(tier: NoirGlassTier): NoirGlassTokens {
    val colors = PothTheme.colors
    return remember(colors.isDark, tier) {
        when (tier) {
            NoirGlassTier.BAR -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xEB262629), Color(0xE01C1C1E))),
                    plainFill = Color(0xE81C1C1E),
                    rimBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), colors.border.copy(alpha = 0.60f))),
                    sheenColor = Color.White.copy(alpha = 0.06f),
                    ambientShadow = Color.Black.copy(alpha = 0.55f),
                    spotShadow = Color.Black.copy(alpha = 0.35f),
                    elevation = 10.dp,
                    borderWidth = 0.8.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xEBFFFFFF), Color(0xE0F2F2F7))),
                    plainFill = Color(0xEAFFFFFF),
                    rimBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.96f), colors.border.copy(alpha = 0.72f))),
                    sheenColor = Color.White.copy(alpha = 0.50f),
                    ambientShadow = Color.Black.copy(alpha = 0.14f),
                    spotShadow = Color.Black.copy(alpha = 0.08f),
                    elevation = 10.dp,
                    borderWidth = 0.8.dp
                )
            }

            NoirGlassTier.CARD -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xF51E1E20), Color(0xF01C1C1E))),
                    plainFill = Color(0xFF1C1C1E),
                    rimBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), colors.border.copy(alpha = 0.45f))),
                    sheenColor = Color.White.copy(alpha = 0.03f),
                    ambientShadow = Color.Black.copy(alpha = 0.35f),
                    spotShadow = Color.Black.copy(alpha = 0.22f),
                    elevation = 3.dp,
                    borderWidth = 0.7.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xFCFFFFFF), Color(0xF8F9F9FB))),
                    plainFill = Color(0xFFFFFFFF),
                    rimBrush = Brush.verticalGradient(listOf(Color.White, colors.border.copy(alpha = 0.65f))),
                    sheenColor = Color.White.copy(alpha = 0.40f),
                    ambientShadow = Color.Black.copy(alpha = 0.06f),
                    spotShadow = Color.Black.copy(alpha = 0.04f),
                    elevation = 2.dp,
                    borderWidth = 0.7.dp
                )
            }

            NoirGlassTier.OVERLAY -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xF5222225), Color(0xF51C1C1E))),
                    plainFill = Color(0xF71C1C1E),
                    rimBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), colors.border.copy(alpha = 0.50f))),
                    sheenColor = Color.White.copy(alpha = 0.05f),
                    ambientShadow = Color.Black.copy(alpha = 0.60f),
                    spotShadow = Color.Black.copy(alpha = 0.35f),
                    elevation = 16.dp,
                    borderWidth = 0.8.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xF8FFFFFF), Color(0xF5F2F2F7))),
                    plainFill = Color(0xF8F2F2F7),
                    rimBrush = Brush.verticalGradient(listOf(Color.White, colors.border.copy(alpha = 0.68f))),
                    sheenColor = Color.White.copy(alpha = 0.58f),
                    ambientShadow = Color.Black.copy(alpha = 0.16f),
                    spotShadow = Color.Black.copy(alpha = 0.10f),
                    elevation = 14.dp,
                    borderWidth = 0.8.dp
                )
            }

            NoirGlassTier.ACCENT -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(colors.accent.copy(alpha = 0.28f), colors.accent.copy(alpha = 0.18f))),
                    plainFill = colors.accent.copy(alpha = 0.22f),
                    rimBrush = Brush.verticalGradient(listOf(colors.accent.copy(alpha = 0.55f), colors.accent.copy(alpha = 0.22f))),
                    sheenColor = Color.White.copy(alpha = 0.06f),
                    ambientShadow = colors.accent.copy(alpha = 0.18f),
                    spotShadow = colors.accent.copy(alpha = 0.14f),
                    elevation = 4.dp,
                    borderWidth = 0.8.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xFFEAF3FF), colors.accentSoft)),
                    plainFill = colors.accentSoft,
                    rimBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.90f), colors.accent.copy(alpha = 0.35f))),
                    sheenColor = Color.White.copy(alpha = 0.45f),
                    ambientShadow = colors.accent.copy(alpha = 0.12f),
                    spotShadow = colors.accent.copy(alpha = 0.10f),
                    elevation = 4.dp,
                    borderWidth = 0.8.dp
                )
            }

            NoirGlassTier.PRIVATE -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xF02C2C30), Color(0xEC1C1C20))),
                    plainFill = Color(0xF01F1F24),
                    rimBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), colors.border)),
                    sheenColor = Color.White.copy(alpha = 0.05f),
                    ambientShadow = Color.Black.copy(alpha = 0.45f),
                    spotShadow = Color.Black.copy(alpha = 0.25f),
                    elevation = 8.dp,
                    borderWidth = 0.8.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xF0E8E8EE), Color(0xE8DCDCE4))),
                    plainFill = Color(0xECECECF2),
                    rimBrush = Brush.verticalGradient(listOf(Color.White, colors.border)),
                    sheenColor = Color.White.copy(alpha = 0.40f),
                    ambientShadow = Color.Black.copy(alpha = 0.12f),
                    spotShadow = Color.Black.copy(alpha = 0.08f),
                    elevation = 6.dp,
                    borderWidth = 0.8.dp
                )
            }

            NoirGlassTier.DANGER -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(colors.danger.copy(alpha = 0.24f), colors.danger.copy(alpha = 0.14f))),
                    plainFill = colors.dangerSoft,
                    rimBrush = Brush.verticalGradient(listOf(colors.danger.copy(alpha = 0.45f), colors.danger.copy(alpha = 0.18f))),
                    sheenColor = Color.White.copy(alpha = 0.04f),
                    ambientShadow = colors.danger.copy(alpha = 0.14f),
                    spotShadow = Color.Black.copy(alpha = 0.18f),
                    elevation = 2.dp,
                    borderWidth = 0.8.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(listOf(Color(0xFFFFF2F1), colors.dangerSoft)),
                    plainFill = colors.dangerSoft,
                    rimBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), colors.danger.copy(alpha = 0.30f))),
                    sheenColor = Color.White.copy(alpha = 0.40f),
                    ambientShadow = colors.danger.copy(alpha = 0.08f),
                    spotShadow = Color.Black.copy(alpha = 0.04f),
                    elevation = 2.dp,
                    borderWidth = 0.8.dp
                )
            }
        }
    }
}

@Composable
fun Modifier.noirGlassSurface(
    tier: NoirGlassTier = NoirGlassTier.CARD,
    shape: Shape = RoundedCornerShape(999.dp),
    borderOverride: Color? = null,
    elevationOverride: Dp? = null
): Modifier {
    val tokens = rememberNoirGlassTokens(tier)
    val reducedEffects = LocalReducedEffects.current
    val elev = if (reducedEffects) 0.dp else (elevationOverride ?: tokens.elevation)
    val rimModifier = if (borderOverride != null) {
        Modifier.border(width = 1.5.dp, color = borderOverride, shape = shape)
    } else {
        Modifier.border(width = tokens.borderWidth, brush = tokens.rimBrush, shape = shape)
    }
    return if (reducedEffects) {
        this
            .clip(shape)
            .background(tokens.plainFill)
            .then(rimModifier)
    } else {
        this
            .shadow(
                elevation = elev,
                shape = shape,
                ambientColor = tokens.ambientShadow,
                spotColor = tokens.spotShadow
            )
            .clip(shape)
            .background(tokens.fillBrush)
            .drawWithCache {
                val sheenBrush = Brush.linearGradient(
                    colors = listOf(tokens.sheenColor, Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.65f, size.height * 0.65f)
                )
                onDrawBehind { drawRect(brush = sheenBrush) }
            }
            .then(rimModifier)
    }
}

@Composable
fun NoirGlassPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    shape: Shape = RoundedCornerShape(999.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    testTag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val colors = PothTheme.colors
    val haptic = LocalHapticFeedback.current
    val base = containerColor ?: colors.accent
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "primary_btn_scale"
    )
    val fillColor = if (enabled) base else base.copy(alpha = 0.42f)
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fillColor)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(contentPadding)
            .then(tagMod)
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun NoirGlassCapsule(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tier: NoirGlassTier = NoirGlassTier.CARD,
    shape: Shape = RoundedCornerShape(999.dp),
    borderOverride: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
    enabled: Boolean = true,
    testTag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "capsule_scale"
    )
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .noirGlassSurface(tier = tier, shape = shape, borderOverride = borderOverride)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(contentPadding)
            .then(tagMod),
        content = content
    )
}

@Composable
fun NoirGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tier: NoirGlassTier = NoirGlassTier.CARD,
    tint: Color? = null,
    enabled: Boolean = true,
    visualSize: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    testTag: String? = null
) {
    val colors = PothTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
        label = "icon_btn_scale"
    )
    val resolvedTint by animateColorAsState(
        targetValue = when {
            !enabled -> colors.textSecondary.copy(alpha = 0.35f)
            tint != null -> tint
            else -> colors.textPrimary
        },
        animationSpec = tween(160),
        label = "icon_btn_tint"
    )
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .then(tagMod)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(visualSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .noirGlassSurface(tier = tier, shape = CircleShape, elevationOverride = 3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = resolvedTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun NoirGlassSheetContainer(
    modifier: Modifier = Modifier,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PothTheme.colors
    val sheetShape = RoundedCornerShape(28.dp)
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = sheetShape)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .padding(bottom = 8.dp)
                .then(tagMod)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (colors.isDark) Color.White.copy(alpha = 0.28f)
                            else colors.textSecondary.copy(alpha = 0.30f)
                        )
                )
            }
            content()
        }
    }
}

@Composable
fun NoirGlassDialogContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(28.dp))
            .padding(20.dp),
        content = content
    )
}

@Composable
fun NoirGlassGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .noirGlassSurface(
                tier = NoirGlassTier.CARD,
                shape = RoundedCornerShape(16.dp),
                elevationOverride = 1.dp
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        content = content
    )
}

@Composable
fun NoirGlassDivider(modifier: Modifier = Modifier) {
    val colors = PothTheme.colors
    HorizontalDivider(
        color = if (colors.isDark) Color.White.copy(alpha = 0.10f) else colors.border.copy(alpha = 0.65f),
        thickness = 0.6.dp,
        modifier = modifier.padding(horizontal = 12.dp)
    )
}

@Composable
fun NoirGlassSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp
        ),
        color = colors.textSecondary,
        modifier = modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp)
    )
}
