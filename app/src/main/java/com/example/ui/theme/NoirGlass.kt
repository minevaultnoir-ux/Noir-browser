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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Unified NOIR Liquid Glass Design System.
 *
 * Uses cached GPU gradients, directional optical specular rims, subtle diagonal
 * inner light reflections, and calibrated emerald-tinted ambient shadows to
 * achieve crisp 60+ FPS iOS-inspired liquid glass aesthetics without expensive
 * live RenderEffect blurs over WebViews.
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
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xF52A323B), Color(0xEC1E242B))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.20f), colors.border.copy(alpha = 0.55f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.06f),
                    ambientShadow = Color.Black.copy(alpha = 0.48f),
                    spotShadow = colors.accent.copy(alpha = 0.18f),
                    elevation = 10.dp,
                    borderWidth = 1.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xFAFFFFFF), Color(0xF2EFF4F2))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.96f), colors.border.copy(alpha = 0.85f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.55f),
                    ambientShadow = Color(0xFF0A241C).copy(alpha = 0.14f),
                    spotShadow = colors.accent.copy(alpha = 0.12f),
                    elevation = 10.dp,
                    borderWidth = 1.dp
                )
            }

            NoirGlassTier.CARD -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xEB232A32), Color(0xE01B2026))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.14f), colors.border.copy(alpha = 0.48f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.04f),
                    ambientShadow = Color.Black.copy(alpha = 0.34f),
                    spotShadow = Color.Black.copy(alpha = 0.22f),
                    elevation = 5.dp,
                    borderWidth = 1.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xFAFFFFFF), Color(0xF5F2F6F4))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.94f), colors.border.copy(alpha = 0.80f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.45f),
                    ambientShadow = Color(0xFF0E231D).copy(alpha = 0.08f),
                    spotShadow = Color(0xFF0B7A5B).copy(alpha = 0.06f),
                    elevation = 4.dp,
                    borderWidth = 1.dp
                )
            }

            NoirGlassTier.OVERLAY -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xF7242B33), Color(0xF5181D23))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.20f), colors.border.copy(alpha = 0.50f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.06f),
                    ambientShadow = Color.Black.copy(alpha = 0.58f),
                    spotShadow = colors.accent.copy(alpha = 0.18f),
                    elevation = 16.dp,
                    borderWidth = 1.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xFCFFFFFF), Color(0xF7F2F6F5))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(Color.White, colors.border.copy(alpha = 0.78f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.65f),
                    ambientShadow = Color(0xFF092119).copy(alpha = 0.18f),
                    spotShadow = colors.accent.copy(alpha = 0.12f),
                    elevation = 16.dp,
                    borderWidth = 1.dp
                )
            }

            NoirGlassTier.ACCENT -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(colors.accent.copy(alpha = 0.28f), colors.accent.copy(alpha = 0.14f))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(colors.accent.copy(alpha = 0.48f), colors.accent.copy(alpha = 0.18f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.08f),
                    ambientShadow = colors.accent.copy(alpha = 0.22f),
                    spotShadow = colors.accent.copy(alpha = 0.18f),
                    elevation = 6.dp,
                    borderWidth = 1.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xFFF0FAF6), colors.accentSoft)
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.90f), colors.accent.copy(alpha = 0.34f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.60f),
                    ambientShadow = colors.accent.copy(alpha = 0.16f),
                    spotShadow = colors.accent.copy(alpha = 0.12f),
                    elevation = 6.dp,
                    borderWidth = 1.dp
                )
            }

            NoirGlassTier.PRIVATE -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xF5302742), Color(0xEC221C2E))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(colors.privateInk.copy(alpha = 0.34f), colors.privateInk.copy(alpha = 0.14f))
                    ),
                    sheenColor = colors.privateInk.copy(alpha = 0.08f),
                    ambientShadow = Color.Black.copy(alpha = 0.44f),
                    spotShadow = colors.privateInk.copy(alpha = 0.18f),
                    elevation = 8.dp,
                    borderWidth = 1.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xFAF8F5FC), Color(0xF2EFEAF8))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(Color.White, colors.privateInk.copy(alpha = 0.28f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.55f),
                    ambientShadow = colors.privateInk.copy(alpha = 0.12f),
                    spotShadow = colors.privateInk.copy(alpha = 0.10f),
                    elevation = 7.dp,
                    borderWidth = 1.dp
                )
            }

            NoirGlassTier.DANGER -> if (colors.isDark) {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(colors.danger.copy(alpha = 0.24f), colors.danger.copy(alpha = 0.12f))
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(colors.danger.copy(alpha = 0.40f), colors.danger.copy(alpha = 0.16f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.05f),
                    ambientShadow = colors.danger.copy(alpha = 0.16f),
                    spotShadow = Color.Black.copy(alpha = 0.22f),
                    elevation = 3.dp,
                    borderWidth = 0.9.dp
                )
            } else {
                NoirGlassTokens(
                    fillBrush = Brush.verticalGradient(
                        listOf(Color(0xFFFFF5F5), colors.dangerSoft)
                    ),
                    rimBrush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.90f), colors.danger.copy(alpha = 0.28f))
                    ),
                    sheenColor = Color.White.copy(alpha = 0.55f),
                    ambientShadow = colors.danger.copy(alpha = 0.10f),
                    spotShadow = Color.Black.copy(alpha = 0.04f),
                    elevation = 2.dp,
                    borderWidth = 0.9.dp
                )
            }
        }
    }
}

/**
 * Applies NOIR's layered optical glass surface (soft shadow + clipped frosted fill +
 * subtle diagonal top sheen + specular hairline rim).
 */
@Composable
fun Modifier.noirGlassSurface(
    tier: NoirGlassTier = NoirGlassTier.CARD,
    shape: Shape = RoundedCornerShape(999.dp),
    borderOverride: Color? = null,
    elevationOverride: Dp? = null
): Modifier {
    val tokens = rememberNoirGlassTokens(tier)
    val elev = elevationOverride ?: tokens.elevation
    val rimModifier = if (borderOverride != null) {
        Modifier.border(width = 1.25.dp, color = borderOverride, shape = shape)
    } else {
        Modifier.border(width = tokens.borderWidth, brush = tokens.rimBrush, shape = shape)
    }
    return this
        .shadow(
            elevation = elev,
            shape = shape,
            ambientColor = tokens.ambientShadow,
            spotColor = tokens.spotShadow
        )
        .clip(shape)
        .background(tokens.fillBrush)
        .drawWithCache {
            // Cache upper-left specular reflection brush so 120Hz scrolling allocates zero shaders per frame
            val sheenBrush = Brush.linearGradient(
                colors = listOf(tokens.sheenColor, Color.Transparent),
                start = Offset.Zero,
                end = Offset(size.width * 0.65f, size.height * 0.65f)
            )
            onDrawBehind {
                drawRect(brush = sheenBrush)
            }
        }
        .then(rimModifier)
}

/**
 * Solid luminous emerald NOIR pill button with specular rim and spring press physics.
 */
@Composable
fun NoirGlassPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    shape: Shape = RoundedCornerShape(999.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    testTag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val colors = PothTheme.colors
    val base = containerColor ?: colors.accent
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "glass_primary_btn_scale"
    )
    val fillBrush = remember(base, enabled) {
        if (!enabled) {
            Brush.verticalGradient(listOf(base.copy(alpha = 0.45f), base.copy(alpha = 0.40f)))
        } else {
            Brush.verticalGradient(listOf(base.copy(alpha = 0.96f), base))
        }
    }
    val rimBrush = remember(base) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.12f)))
    }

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
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = shape,
                ambientColor = base.copy(alpha = 0.30f),
                spotColor = base.copy(alpha = 0.24f)
            )
            .clip(shape)
            .background(fillBrush)
            .drawWithCache {
                val topSheen = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.55f
                )
                onDrawBehind {
                    drawRect(brush = topSheen)
                }
            }
            .border(width = 0.9.dp, brush = rimBrush, shape = shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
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

/**
 * Clickable frosted glass capsule chip/action button with spring press physics.
 */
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "glass_capsule_scale"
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
                onClick = onClick
            )
            .padding(contentPadding)
            .then(tagMod),
        content = content
    )
}

/**
 * Circular 48.dp minimum-target glass icon button for toolbars, sheets, and media controls.
 */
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
    iconSize: Dp = 20.dp,
    testTag: String? = null
) {
    val colors = PothTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "glass_icon_btn_scale"
    )
    val resolvedTint by animateColorAsState(
        targetValue = when {
            !enabled -> colors.textSecondary.copy(alpha = 0.35f)
            tint != null -> tint
            else -> colors.textPrimary
        },
        animationSpec = tween(160),
        label = "glass_icon_btn_tint"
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
                onClick = onClick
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
                .noirGlassSurface(tier = tier, shape = CircleShape, elevationOverride = 4.dp)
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

/**
 * Floating translucent glass container used inside ModalBottomSheet (containerColor = Transparent)
 * so every sheet shares the exact same NOIR optical glass membrane, handle, and elevation.
 */
@Composable
fun NoirGlassSheetContainer(
    modifier: Modifier = Modifier,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PothTheme.colors
    val sheetShape = RoundedCornerShape(30.dp)
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = sheetShape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .padding(bottom = 8.dp)
                .then(tagMod)
        ) {
            // Optical glass drag handle capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (colors.isDark) Color.White.copy(alpha = 0.24f)
                            else colors.textSecondary.copy(alpha = 0.28f)
                        )
                )
            }
            content()
        }
    }
}

/**
 * Floating rounded glass dialog shell used across all in-app confirmation and editor dialogs.
 */
@Composable
fun NoirGlassDialogContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = shape)
            .padding(22.dp),
        content = content
    )
}

/**
 * Subtle section card inside glass sheets/settings for clean visual grouping.
 */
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
                shape = RoundedCornerShape(22.dp),
                elevationOverride = 2.dp
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        content = content
    )
}

/**
 * Optical hairline divider calibrated for frosted glass membranes.
 */
@Composable
fun NoirGlassDivider(modifier: Modifier = Modifier) {
    val colors = PothTheme.colors
    HorizontalDivider(
        color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.border.copy(alpha = 0.62f),
        thickness = 0.8.dp,
        modifier = modifier.padding(horizontal = 10.dp)
    )
}

/**
 * Compact uppercase/semi-bold glass section header label for grouped sheets & menus.
 */
@Composable
fun NoirGlassSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp
        ),
        color = colors.textSecondary,
        modifier = modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 6.dp)
    )
}
