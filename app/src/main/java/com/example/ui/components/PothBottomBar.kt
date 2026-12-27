package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.state.BrowserScreen
import com.example.ui.theme.PothTheme

/**
 * ColorOS flagship-inspired floating frosted-glass capsule navigation bar.
 * Matches the app's system theme colors seamlessly in both Light and Night modes,
 * with a soft optical rim, tinted ambient elevation, and fluid spring-based
 * sliding indicator pill.
 *
 * Sits cleanly in its own bottom inset-aware lane beneath the content area so it
 * NEVER overlaps webpage content or Android gesture navigation bars.
 */
@Composable
fun PothBottomBar(
    visible: Boolean,
    currentScreen: BrowserScreen,
    isMoreOpen: Boolean = false,
    canGoBack: Boolean,
    openTabsCount: Int,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onOpenPages: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val capsuleShape = RoundedCornerShape(999.dp)

    // System-matched frosted glass palette (Light: luminous porcelain glass, Night: smoked glass)
    val capsuleFillBrush = if (colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                colors.surfaceElevated,
                colors.surface
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFCFEFD),
                colors.surface
            )
        )
    }
    val capsuleRimBrush = if (colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                colors.border.copy(alpha = 0.55f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                colors.border.copy(alpha = 0.85f)
            )
        )
    }
    val ambientShadow = if (colors.isDark) {
        Color.Black.copy(alpha = 0.48f)
    } else {
        Color(0xFF0A241C).copy(alpha = 0.16f)
    }
    val spotShadow = if (colors.isDark) {
        colors.accent.copy(alpha = 0.18f)
    } else {
        colors.accent.copy(alpha = 0.14f)
    }

    val activePillBrush = if (colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                colors.accent.copy(alpha = 0.24f),
                colors.accent.copy(alpha = 0.13f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                colors.accentSoft,
                colors.accent.copy(alpha = 0.14f)
            )
        )
    }
    val activePillRimBrush = if (colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                colors.accent.copy(alpha = 0.36f),
                colors.accent.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                colors.accent.copy(alpha = 0.24f),
                colors.accent.copy(alpha = 0.08f)
            )
        )
    }

    val activeTint = colors.accent
    val inactiveTint = colors.textPrimary.copy(alpha = if (colors.isDark) 0.74f else 0.68f)
    val disabledTint = colors.textSecondary.copy(alpha = 0.36f)

    val activeSlot = when {
        isMoreOpen -> 3
        currentScreen == BrowserScreen.HOME -> 1
        currentScreen == BrowserScreen.OPEN_PAGES -> 2
        else -> -1
    }

    val indicatorAlpha by animateFloatAsState(
        targetValue = if (activeSlot >= 0) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "capsule_indicator_alpha"
    )

    // Keep last valid slot so fading out never jumps back to slot 0
    val lastActiveSlot = remember { intArrayOf(1) }
    if (activeSlot >= 0) {
        lastActiveSlot[0] = activeSlot
    }
    val targetSlotIndex = if (activeSlot >= 0) activeSlot else lastActiveSlot[0]

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(animationSpec = tween(180)),
        exit = slideOutVertically(
            targetOffsetY = { it / 2 },
            animationSpec = tween(durationMillis = 160)
        ) + fadeOut(animationSpec = tween(140)),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bg)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .height(64.dp)
                    .shadow(
                        elevation = if (colors.isDark) 12.dp else 10.dp,
                        shape = capsuleShape,
                        ambientColor = ambientShadow,
                        spotColor = spotShadow
                    )
                    .clip(capsuleShape)
                    .background(capsuleFillBrush)
                    .border(width = 1.dp, brush = capsuleRimBrush, shape = capsuleShape)
                    .testTag("bottom_capsule_bar")
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(5.dp)
                ) {
                    val slotWidth = maxWidth / 4f
                    val density = LocalDensity.current
                    val targetOffsetDp = slotWidth * targetSlotIndex.toFloat()
                    val animatedOffsetDp by animateDpAsState(
                        targetValue = targetOffsetDp,
                        animationSpec = spring(
                            dampingRatio = 0.76f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "capsule_pill_offset"
                    )
                    val offsetPx = with(density) { animatedOffsetDp.toPx() }

                    // Sliding active fluid pill (GPU translationX — zero relayout jitter)
                    Box(
                        modifier = Modifier
                            .width(slotWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                translationX = offsetPx
                                alpha = indicatorAlpha
                                val pulseScale = 0.94f + (0.06f * indicatorAlpha)
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                            .clip(capsuleShape)
                            .background(activePillBrush)
                            .border(width = 0.75.dp, brush = activePillRimBrush, shape = capsuleShape)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        CapsuleNavItem(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            label = stringResource(R.string.nav_back),
                            selected = false,
                            enabled = canGoBack,
                            activeTint = activeTint,
                            inactiveTint = inactiveTint,
                            disabledTint = disabledTint,
                            onClick = onBack,
                            testTag = "nav_back",
                            modifier = Modifier.weight(1f)
                        )
                        CapsuleNavItem(
                            icon = if (activeSlot == 1) Icons.Rounded.Home else Icons.Outlined.Home,
                            label = stringResource(R.string.nav_home),
                            selected = activeSlot == 1,
                            enabled = true,
                            activeTint = activeTint,
                            inactiveTint = inactiveTint,
                            disabledTint = disabledTint,
                            onClick = onHome,
                            testTag = "nav_home",
                            modifier = Modifier.weight(1f)
                        )
                        CapsuleOpenPagesItem(
                            label = stringResource(R.string.nav_pages),
                            count = openTabsCount,
                            selected = activeSlot == 2,
                            activeTint = activeTint,
                            inactiveTint = inactiveTint,
                            onClick = onOpenPages,
                            modifier = Modifier.weight(1f)
                        )
                        CapsuleNavItem(
                            icon = Icons.Rounded.Menu,
                            label = stringResource(R.string.nav_more),
                            selected = activeSlot == 3,
                            enabled = true,
                            activeTint = activeTint,
                            inactiveTint = inactiveTint,
                            disabledTint = disabledTint,
                            onClick = onMore,
                            testTag = "nav_more",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapsuleNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    disabledTint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else if (selected) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "capsule_item_scale"
    )
    val tint by animateColorAsState(
        targetValue = when {
            selected -> activeTint
            enabled -> inactiveTint
            else -> disabledTint
        },
        animationSpec = tween(180),
        label = "capsule_item_tint"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CapsuleOpenPagesItem(
    label: String,
    count: Int,
    selected: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else if (selected) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "capsule_pages_scale"
    )
    val tint by animateColorAsState(
        targetValue = if (selected) activeTint else inactiveTint,
        animationSpec = tween(180),
        label = "capsule_pages_tint"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp)
            .testTag("nav_pages")
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color.Transparent,
            border = BorderStroke(1.8.dp, tint),
            modifier = Modifier.size(21.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = if (count > 99) "99+" else count.toString(),
                    transitionSpec = {
                        (fadeIn(tween(150)) + scaleIn(initialScale = 0.7f, animationSpec = spring(stiffness = Spring.StiffnessMedium)))
                            .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.7f))
                    },
                    label = "tab_count_anim"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = tint,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
