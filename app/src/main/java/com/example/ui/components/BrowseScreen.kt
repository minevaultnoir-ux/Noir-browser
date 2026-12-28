package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.PageErrorKind
import com.example.browser.SafeWebViewFactory
import com.example.data.UrlUtils
import com.example.ui.state.BrowserTab
import com.example.ui.state.FindInPageState
import com.example.ui.state.SplitScreenState
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface
import kotlinx.coroutines.delay

/**
 * Full-bleed WebView browsing view with:
 * - NO duplicate top search/address bar (single floating bottom Liquid bar handles navigation & search!)
 * - Thin top progress bar while loading
 * - Split Screen (2 tabs top/bottom, draggable divider, swap button, 1-tap exit)
 * - Find in page compact bar
 * - Offline / Error auto-retry view
 * - Bottom clearance so page buttons are not permanently hidden behind the floating Liquid bar
 */
@Composable
fun BrowseScreen(
    tab: BrowserTab?,
    splitScreen: SplitScreenState?,
    allTabs: List<BrowserTab>,
    findInPage: FindInPageState,
    bottomInsetDp: Int,
    provideWebView: (BrowserTab) -> WebView,
    onRetry: (String) -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: () -> Unit,
    onFindPrev: () -> Unit,
    onCloseFind: () -> Unit,
    onSplitRatioChange: (Float) -> Unit,
    onSplitSwap: () -> Unit,
    onSplitExit: () -> Unit,
    onSplitSelectPane: (Boolean) -> Unit,
    hideDistractingMode: Boolean = false,
    hasHiddenElements: Boolean = false,
    onDoneHideMode: () -> Unit = {},
    onResetHiddenElements: () -> Unit = {},
    onEdgeBack: () -> Unit = {},
    onEdgeForward: () -> Unit = {},
    onPullToReload: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
    ) {
        // Find in page slim glass bar
        AnimatedVisibility(visible = findInPage.visible) {
            FindInPageBar(
                state = findInPage,
                onQueryChange = onFindQueryChange,
                onNext = onFindNext,
                onPrev = onFindPrev,
                onClose = onCloseFind
            )
        }

        // Hide distracting items active banner
        AnimatedVisibility(visible = hideDistractingMode) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.accentSoft)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.hide_items_banner),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent,
                    modifier = Modifier.weight(1f)
                )
                if (hasHiddenElements) {
                    NoirGlassCapsule(
                        onClick = onResetHiddenElements,
                        tier = NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp),
                        testTag = "hide_items_reset_button"
                    ) {
                        Text(stringResource(R.string.hide_items_reset), color = colors.danger, fontSize = 12.sp)
                    }
                }
                NoirGlassCapsule(
                    onClick = onDoneHideMode,
                    tier = NoirGlassTier.ACCENT,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp),
                    testTag = "hide_items_done_button"
                ) {
                    Text(stringResource(R.string.hide_items_done), color = colors.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }

        if (splitScreen != null) {
            val topTab = allTabs.firstOrNull { it.id == splitScreen.topTabId }
            val bottomTab = allTabs.firstOrNull { it.id == splitScreen.bottomTabId }
            if (topTab != null && bottomTab != null) {
                SplitScreenContainer(
                    topTab = topTab,
                    bottomTab = bottomTab,
                    splitScreen = splitScreen,
                    bottomInsetDp = bottomInsetDp,
                    provideWebView = provideWebView,
                    onRetry = onRetry,
                    onSplitRatioChange = onSplitRatioChange,
                    onSplitSwap = onSplitSwap,
                    onSplitExit = onSplitExit,
                    onSplitSelectPane = onSplitSelectPane,
                    modifier = Modifier.weight(1f)
                )
            } else if (tab != null) {
                SingleWebPane(
                    tab = tab,
                    bottomInsetDp = bottomInsetDp,
                    provideWebView = provideWebView,
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f)
                )
            }
        } else if (tab != null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SingleWebPane(
                    tab = tab,
                    bottomInsetDp = bottomInsetDp,
                    provideWebView = provideWebView,
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize()
                )
                // Edge-swipe back strip (left)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(18.dp)
                        .fillMaxHeight(0.75f)
                        .pointerInput(tab.id) {
                            var total = 0f
                            detectDragGestures(
                                onDragStart = { total = 0f },
                                onDragEnd = { if (total > 70f) onEdgeBack() },
                                onDrag = { _, drag -> total += drag.x }
                            )
                        }
                )
                // Edge-swipe forward strip (right)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(18.dp)
                        .fillMaxHeight(0.75f)
                        .pointerInput(tab.id) {
                            var total = 0f
                            detectDragGestures(
                                onDragStart = { total = 0f },
                                onDragEnd = { if (total < -70f) onEdgeForward() },
                                onDrag = { _, drag -> total += drag.x }
                            )
                        }
                )
                // Top pull-to-reload strip when page is idle
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(0.7f)
                        .height(22.dp)
                        .pointerInput(tab.id) {
                            var pull = 0f
                            detectDragGestures(
                                onDragStart = { pull = 0f },
                                onDragEnd = { if (pull > 80f) onPullToReload() },
                                onDrag = { _, drag -> pull += drag.y }
                            )
                        }
                )
            }
        }
    }
}

@Composable
private fun SplitScreenContainer(
    topTab: BrowserTab,
    bottomTab: BrowserTab,
    splitScreen: SplitScreenState,
    bottomInsetDp: Int,
    provideWebView: (BrowserTab) -> WebView,
    onRetry: (String) -> Unit,
    onSplitRatioChange: (Float) -> Unit,
    onSplitSwap: () -> Unit,
    onSplitExit: () -> Unit,
    onSplitSelectPane: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val density = LocalDensity.current
    val currentRatio by rememberUpdatedState(splitScreen.splitRatio)
    val currentOnSplitRatioChange by rememberUpdatedState(onSplitRatioChange)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(splitScreen.splitRatio.coerceIn(0.25f, 0.75f))
                    .border(
                        width = if (splitScreen.activePaneIsTop) 2.dp else 0.dp,
                        color = if (splitScreen.activePaneIsTop) colors.accent else Color.Transparent
                    )
                    .clickable { onSplitSelectPane(true) }
            ) {
                SingleWebPane(
                    tab = topTab,
                    bottomInsetDp = 0,
                    provideWebView = provideWebView,
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Draggable divider with Swap & Exit Split controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(colors.surface)
                    .border(0.8.dp, colors.border)
                    .pointerInput(totalHeightPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val next = (currentRatio + (dragAmount.y / totalHeightPx)).coerceIn(0.25f, 0.75f)
                            currentOnSplitRatioChange(next)
                        }
                    }
                    .padding(horizontal = 8.dp)
            ) {
                NoirGlassCapsule(
                    onClick = onSplitSwap,
                    tier = NoirGlassTier.CARD,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp),
                    testTag = "split_swap_button"
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapVert,
                        contentDescription = stringResource(R.string.split_screen_swap),
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.split_screen_swap),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }

                // Drag handle indicator
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.textSecondary.copy(alpha = 0.45f))
                )

                NoirGlassCapsule(
                    onClick = onSplitExit,
                    tier = NoirGlassTier.DANGER,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp),
                    testTag = "split_exit_button"
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.split_screen_exit),
                        tint = colors.danger,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.split_screen_exit),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.danger
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight((1f - splitScreen.splitRatio).coerceIn(0.25f, 0.75f))
                    .border(
                        width = if (!splitScreen.activePaneIsTop) 2.dp else 0.dp,
                        color = if (!splitScreen.activePaneIsTop) colors.accent else Color.Transparent
                    )
                    .clickable { onSplitSelectPane(false) }
            ) {
                SingleWebPane(
                    tab = bottomTab,
                    bottomInsetDp = bottomInsetDp,
                    provideWebView = provideWebView,
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun SingleWebPane(
    tab: BrowserTab,
    bottomInsetDp: Int,
    provideWebView: (BrowserTab) -> WebView,
    onRetry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors

    Box(modifier = modifier.fillMaxSize()) {
        if (tab.error != null || tab.crashed) {
            PageErrorView(
                tab = tab,
                onRetry = { onRetry(tab.id) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomInsetDp.dp)
            )
        } else {
            AndroidView(
                factory = {
                    val wv = provideWebView(tab)
                    wv.tag = tab.id
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv
                },
                update = { view ->
                    if (view.tag != tab.id) {
                        val desired = provideWebView(tab)
                        desired.tag = tab.id
                        if (view !== desired) {
                            val parent = view.parent as? ViewGroup
                            if (parent != null) {
                                val idx = parent.indexOfChild(view)
                                (desired.parent as? ViewGroup)?.removeView(desired)
                                parent.removeViewAt(idx)
                                parent.addView(desired, idx)
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomInsetDp.dp)
            )
        }

        // Thin loading progress bar at top edge
        if (tab.isLoading && tab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { tab.progress / 100f },
                color = if (tab.isPrivate) colors.privateInk else colors.accent,
                trackColor = colors.border.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun FindInPageBar(
    state: FindInPageState,
    onQueryChange: (String) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onClose: () -> Unit
) {
    val colors = PothTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(22.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        TextField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.find_placeholder), fontSize = 14.sp) },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.accent
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("find_in_page_input")
        )
        Text(
            text = if (state.totalMatches > 0) "${state.activeOrdinal + 1}/${state.totalMatches}"
            else stringResource(R.string.find_no_match),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        IconButton(onClick = onPrev) {
            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous", tint = colors.textPrimary)
        }
        IconButton(onClick = onNext) {
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Next", tint = colors.textPrimary)
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.msg_close), tint = colors.textSecondary)
        }
    }
}

@Composable
private fun PageErrorView(
    tab: BrowserTab,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val kind = tab.error?.kind
    val isOffline = kind == PageErrorKind.NO_INTERNET

    val titleRes = when {
        tab.crashed -> R.string.crash_title
        isOffline -> R.string.error_no_internet_title
        kind == PageErrorKind.TIMEOUT -> R.string.error_timeout_title
        kind == PageErrorKind.HOST_NOT_FOUND -> R.string.error_host_title
        kind == PageErrorKind.SSL -> R.string.error_ssl_title
        else -> R.string.error_title
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .background(colors.bg)
            .padding(28.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(68.dp)
                .noirGlassSurface(tier = NoirGlassTier.DANGER, shape = CircleShape)
        ) {
            Icon(
                imageVector = if (isOffline) Icons.Outlined.WifiOff else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = colors.danger,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (isOffline) stringResource(R.string.no_internet_auto_reload)
            else if (tab.crashed) stringResource(R.string.crash_desc)
            else UrlUtils.displayDomain(tab.error?.url ?: tab.url),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(22.dp))
        NoirGlassPrimaryButton(onClick = onRetry, testTag = "page_error_retry_button") {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.error_retry), fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Fullscreen video overlay with gesture controls:
 * - Vertical drag on LEFT half adjusts screen brightness
 * - Vertical drag on RIGHT half adjusts media volume
 * - Double-tap LEFT half seeks -10s, RIGHT half seeks +10s
 */
@Composable
fun FullscreenVideoOverlay(
    customView: View,
    activeWebView: WebView?,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var indicatorText by remember { mutableStateOf<String?>(null) }
    var indicatorType by remember { mutableStateOf("seek") }
    var brightnessLevel by remember { mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f) }
    var seekBump by remember { mutableStateOf(0) }

    val brightnessLabel = stringResource(R.string.video_brightness)
    val volumeLabel = stringResource(R.string.video_volume)
    val seekBackLabel = stringResource(R.string.video_seek_back)
    val seekFwdLabel = stringResource(R.string.video_seek_forward)

    LaunchedEffect(seekBump, indicatorText) {
        if (indicatorText != null) {
            delay(1_000L)
            indicatorText = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    (customView.parent as? ViewGroup)?.removeView(customView)
                    addView(
                        customView,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Transparent gesture catcher over left/right edges (leaves bottom scrubber accessible!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.80f)
                .align(Alignment.TopCenter)
        ) {
            // LEFT: Brightness + double-tap -10s
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = {
                            activeWebView?.let { SafeWebViewFactory.seekActiveVideoBy(it, -10) }
                            indicatorType = "back"
                            indicatorText = seekBackLabel
                            seekBump++
                        })
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { _, dragAmount ->
                            val delta = -dragAmount.y / 600f
                            brightnessLevel = (brightnessLevel + delta).coerceIn(0.05f, 1.0f)
                            activity?.window?.let { win ->
                                val lp = win.attributes
                                lp.screenBrightness = brightnessLevel
                                win.attributes = lp
                            }
                            indicatorType = "brightness"
                            indicatorText = "$brightnessLabel ${(brightnessLevel * 100).toInt()}%"
                        }
                    }
            )

            // RIGHT: Volume + double-tap +10s
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = {
                            activeWebView?.let { SafeWebViewFactory.seekActiveVideoBy(it, 10) }
                            indicatorType = "fwd"
                            indicatorText = seekFwdLabel
                            seekBump++
                        })
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { _, dragAmount ->
                            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            if (dragAmount.y < -18f) {
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (currentVol + 1).coerceAtMost(maxVolume), 0)
                            } else if (dragAmount.y > 18f) {
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (currentVol - 1).coerceAtLeast(0), 0)
                            }
                            val pct = (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) * 100) / maxVolume
                            indicatorType = "volume"
                            indicatorText = "$volumeLabel $pct%"
                        }
                    }
            )
        }

        // Live gesture HUD pill
        AnimatedVisibility(
            visible = indicatorText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = when (indicatorType) {
                        "brightness" -> Icons.Outlined.BrightnessMedium
                        "volume" -> Icons.Outlined.VolumeUp
                        "back" -> Icons.Rounded.Replay10
                        else -> Icons.Rounded.Forward10
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = indicatorText.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        // Exit fullscreen pill button
        IconButton(
            onClick = onExitFullscreen,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.50f))
        ) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.msg_close), tint = Color.White)
        }
    }
}
