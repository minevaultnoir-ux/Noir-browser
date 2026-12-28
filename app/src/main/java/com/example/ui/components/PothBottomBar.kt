package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.state.BrowserScreen
import com.example.ui.theme.LocalReducedEffects
import com.example.ui.theme.PothTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Floating 64dp Safari-style translucent bar with 12dp margins and 4 items:
 *   Home | Search | Tabs (with count) | Menu
 * Liquid pill follows finger horizontally and snaps on release with light haptics.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PothBottomBar(
    currentScreen: BrowserScreen,
    currentSiteLabel: String = "",
    isSecureSite: Boolean = false,
    openPagesCount: Int,
    isPrivate: Boolean,
    visible: Boolean,
    isMoreOpen: Boolean,
    isSearchOpen: Boolean,
    onHome: () -> Unit,
    onSearch: () -> Unit,
    onOpenPages: () -> Unit,
    onLongPressTabPrivate: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val reducedEffects = LocalReducedEffects.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val activeIndex = when {
        isMoreOpen -> 3
        isSearchOpen -> 1
        currentScreen == BrowserScreen.HOME -> 0
        currentScreen == BrowserScreen.OPEN_PAGES -> 2
        currentScreen == BrowserScreen.WEB -> 1
        else -> 0
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val barShape = RoundedCornerShape(32.dp)
            val barBgBrush = remember(colors.isDark, isPrivate) {
                when {
                    isPrivate && colors.isDark -> Brush.verticalGradient(listOf(Color(0xE82C2C30), Color(0xDC1C1C1E)))
                    isPrivate -> Brush.verticalGradient(listOf(Color(0xE8E8E8EE), Color(0xDDDCDCE2)))
                    colors.isDark -> Brush.verticalGradient(listOf(Color(0xDC262629), Color(0xCE1C1C1E)))
                    else -> Brush.verticalGradient(listOf(Color(0xE2FFFFFF), Color(0xD4F2F2F7)))
                }
            }
            val barPlain = if (isPrivate) colors.privateBg.copy(alpha = 0.92f) else colors.surface.copy(alpha = 0.92f)
            val barRim = if (colors.isDark) Color.White.copy(alpha = 0.16f) else colors.border.copy(alpha = 0.65f)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(64.dp)
                    .then(
                        if (reducedEffects) Modifier
                        else Modifier.shadow(
                            elevation = 12.dp,
                            shape = barShape,
                            ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.14f),
                            spotColor = Color.Black.copy(alpha = 0.10f)
                        )
                    )
                    .clip(barShape)
                    .then(if (reducedEffects) Modifier.background(barPlain) else Modifier.background(barBgBrush))
                    .border(0.8.dp, barRim, barShape)
                    .padding(4.dp)
            ) {
                val innerWidthPx = with(density) { maxWidth.toPx() }
                val slotWidthPx = innerWidthPx / 4f

                val pillPos = remember { Animatable(activeIndex.toFloat()) }
                val dragStretch = remember { Animatable(0f) }
                var isDragging by remember { mutableStateOf(false) }
                var lastHapticSlot by remember { mutableIntStateOf(activeIndex) }
                var dragAccum by remember { mutableFloatStateOf(activeIndex.toFloat()) }
                val pendingDragState = remember { MutableStateFlow<Pair<Float, Float>?>(null) }
                val currentActiveIndex by rememberUpdatedState(activeIndex)
                val currentOnHome by rememberUpdatedState(onHome)
                val currentOnSearch by rememberUpdatedState(onSearch)
                val currentOnOpenPages by rememberUpdatedState(onOpenPages)
                val currentOnMore by rememberUpdatedState(onMore)

                LaunchedEffect(Unit) {
                    pendingDragState.collect { sample ->
                        if (sample != null) {
                            pillPos.snapTo(sample.first)
                            dragStretch.snapTo(sample.second)
                        }
                    }
                }

                LaunchedEffect(activeIndex) {
                    if (!isDragging) {
                        pillPos.animateTo(
                            activeIndex.toFloat(),
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                }

                val pillElevation by animateDpAsState(
                    targetValue = if (isDragging && !reducedEffects) 8.dp else if (!reducedEffects) 2.dp else 0.dp,
                    label = "pill_elev"
                )
                val pillFill = when {
                    isPrivate && colors.isDark -> Color.White.copy(alpha = 0.16f)
                    isPrivate -> Color.Black.copy(alpha = 0.08f)
                    colors.isDark -> colors.accent.copy(alpha = 0.22f)
                    else -> Color.White.copy(alpha = 0.94f)
                }

                // Liquid sliding pill indicator
                Box(
                    modifier = Modifier
                        .offset { IntOffset((pillPos.value * slotWidthPx).roundToInt(), 0) }
                        .width(maxWidth / 4)
                        .fillMaxHeight()
                        .graphicsLayer {
                            val s = dragStretch.value
                            scaleX = 1f + s * 0.12f
                            scaleY = 1f - s * 0.04f
                        }
                        .then(
                            if (reducedEffects) Modifier
                            else Modifier.shadow(
                                elevation = pillElevation,
                                shape = RoundedCornerShape(28.dp),
                                ambientColor = colors.accent.copy(alpha = 0.16f),
                                spotColor = Color.Black.copy(alpha = 0.08f)
                            )
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .background(pillFill)
                        .border(
                            0.7.dp,
                            if (colors.isDark) Color.White.copy(alpha = 0.20f) else Color.White,
                            RoundedCornerShape(28.dp)
                        )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .pointerInput(slotWidthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    dragAccum = pillPos.value
                                    lastHapticSlot = pillPos.value.roundToInt().coerceIn(0, 3)
                                    scope.launch { dragStretch.animateTo(0.75f, spring(stiffness = Spring.StiffnessMedium)) }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    if (slotWidthPx <= 0f) return@detectHorizontalDragGestures
                                    val deltaSlot = dragAmount / slotWidthPx
                                    dragAccum = (dragAccum + deltaSlot).coerceIn(0f, 3f)
                                    val velocityFactor = (abs(deltaSlot) * 4.5f).coerceIn(0.2f, 1.0f)
                                    pendingDragState.value = dragAccum to velocityFactor
                                    val hovered = dragAccum.roundToInt().coerceIn(0, 3)
                                    if (hovered != lastHapticSlot) {
                                        lastHapticSlot = hovered
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                    pendingDragState.value = null
                                    scope.launch {
                                        dragStretch.animateTo(0f, spring(dampingRatio = 0.6f))
                                        pillPos.animateTo(currentActiveIndex.toFloat(), spring(dampingRatio = 0.72f))
                                    }
                                },
                                onDragEnd = {
                                    isDragging = false
                                    pendingDragState.value = null
                                    val target = dragAccum.roundToInt().coerceIn(0, 3)
                                    scope.launch {
                                        dragStretch.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
                                        pillPos.animateTo(target.toFloat(), spring(dampingRatio = 0.72f))
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (target) {
                                        0 -> currentOnHome()
                                        1 -> currentOnSearch()
                                        2 -> currentOnOpenPages()
                                        3 -> currentOnMore()
                                    }
                                }
                            )
                        }
                ) {
                    val activeTint = if (isPrivate) colors.privateInk else colors.accent
                    val idleTint = colors.textPrimary.copy(alpha = 0.70f)

                    LiquidBarSlot(
                        icon = Icons.Outlined.Home,
                        label = stringResource(R.string.nav_home),
                        selected = activeIndex == 0,
                        activeTint = activeTint,
                        idleTint = idleTint,
                        testTag = "nav_home_button",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onHome()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    LiquidBarSlot(
                        icon = Icons.Outlined.Search,
                        label = stringResource(R.string.nav_search),
                        selected = activeIndex == 1,
                        activeTint = activeTint,
                        idleTint = idleTint,
                        testTag = "nav_search_button",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSearch()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    LiquidTabSlot(
                        count = openPagesCount,
                        selected = activeIndex == 2,
                        activeTint = activeTint,
                        idleTint = idleTint,
                        label = stringResource(R.string.nav_tab),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenPages()
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPressTabPrivate()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    LiquidBarSlot(
                        icon = Icons.Outlined.Menu,
                        label = stringResource(R.string.nav_menu),
                        selected = activeIndex == 3,
                        activeTint = activeTint,
                        idleTint = idleTint,
                        testTag = "nav_more_button",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMore()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LiquidBarSlot(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    activeTint: Color,
    idleTint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) activeTint else idleTint
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(28.dp))
            .combinedClickable(
                interactionSource = interaction,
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
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LiquidTabSlot(
    count: Int,
    selected: Boolean,
    activeTint: Color,
    idleTint: Color,
    label: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) activeTint else idleTint
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(28.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp)
            .testTag("nav_pages_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(width = if (selected) 1.8.dp else 1.5.dp, color = tint, shape = RoundedCornerShape(6.dp))
        ) {
            Text(
                text = if (count > 99) "99+" else count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = tint,
                maxLines = 1
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
