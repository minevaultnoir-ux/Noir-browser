package com.example.ui.components

import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.PageErrorInfo
import com.example.browser.PageErrorKind
import com.example.data.UrlUtils
import com.example.ui.state.BrowserTab
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassIconButton
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface
import kotlinx.coroutines.delay

private data class ActiveMediaState(
    val present: Boolean = false,
    val playing: Boolean = false,
    val muted: Boolean = false
)

/**
 * Web page screen with unified NOIR Liquid Glass Address Bar, optional floating glass
 * Tab Capsule Strip (when 2+ tabs exist), and live HTML5 Media Glass Bar — all positioned
 * cleanly ABOVE the WebView so nothing ever obscures webpage content.
 */
@Composable
fun BrowseScreen(
    tab: BrowserTab,
    allTabs: List<BrowserTab> = listOf(tab),
    barsVisible: Boolean,
    obtainWebView: (tabId: String, url: String, isPrivate: Boolean) -> WebView,
    peekWebView: (tabId: String) -> WebView? = { null },
    onSelectTab: (String) -> Unit = {},
    onCloseTab: (String) -> Unit = {},
    onAddressTap: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onRetry: () -> Unit,
    onReloadCrashed: () -> Unit,
    onOpenExternal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val hasSecurityError = tab.error?.isSslError == true || tab.error?.isSafeBrowsing == true
    val isSecure = UrlUtils.isSecureUrl(tab.url) && !hasSecurityError

    var mediaState by remember(tab.id, tab.url) { mutableStateOf(ActiveMediaState()) }
    var mediaDismissed by remember(tab.id, tab.url) { mutableStateOf(false) }

    // Lightweight read-only HTML5 media detection for the conditional Liquid Glass Media Bar
    LaunchedEffect(tab.id, tab.url, tab.isLoading, tab.crashed) {
        if (tab.crashed || tab.error != null || !UrlUtils.isSafeHttpUrl(tab.url)) {
            mediaState = ActiveMediaState()
            return@LaunchedEffect
        }
        val script = """
            (function(){
                var els = document.querySelectorAll('video, audio');
                for (var i = 0; i < els.length; i++) {
                    var el = els[i];
                    if (!el.paused || (el.currentTime > 0 && !el.ended)) {
                        return (el.paused ? 'paused' : 'playing') + ':' + (el.muted ? '1' : '0');
                    }
                }
                return 'none';
            })();
        """.trimIndent()
        while (true) {
            val wv = peekWebView(tab.id)
            if (wv != null && !tab.isLoading) {
                runCatching {
                    wv.evaluateJavascript(script) { raw ->
                        val value = raw?.trim('"') ?: "none"
                        mediaState = when {
                            value.startsWith("playing:") -> ActiveMediaState(true, true, value.endsWith(":1"))
                            value.startsWith("paused:") -> ActiveMediaState(true, false, value.endsWith(":1"))
                            else -> ActiveMediaState()
                        }
                    }
                }
            }
            delay(2500L)
        }
    }

    fun toggleMediaPlay() {
        val wv = peekWebView(tab.id) ?: return
        val js = """
            (function(){
                var els = document.querySelectorAll('video, audio');
                for (var i = 0; i < els.length; i++) {
                    var el = els[i];
                    if (!el.paused || (el.currentTime > 0 && !el.ended)) {
                        if (el.paused) { el.play(); return 'playing:' + (el.muted ? '1' : '0'); }
                        else { el.pause(); return 'paused:' + (el.muted ? '1' : '0'); }
                    }
                }
                return 'none';
            })();
        """.trimIndent()
        runCatching {
            wv.evaluateJavascript(js) { raw ->
                val value = raw?.trim('"') ?: "none"
                mediaState = when {
                    value.startsWith("playing:") -> ActiveMediaState(true, true, value.endsWith(":1"))
                    value.startsWith("paused:") -> ActiveMediaState(true, false, value.endsWith(":1"))
                    else -> mediaState
                }
            }
        }
    }

    fun toggleMediaMute() {
        val wv = peekWebView(tab.id) ?: return
        val js = """
            (function(){
                var els = document.querySelectorAll('video, audio');
                for (var i = 0; i < els.length; i++) {
                    var el = els[i];
                    if (!el.paused || (el.currentTime > 0 && !el.ended)) {
                        el.muted = !el.muted;
                        return (el.paused ? 'paused' : 'playing') + ':' + (el.muted ? '1' : '0');
                    }
                }
                return 'none';
            })();
        """.trimIndent()
        runCatching {
            wv.evaluateJavascript(js) { raw ->
                val value = raw?.trim('"') ?: "none"
                mediaState = when {
                    value.startsWith("playing:") -> ActiveMediaState(true, true, value.endsWith(":1"))
                    value.startsWith("paused:") -> ActiveMediaState(true, false, value.endsWith(":1"))
                    else -> mediaState
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (tab.isPrivate) colors.privateBg else colors.bg)
            .statusBarsPadding()
            .testTag("browse_screen")
    ) {
        // Slim Liquid Glass Address Bar + Toolbar Capsules + optional Tab Capsule Strip
        AnimatedVisibility(
            visible = barsVisible || tab.isLoading || tab.error != null || tab.crashed,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (tab.isPrivate) colors.privateBg else colors.bg)
                    .padding(top = 6.dp, bottom = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                ) {
                    // Safari-inspired unified Liquid Glass Address Capsule (centered domain + integrated reload)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .noirGlassSurface(
                                tier = if (tab.isPrivate) NoirGlassTier.PRIVATE else NoirGlassTier.BAR,
                                shape = RoundedCornerShape(999.dp),
                                borderOverride = if (hasSecurityError) colors.danger else null,
                                elevationOverride = 6.dp
                            )
                            .clickable(onClick = onAddressTap)
                            .testTag("address_bar")
                    ) {
                        // Centered lock + domain
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 52.dp)
                        ) {
                            if (tab.isPrivate) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = stringResource(R.string.pages_private_label),
                                    tint = colors.privateInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Icon(
                                imageVector = if (isSecure) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = stringResource(
                                    if (isSecure) R.string.cd_secure_lock else R.string.cd_insecure_lock
                                ),
                                tint = if (isSecure) colors.accent else colors.danger,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = UrlUtils.displayDomain(tab.url),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Integrated trailing Reload / Stop icon (48dp touch target)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onReloadOrStop)
                                .testTag("address_reload_button")
                        ) {
                            Icon(
                                imageVector = if (tab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                contentDescription = stringResource(
                                    if (tab.isLoading) R.string.cd_stop_loading else R.string.cd_reload_page
                                ),
                                tint = colors.textPrimary.copy(alpha = 0.82f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Contextual Forward glass capsule (only shown when forward history exists)
                    if (tab.canGoForward) {
                        NoirGlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.cd_forward_page),
                            onClick = onForward,
                            tier = if (tab.isPrivate) NoirGlassTier.PRIVATE else NoirGlassTier.BAR,
                            visualSize = 42.dp,
                            iconSize = 20.dp,
                            testTag = "address_forward_button"
                        )
                    }
                }

                // Individual floating glass tab capsules when 2+ tabs are open
                AnimatedVisibility(
                    visible = allTabs.size >= 2,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("glass_tab_strip")
                    ) {
                        allTabs.forEach { t ->
                            val isCurrent = t.id == tab.id
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .height(38.dp)
                                    .widthIn(min = 96.dp, max = 180.dp)
                                    .noirGlassSurface(
                                        tier = when {
                                            t.isPrivate -> NoirGlassTier.PRIVATE
                                            isCurrent -> NoirGlassTier.ACCENT
                                            else -> NoirGlassTier.CARD
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        elevationOverride = if (isCurrent) 4.dp else 2.dp
                                    )
                                    .clickable { onSelectTab(t.id) }
                                    .padding(start = 11.dp, end = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (t.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = when {
                                        t.isPrivate -> colors.privateInk
                                        isCurrent -> colors.accent
                                        else -> colors.textSecondary
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = t.title.ifBlank { UrlUtils.displayDomain(t.url) },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isCurrent && !t.isPrivate) colors.accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable { onCloseTab(t.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_close_tab),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Conditional Liquid Glass Media Bar (real HTML5 video/audio control above the page)
        AnimatedVisibility(
            visible = mediaState.present && !mediaDismissed && !tab.crashed && tab.error == null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .noirGlassSurface(tier = NoirGlassTier.ACCENT, shape = RoundedCornerShape(999.dp), elevationOverride = 4.dp)
                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    .testTag("media_glass_bar")
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (mediaState.playing) R.string.media_now_playing else R.string.media_paused
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                NoirGlassIconButton(
                    icon = if (mediaState.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (mediaState.playing) R.string.cd_media_pause else R.string.cd_media_play
                    ),
                    onClick = { toggleMediaPlay() },
                    tier = NoirGlassTier.BAR,
                    tint = colors.accent,
                    visualSize = 36.dp,
                    iconSize = 18.dp,
                    testTag = "media_play_pause"
                )
                NoirGlassIconButton(
                    icon = if (mediaState.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(
                        if (mediaState.muted) R.string.cd_media_unmute else R.string.cd_media_mute
                    ),
                    onClick = { toggleMediaMute() },
                    tier = NoirGlassTier.BAR,
                    visualSize = 36.dp,
                    iconSize = 18.dp,
                    testTag = "media_mute_toggle"
                )
                NoirGlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_media_dismiss),
                    onClick = { mediaDismissed = true },
                    tier = NoirGlassTier.BAR,
                    tint = colors.textSecondary,
                    visualSize = 34.dp,
                    iconSize = 16.dp
                )
            }
        }

        // Thin luminous loading progress bar
        if (tab.isLoading || tab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { (tab.progress.coerceIn(5, 100)) / 100f },
                color = if (tab.isPrivate) colors.privateInk else colors.accent,
                trackColor = if (tab.isPrivate) colors.privateBg else colors.accentSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .testTag("page_progress_bar")
            )
        }

        // Actual WebView container — zero floating UI on top of it
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (!tab.crashed) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            val wv = obtainWebView(tab.id, tab.url, tab.isPrivate)
                            (wv.parent as? ViewGroup)?.removeView(wv)
                            addView(
                                wv,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            tag = tab.id
                        }
                    },
                    update = { container ->
                        if (container.tag != tab.id || container.childCount == 0) {
                            container.removeAllViews()
                            val wv = obtainWebView(tab.id, tab.url, tab.isPrivate)
                            (wv.parent as? ViewGroup)?.removeView(wv)
                            container.addView(
                                wv,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            container.tag = tab.id
                        }
                    },
                    onRelease = { container ->
                        container.removeAllViews()
                        container.tag = null
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            tab.error?.let { error ->
                WebErrorView(
                    error = error,
                    onRetry = onRetry,
                    onOpenExternal = { onOpenExternal(error.url) }
                )
            }

            if (tab.crashed) {
                CrashRecoveryView(onReload = onReloadCrashed)
            }
        }
    }
}

@Composable
private fun WebErrorView(
    error: PageErrorInfo,
    onRetry: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val colors = PothTheme.colors
    val isSecurityBlock = error.isSslError || error.isSafeBrowsing ||
        error.kind == PageErrorKind.SSL || error.kind == PageErrorKind.SAFE_BROWSING

    val icon = when {
        isSecurityBlock -> Icons.Rounded.GppBad
        error.kind == PageErrorKind.NO_INTERNET -> Icons.Rounded.WifiOff
        else -> Icons.Rounded.ErrorOutline
    }

    val titleRes = when {
        error.isSslError || error.kind == PageErrorKind.SSL -> R.string.error_ssl_title
        error.isSafeBrowsing || error.kind == PageErrorKind.SAFE_BROWSING -> R.string.error_safe_browsing_title
        error.kind == PageErrorKind.NO_INTERNET -> R.string.error_no_internet_title
        error.kind == PageErrorKind.TIMEOUT -> R.string.error_timeout_title
        error.kind == PageErrorKind.HOST_NOT_FOUND -> R.string.error_host_title
        else -> R.string.error_title
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .clickable(enabled = true, onClick = {})
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(30.dp))
                .padding(28.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSecurityBlock) colors.danger else colors.textSecondary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = UrlUtils.displayDomain(error.url),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(22.dp))
            NoirGlassPrimaryButton(
                onClick = onRetry,
                height = 52.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.error_retry),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
            if (!isSecurityBlock && error.kind != PageErrorKind.NO_INTERNET && UrlUtils.isSafeHttpUrl(error.url)) {
                Spacer(modifier = Modifier.height(12.dp))
                NoirGlassCapsule(
                    onClick = onOpenExternal,
                    tier = NoirGlassTier.CARD,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = stringResource(R.string.error_open_browser),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun CrashRecoveryView(onReload: () -> Unit) {
    val colors = PothTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .clickable(enabled = true, onClick = {})
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(30.dp))
                .padding(28.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.crash_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.crash_desc),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            NoirGlassPrimaryButton(
                onClick = onReload,
                height = 52.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.error_retry),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
        }
    }
}
