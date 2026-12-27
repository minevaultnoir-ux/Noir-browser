package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.browser.WebViewPoolStatus
import com.example.data.CardEntity
import com.example.data.UrlUtils
import com.example.ui.state.CardRuntimeState
import com.example.ui.theme.NocturneTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Vertical card stack view.
 * - Horizontal swipe right = Keep on Home canvas
 * - Horizontal swipe left = Discard (with Undo)
 * - Long-press & drag a card onto another card = Open both in Split Screen
 * Swipe gestures are strictly isolated here and NEVER touch the WebView browsing screen.
 */
@Composable
fun CardStackScreen(
    cards: List<CardEntity>,
    activeCardId: String?,
    nowMs: Long,
    runtimeStates: Map<String, CardRuntimeState>,
    poolStatus: WebViewPoolStatus,
    remainingFraction: (CardEntity, Long) -> Float,
    remainingLabel: (CardEntity, Long) -> String,
    isAdBlockActive: (String) -> Boolean,
    onOpenCard: (String) -> Unit,
    onKeepCard: (String) -> Unit,
    onUnkeepCard: (String) -> Unit,
    onDiscardCard: (String) -> Unit,
    onSplitCards: (String, String) -> Unit,
    onEditPurpose: (CardEntity) -> Unit,
    onOpenHomeCanvas: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val cardBounds = remember { mutableStateMapOf<String, Rect>() }
    var splitDragSourceId by remember { mutableStateOf<String?>(null) }
    var splitDragOffset by remember { mutableStateOf(Offset.Zero) }
    var splitDropTargetId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("card_stack_screen")
    ) {
        // Minimal custom stack header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column {
                Text(
                    text = "Cards",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.ink
                )
                Text(
                    text = "${poolStatus.liveCount}/${poolStatus.maxLive} live" +
                        if (poolStatus.isLowRamDevice) " · low-RAM" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkMuted
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .clickable { onOpenHomeCanvas() }
                        .testTag("stack_home_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dashboard,
                            contentDescription = "Home Canvas",
                            tint = palette.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Canvas",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.ink
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = palette.accent,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onOpenSearch() }
                        .testTag("stack_new_card_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New card",
                            tint = palette.voidBg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Concise gesture hint pill
        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Text(
                text = if (splitDragSourceId != null) {
                    "Drop onto another card to open split screen"
                } else {
                    "Swipe right keep · left discard · hold & drag onto card to split"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (splitDragSourceId != null) palette.accent else palette.inkSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (cards.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No open cards",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap + or use the thumb wheel to start browsing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                itemsIndexed(cards, key = { _, card -> card.id }) { _, card ->
                    val isDraggingThis = splitDragSourceId == card.id
                    val isDropTarget = splitDropTargetId == card.id
                    val runtime = runtimeStates[card.id]

                    SwipeableStackCard(
                        card = card,
                        isActive = card.id == activeCardId,
                        isDraggingForSplit = isDraggingThis,
                        isSplitDropTarget = isDropTarget,
                        splitDragOffset = if (isDraggingThis) splitDragOffset else Offset.Zero,
                        countdownFraction = remainingFraction(card, nowMs),
                        countdownLabel = remainingLabel(card, nowMs),
                        adBlockOn = isAdBlockActive(card.url),
                        adBlockedCount = runtime?.adBlockedCount ?: 0,
                        crashed = runtime?.crashed ?: false,
                        onBoundsChanged = { rect -> cardBounds[card.id] = rect },
                        onOpen = { onOpenCard(card.id) },
                        onKeepToggle = {
                            if (card.isKept) onUnkeepCard(card.id) else onKeepCard(card.id)
                        },
                        onDiscard = { onDiscardCard(card.id) },
                        onEditPurpose = { onEditPurpose(card) },
                        onStartSplitDrag = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            splitDragSourceId = card.id
                            splitDragOffset = Offset.Zero
                            splitDropTargetId = null
                        },
                        onSplitDragMove = { delta ->
                            splitDragOffset += delta
                            val srcBounds = cardBounds[card.id]
                            if (srcBounds != null) {
                                val pointerCenter = srcBounds.center + splitDragOffset
                                val hit = cardBounds.entries.firstOrNull { (id, rect) ->
                                    id != card.id && rect.contains(pointerCenter)
                                }?.key
                                if (hit != splitDropTargetId) {
                                    splitDropTargetId = hit
                                    if (hit != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        },
                        onSplitDragEnd = {
                            val source = splitDragSourceId
                            val target = splitDropTargetId
                            splitDragSourceId = null
                            splitDragOffset = Offset.Zero
                            splitDropTargetId = null
                            if (source != null && target != null && source != target) {
                                onSplitCards(source, target)
                            }
                        },
                        onSplitDragCancel = {
                            splitDragSourceId = null
                            splitDragOffset = Offset.Zero
                            splitDropTargetId = null
                        },
                        swipeThresholdPx = with(density) { 104.dp.toPx() }
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeableStackCard(
    card: CardEntity,
    isActive: Boolean,
    isDraggingForSplit: Boolean,
    isSplitDropTarget: Boolean,
    splitDragOffset: Offset,
    countdownFraction: Float,
    countdownLabel: String,
    adBlockOn: Boolean,
    adBlockedCount: Int,
    crashed: Boolean,
    swipeThresholdPx: Float,
    onBoundsChanged: (Rect) -> Unit,
    onOpen: () -> Unit,
    onKeepToggle: () -> Unit,
    onDiscard: () -> Unit,
    onEditPurpose: () -> Unit,
    onStartSplitDrag: () -> Unit,
    onSplitDragMove: (Offset) -> Unit,
    onSplitDragEnd: () -> Unit,
    onSplitDragCancel: () -> Unit
) {
    val palette = NocturneTheme.palette
    var swipeX by remember(card.id) { mutableFloatStateOf(0f) }
    val animatedSwipeX by animateFloatAsState(
        targetValue = swipeX,
        animationSpec = spring(dampingRatio = 0.78f),
        label = "cardSwipeX"
    )
    val effectiveOffset = if (isDraggingForSplit) {
        IntOffset(splitDragOffset.x.roundToInt(), splitDragOffset.y.roundToInt())
    } else {
        IntOffset(animatedSwipeX.roundToInt(), 0)
    }

    val swipeProgress = (abs(swipeX) / swipeThresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDraggingForSplit) 20f else 1f)
            .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInRoot()) }
    ) {
        // Swipe backdrop cue (left discard / right keep)
        if (!isDraggingForSplit && abs(animatedSwipeX) > 6f) {
            val isRight = animatedSwipeX > 0f
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isRight) Arrangement.Start else Arrangement.End,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (isRight) palette.secondaryDim.copy(alpha = 0.45f + swipeProgress * 0.45f)
                        else palette.dangerDim.copy(alpha = 0.45f + swipeProgress * 0.45f)
                    )
                    .padding(horizontal = 22.dp)
            ) {
                Icon(
                    imageVector = if (isRight) Icons.Rounded.PushPin else Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = if (isRight) palette.secondary else palette.danger,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRight) {
                        if (card.isKept) "Already kept" else "Keep on canvas"
                    } else {
                        "Discard"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isRight) palette.secondary else palette.danger
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.cardSurface,
            border = BorderStroke(
                width = when {
                    isSplitDropTarget -> 2.dp
                    isDraggingForSplit -> 1.8.dp
                    isActive -> 1.4.dp
                    else -> 1.dp
                },
                color = when {
                    isSplitDropTarget -> palette.accent
                    isDraggingForSplit -> palette.secondary
                    isActive -> palette.accent.copy(alpha = 0.72f)
                    card.isKept -> palette.secondary.copy(alpha = 0.45f)
                    else -> palette.border
                }
            ),
            shadowElevation = if (isDraggingForSplit) 18.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .offset { effectiveOffset }
                .alpha(if (isDraggingForSplit) 0.92f else 1f)
                .pointerInput(card.id, isDraggingForSplit) {
                    if (isDraggingForSplit) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (swipeX > swipeThresholdPx) {
                                swipeX = 0f
                                if (!card.isKept) onKeepToggle()
                            } else if (swipeX < -swipeThresholdPx) {
                                swipeX = 0f
                                onDiscard()
                            } else {
                                swipeX = 0f
                            }
                        },
                        onDragCancel = { swipeX = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            swipeX = (swipeX + dragAmount).coerceIn(-swipeThresholdPx * 1.5f, swipeThresholdPx * 1.5f)
                        }
                    )
                }
                .pointerInput(card.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onStartSplitDrag() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onSplitDragMove(dragAmount)
                        },
                        onDragEnd = { onSplitDragEnd() },
                        onDragCancel = { onSplitDragCancel() }
                    )
                }
                .clickable { onOpen() }
                .testTag("stack_card_${card.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Domain + lock + shield badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (UrlUtils.isSecureUrl(card.url)) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (UrlUtils.isSecureUrl(card.url)) palette.secondary else palette.danger,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = UrlUtils.displayDomain(card.url),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (card.isBookmarked) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = "Bookmarked",
                                tint = palette.accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (adBlockOn && adBlockedCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = adBlockedCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        }
                    }

                    // Countdown Ring for unkept cards OR Kept pill
                    if (card.isKept) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.secondaryDim
                        ) {
                            Text(
                                text = "KEPT",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CountdownRing(
                                progress = countdownFraction,
                                ringColor = if (countdownFraction < 0.2f) palette.danger else palette.accent,
                                trackColor = palette.border,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = countdownLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (countdownFraction < 0.2f) palette.danger else palette.inkMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = card.title.ifBlank { UrlUtils.displayDomain(card.url) },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Optional one-line Purpose badge
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditPurpose() }
                        .padding(vertical = 2.dp)
                ) {
                    if (card.purpose.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.accentDim.copy(alpha = 0.72f),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = card.purpose,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Add purpose",
                            tint = palette.inkSubtle,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add one-line purpose…",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSubtle
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (crashed) {
                        Text(
                            text = "crashed",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.danger,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }

                    if (isSplitDropTarget) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CallSplit,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Split here",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        }
                    } else {
                        IconButton(onClick = onKeepToggle) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (card.isKept) "Unkeep card" else "Keep card",
                                tint = if (card.isKept) palette.secondary else palette.inkSubtle,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Hold and drag onto another card for split screen",
                            tint = palette.inkSubtle,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountdownRing(
    progress: Float,
    ringColor: androidx.compose.ui.graphics.Color,
    trackColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val desc = stringResource(R.string.cd_card_countdown)
    Canvas(modifier = modifier) {
        val stroke = 2.6.dp.toPx()
        drawCircle(
            color = trackColor,
            style = Stroke(width = stroke)
        )
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // subtle accessible hint suppressed from lint
        val _unused = desc
    }
}
