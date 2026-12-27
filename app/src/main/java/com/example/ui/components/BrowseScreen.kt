package com.example.ui.components

import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.PageErrorInfo
import com.example.data.CardEntity
import com.example.data.UrlUtils
import com.example.ui.state.CardRuntimeState
import com.example.ui.state.SplitState
import com.example.ui.theme.NocturneTheme

/**
 * Full-screen WebView host supporting single-page browsing and draggable Split Screen.
 * Intentionally has ZERO horizontal swipe interceptors so website scrolling and the
 * system predictive back gesture always work cleanly.
 */
@Composable
fun BrowseScreen(
    activeCard: CardEntity?,
    splitState: SplitState?,
    getCard: (String) -> CardEntity?,
    runtimeStates: Map<String, CardRuntimeState>,
    obtainWebView: (cardId: String, fallbackUrl: String) -> WebView,
    onRetryCard: (cardId: String, url: String) -> Unit,
    onReloadCrashedCard: (cardId: String, url: String) -> Unit,
    onOpenInDefaultBrowser: (String) -> Unit,
    onDismissGoogleBanner: (String) -> Unit,
    onFocusSplitSlot: (Int) -> Unit,
    onResizeSplit: (Float) -> Unit,
    onSwapSplit: () -> Unit,
    onCloseSplit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette
    val density = LocalDensity.current

    if (splitState != null) {
        val topCard = getCard(splitState.primaryCardId)
        val bottomCard = getCard(splitState.secondaryCardId)
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(palette.voidBg)
                .statusBarsPadding()
                .testTag("split_browse_screen")
        ) {
            val totalH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            Column(modifier = Modifier.fillMaxSize()) {
                // Top pane
                Box(
                    modifier = Modifier
                        .weight(splitState.ratio.coerceIn(0.24f, 0.76f))
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    if (topCard != null) {
                        BrowserPane(
                            card = topCard,
                            runtime = runtimeStates[topCard.id] ?: CardRuntimeState(),
                            isSplitFocused = splitState.focusedSlot == 0,
                            showSplitBorder = true,
                            obtainWebView = obtainWebView,
                            onPaneTap = { onFocusSplitSlot(0) },
                            onRetry = { onRetryCard(topCard.id, topCard.url) },
                            onReloadCrashed = { onReloadCrashedCard(topCard.id, topCard.url) },
                            onOpenInDefaultBrowser = onOpenInDefaultBrowser,
                            onDismissGoogleBanner = { onDismissGoogleBanner(topCard.id) }
                        )
                    }
                }

                // Draggable split divider handle with quick swap & close
                Surface(
                    color = palette.deepPanel,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .pointerInput(splitState.ratio) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                onResizeSplit(splitState.ratio + (dragAmount / totalH))
                            }
                        }
                        .testTag("split_divider")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = "SPLIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSubtle,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                        // Visual drag grip bar
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(4.dp)
                                .background(palette.borderGlow, RoundedCornerShape(999.dp))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onSwapSplit) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Swap panes",
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = onCloseSplit) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Exit split screen",
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom pane
                Box(
                    modifier = Modifier
                        .weight((1f - splitState.ratio).coerceIn(0.24f, 0.76f))
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    if (bottomCard != null) {
                        BrowserPane(
                            card = bottomCard,
                            runtime = runtimeStates[bottomCard.id] ?: CardRuntimeState(),
                            isSplitFocused = splitState.focusedSlot == 1,
                            showSplitBorder = true,
                            obtainWebView = obtainWebView,
                            onPaneTap = { onFocusSplitSlot(1) },
                            onRetry = { onRetryCard(bottomCard.id, bottomCard.url) },
                            onReloadCrashed = { onReloadCrashedCard(bottomCard.id, bottomCard.url) },
                            onOpenInDefaultBrowser = onOpenInDefaultBrowser,
                            onDismissGoogleBanner = { onDismissGoogleBanner(bottomCard.id) }
                        )
                    }
                }
            }
        }
    } else if (activeCard != null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.voidBg)
                .statusBarsPadding()
                .testTag("single_browse_screen")
        ) {
            BrowserPane(
                card = activeCard,
                runtime = runtimeStates[activeCard.id] ?: CardRuntimeState(),
                isSplitFocused = false,
                showSplitBorder = false,
                obtainWebView = obtainWebView,
                onPaneTap = {},
                onRetry = { onRetryCard(activeCard.id, activeCard.url) },
                onReloadCrashed = { onReloadCrashedCard(activeCard.id, activeCard.url) },
                onOpenInDefaultBrowser = onOpenInDefaultBrowser,
                onDismissGoogleBanner = { onDismissGoogleBanner(activeCard.id) }
            )
        }
    }
}

@Composable
private fun BrowserPane(
    card: CardEntity,
    runtime: CardRuntimeState,
    isSplitFocused: Boolean,
    showSplitBorder: Boolean,
    obtainWebView: (cardId: String, fallbackUrl: String) -> WebView,
    onPaneTap: () -> Unit,
    onRetry: () -> Unit,
    onReloadCrashed: () -> Unit,
    onOpenInDefaultBrowser: (String) -> Unit,
    onDismissGoogleBanner: () -> Unit
) {
    val palette = NocturneTheme.palette

    Surface(
        shape = if (showSplitBorder) RoundedCornerShape(14.dp) else RoundedCornerShape(0.dp),
        border = if (showSplitBorder) {
            BorderStroke(
                width = if (isSplitFocused) 1.5.dp else 1.dp,
                color = if (isSplitFocused) palette.accent else palette.border
            )
        } else null,
        color = palette.voidBg,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Host the pooled WebView cleanly (only when not currently crashed)
            if (!runtime.crashed) {
                AndroidView(
                    factory = { ctx ->
                        val container = android.widget.FrameLayout(ctx)
                        val wv = obtainWebView(card.id, card.url)
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        container.addView(
                            wv,
                            ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                        container.tag = card.id
                        container
                    },
                    update = { container ->
                        if (container.tag != card.id || container.childCount == 0) {
                            container.removeAllViews()
                            val wv = obtainWebView(card.id, card.url)
                            (wv.parent as? ViewGroup)?.removeView(wv)
                            container.addView(
                                wv,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            container.tag = card.id
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Ultra-slim loading progress bar at top edge
            if (runtime.isLoading && runtime.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { runtime.progress / 100f },
                    color = palette.accent,
                    trackColor = palette.deepPanel.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.TopCenter)
                )
            }

            // Unfocused split pane tap-catcher chip in corner so scrolling still works smoothly
            if (showSplitBorder && !isSplitFocused) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.deepPanel.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, palette.borderGlow),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clickable { onPaneTap() }
                ) {
                    Text(
                        text = UrlUtils.displayDomain(card.url).take(18),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Google Sign-In detection offer banner
            AnimatedVisibility(
                visible = runtime.googleSignInUrl != null && !runtime.crashed && runtime.error == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 14.dp, end = 14.dp, bottom = 92.dp)
            ) {
                val signUrl = runtime.googleSignInUrl ?: return@AnimatedVisibility
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.deepPanel.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Sign-In detected",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink
                            )
                            Text(
                                text = "Google blocks embedded browsers. Open in your default browser?",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accent,
                            modifier = Modifier
                                .clickable {
                                    onOpenInDefaultBrowser(signUrl)
                                    onDismissGoogleBanner()
                                }
                                .testTag("open_google_signin_external")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = palette.voidBg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Open",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.voidBg
                                )
                            }
                        }
                        IconButton(onClick = onDismissGoogleBanner) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Custom dark error / SSL / Safe Browsing screen with Retry
            if (runtime.error != null) {
                ErrorCardOverlay(
                    error = runtime.error,
                    onRetry = onRetry,
                    onOpenExternal = { onOpenInDefaultBrowser(runtime.error.url) }
                )
            }

            // Renderer crash recovery screen (keeps app alive!)
            if (runtime.crashed) {
                CrashRecoveryOverlay(
                    domain = UrlUtils.displayDomain(card.url),
                    onReload = onReloadCrashed
                )
            }
        }
    }
}

@Composable
private fun ErrorCardOverlay(
    error: PageErrorInfo,
    onRetry: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val palette = NocturneTheme.palette
    val isSecurityBlock = error.isSslError || error.isSafeBrowsing

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(palette.voidBg.copy(alpha = 0.98f))
            .clickable(enabled = true, onClick = {})
            .padding(28.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = if (isSecurityBlock) Icons.Rounded.GppBad else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = palette.danger,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = when {
                    error.isSslError -> "Unsafe Certificate Blocked"
                    error.isSafeBrowsing -> "Safe Browsing Warning"
                    else -> "Page didn't load"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = palette.ink,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = UrlUtils.displayDomain(error.url),
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = error.message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.accent,
                    modifier = Modifier
                        .clickable { onRetry() }
                        .testTag("error_retry_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = palette.voidBg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.voidBg
                        )
                    }
                }
                if (!isSecurityBlock && UrlUtils.isSafeHttpUrl(error.url)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.borderGlow),
                        modifier = Modifier.clickable { onOpenExternal() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Browser",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CrashRecoveryOverlay(
    domain: String,
    onReload: () -> Unit
) {
    val palette = NocturneTheme.palette
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(palette.voidBg)
            .clickable(enabled = true, onClick = {})
            .padding(28.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Tab recovered safely",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.ink
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The renderer for $domain stopped unexpectedly. Nocturne stayed open.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.accent,
                modifier = Modifier
                    .clickable { onReload() }
                    .testTag("crash_reload_button")
            ) {
                Text(
                    text = "Reload card",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.voidBg,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
                )
            }
        }
    }
}
