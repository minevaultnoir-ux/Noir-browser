package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface

/**
 * Safari-style floating Address Pill positioned directly above the bottom navigation bar.
 * Shows lock / "Not secure", domain, reload/stop icon, and a blue progress line.
 * Swipe left/right to switch tabs; swiping left on the last tab opens a new one.
 */
@Composable
fun AddressPill(
    visible: Boolean,
    domain: String,
    isSecure: Boolean,
    isLoading: Boolean,
    progress: Int,
    isPrivate: Boolean,
    onTapAddress: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwipeNextTab: () -> Unit,
    onSwipePrevTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val haptic = LocalHapticFeedback.current
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedShift by animateFloatAsState(
        targetValue = dragOffset.coerceIn(-72f, 72f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "address_pill_swipe"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = if (isLoading) (progress.coerceIn(5, 100) / 100f) else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "address_progress"
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .graphicsLayer { translationX = animatedShift }
                    .noirGlassSurface(
                        tier = if (isPrivate) NoirGlassTier.PRIVATE else NoirGlassTier.BAR,
                        shape = RoundedCornerShape(999.dp),
                        elevationOverride = 6.dp
                    )
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, dragAmount ->
                                dragOffset = (dragOffset + dragAmount * 0.6f).coerceIn(-120f, 120f)
                            },
                            onDragCancel = { dragOffset = 0f },
                            onDragEnd = {
                                val finalOffset = dragOffset
                                dragOffset = 0f
                                if (finalOffset < -52f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSwipeNextTab()
                                } else if (finalOffset > 52f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSwipePrevTab()
                                }
                            }
                        )
                    }
                    .testTag("address_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(start = 12.dp, end = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onTapAddress)
                            .testTag("address_pill_domain")
                    ) {
                        Icon(
                            imageVector = if (isSecure) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = stringResource(
                                if (isSecure) R.string.cd_secure_lock else R.string.cd_insecure_lock
                            ),
                            tint = if (isSecure) colors.textSecondary else colors.danger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        val label = if (!isSecure && domain.isNotBlank()) {
                            "${stringResource(R.string.address_not_secure)} · $domain"
                        } else {
                            domain.ifBlank { stringResource(R.string.search_placeholder) }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = if (isSecure) colors.textPrimary else colors.danger,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onReloadOrStop()
                        },
                        modifier = Modifier.testTag("address_pill_reload")
                    ) {
                        Icon(
                            imageVector = if (isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                            contentDescription = stringResource(
                                if (isLoading) R.string.cd_stop_loading else R.string.cd_reload_page
                            ),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Thin blue progress line along the bottom of the pill
                if (animatedProgress > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(animatedProgress)
                            .height(2.5.dp)
                            .background(colors.accent)
                    )
                }
            }
        }
    }
}
