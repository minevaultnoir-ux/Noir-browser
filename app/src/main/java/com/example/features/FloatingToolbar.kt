package com.example.features

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.TabSnapshot
import com.example.design.GlassTone
import com.example.design.LocalAnimatedVisibilityScope
import com.example.design.Vela
import com.example.design.VelaMotion
import com.example.design.VelaSharedKeys
import com.example.design.liquidGlass
import com.example.design.rubberBandHorizontal
import com.example.design.velaPressScale
import com.example.design.velaSharedBounds
import kotlin.math.roundToInt

/**
 * Modern iOS Safari floating bottom address pill + navigation capsule.
 * Swipe left/right on the address pill to switch tabs (swiping left on the last tab opens a new tab).
 */
@Composable
fun FloatingToolbar(
    visible: Boolean,
    tab: TabSnapshot?,
    tabCount: Int,
    isPrivate: Boolean,
    onAddressTap: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwipeTabDelta: (Int) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenTabs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Vela.colors
    val haptics = LocalHapticFeedback.current
    val glassTone = if (isPrivate) GlassTone.PRIVATE else GlassTone.CHROME
    val accent = if (isPrivate) colors.privateAccent else colors.accent

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = VelaMotion.gentleSpring(),
            initialOffsetY = { it }
        ) + fadeIn(),
        exit = slideOutVertically(
            animationSpec = VelaMotion.snappySpring(),
            targetOffsetY = { it }
        ) + fadeOut(),
        modifier = modifier
    ) {
        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp)
                ) {
                    // Floating Safari Address Pill
                    var rawDrag by remember { mutableFloatStateOf(0f) }
                    val animatedOffset by animateFloatAsState(
                        targetValue = rubberBandHorizontal(rawDrag, limit = 54f),
                        animationSpec = spring(stiffness = 580f, dampingRatio = 0.74f),
                        label = "pillDrag"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                            .velaSharedBounds(VelaSharedKeys.ADDRESS_PILL, cornerRadiusDp = 26f)
                            .liquidGlass(
                                tone = glassTone,
                                shape = CircleShape,
                                elevation = 14.dp,
                                borderWidth = 1.1.dp,
                                sheenShift = (animatedOffset / 45f).coerceIn(-1f, 1f)
                            )
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    when {
                                        rawDrag < -110f -> {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSwipeTabDelta(1)
                                        }
                                        rawDrag > 110f -> {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSwipeTabDelta(-1)
                                        }
                                    }
                                    rawDrag = 0f
                                },
                                onDragCancel = { rawDrag = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    rawDrag = (rawDrag + dragAmount).coerceIn(-180f, 180f)
                                }
                            )
                        }
                        .clickable { onAddressTap() }
                        .testTag("address_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp)
                            .align(Alignment.Center)
                    ) {
                        // Left action: Page menu (Aa / ...) when on web page, else Search icon
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = tab != null && !tab.isStartPage) { onOpenMenu() }
                                .testTag("pill_menu_button")
                        ) {
                            Icon(
                                imageVector = if (tab != null && !tab.isStartPage) Icons.Outlined.MoreHoriz else Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.nav_menu),
                                tint = if (tab != null && !tab.isStartPage) colors.ink else colors.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Center domain / placeholder
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                        ) {
                            if (tab != null && !tab.isStartPage) {
                                Icon(
                                    imageVector = if (tab.isSecure) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                                    contentDescription = stringResource(
                                        if (tab.isSecure) R.string.address_secure else R.string.address_not_secure
                                    ),
                                    tint = if (tab.isSecure) colors.inkSecondary else colors.destructive,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tab.domain,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.address_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Right action: Reload / Stop on web page with liquid morph
                        if (tab != null && !tab.isStartPage) {
                            val reloadInteraction = remember { MutableInteractionSource() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .velaPressScale(reloadInteraction, pressedScale = 0.85f)
                                    .clip(CircleShape)
                                    .clickable(interactionSource = reloadInteraction, indication = null) { onReloadOrStop() }
                                    .testTag("pill_reload_button")
                            ) {
                                AnimatedContent(
                                    targetState = tab.isLoading,
                                    transitionSpec = {
                                        (fadeIn(tween(160)) + scaleIn(initialScale = 0.65f, animationSpec = VelaMotion.bouncySpring())) togetherWith
                                            (fadeOut(tween(110)) + scaleOut(targetScale = 0.65f))
                                    },
                                    label = "reloadStopMorph"
                                ) { loading ->
                                    Icon(
                                        imageVector = if (loading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                                        contentDescription = stringResource(
                                            if (loading) R.string.address_stop else R.string.address_reload
                                        ),
                                        tint = colors.ink,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.width(48.dp))
                        }
                    }

                    // Luminous optical progress ribbon along bottom of pill
                    if (tab != null && tab.isLoading && tab.progress in 1..99) {
                        val animatedProgress by animateFloatAsState(
                            targetValue = tab.progress / 100f,
                            animationSpec = VelaMotion.floatOrReduced(Vela.capabilities.reduceMotion, dampingRatio = 0.9f, stiffness = 240f),
                            label = "pillProgress"
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(animatedProgress.coerceIn(0.02f, 1f))
                                .height(3.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(colors.accentTop, accent, Color(0xFF8A5CFF))
                                    )
                                )
                        )
                    }
                }

                // Floating Safari iOS 27 Liquid Glass bottom navigation capsule
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .liquidGlass(tone = glassTone, shape = CircleShape, elevation = 14.dp, borderWidth = 1.1.dp)
                        .padding(horizontal = 6.dp)
                ) {
                    ToolbarActionIcon(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        description = stringResource(R.string.nav_back),
                        enabled = tab?.canGoBack == true,
                        tint = colors.ink,
                        testTag = "toolbar_back",
                        onClick = onBack
                    )
                    ToolbarActionIcon(
                        icon = Icons.AutoMirrored.Outlined.ArrowForward,
                        description = stringResource(R.string.nav_forward),
                        enabled = tab?.canGoForward == true,
                        tint = colors.ink,
                        testTag = "toolbar_forward",
                        onClick = onForward
                    )
                    ToolbarActionIcon(
                        icon = Icons.Outlined.Book,
                        description = stringResource(R.string.nav_bookmarks),
                        enabled = true,
                        tint = accent,
                        testTag = "toolbar_library",
                        onClick = onOpenLibrary
                    )
                    ToolbarActionIcon(
                        icon = Icons.Outlined.MoreHoriz,
                        description = stringResource(R.string.nav_menu),
                        enabled = true,
                        tint = accent,
                        testTag = "toolbar_menu",
                        onClick = onOpenMenu
                    )
                    // Tab count badge button
                    val tabsInteraction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .velaPressScale(tabsInteraction, pressedScale = 0.86f)
                            .clip(CircleShape)
                            .clickable(interactionSource = tabsInteraction, indication = null) { onOpenTabs() }
                            .testTag("toolbar_tabs")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.8.dp, accent, RoundedCornerShape(6.dp))
                        ) {
                            AnimatedContent(
                                targetState = tabCount.coerceAtMost(99),
                                transitionSpec = {
                                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.7f, animationSpec = VelaMotion.bouncySpring())) togetherWith
                                        (fadeOut(tween(100)) + scaleOut(targetScale = 1.2f))
                                },
                                label = "tabCountMorph"
                            ) { count ->
                                Text(
                                    text = count.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    lineHeight = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ToolbarActionIcon(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .velaPressScale(interaction, enabled = enabled, pressedScale = 0.86f)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) { onClick() }
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) tint else Vela.colors.inkSecondary.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp)
        )
    }
}
