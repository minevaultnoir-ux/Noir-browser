package com.example.ui.components

import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.PageErrorInfo
import com.example.browser.PageErrorKind
import com.example.data.UrlUtils
import com.example.ui.state.BrowserTab
import com.example.ui.theme.PothTheme

/**
 * Web page screen with a slim address bar ABOVE the web page (nothing floats over the page),
 * a thin progress bar while loading, and clean hide-on-scroll-down / show-on-scroll-up behavior.
 */
@Composable
fun BrowseScreen(
    tab: BrowserTab,
    barsVisible: Boolean,
    obtainWebView: (tabId: String, url: String, isPrivate: Boolean) -> WebView,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .testTag("browse_screen")
    ) {
        // Slim address bar ABOVE the web page (never overlaid)
        AnimatedVisibility(
            visible = barsVisible || tab.isLoading || tab.error != null || tab.crashed,
            enter = expandVertically(expandFrom = Alignment.Top),
            exit = shrinkVertically(shrinkTowards = Alignment.Top)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (tab.isPrivate) colors.privateBg else colors.bg)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (tab.isPrivate) colors.bg.copy(alpha = 0.8f) else colors.surface,
                        border = BorderStroke(1.dp, if (hasSecurityError) colors.danger else colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(onClick = onAddressTap)
                            .testTag("address_bar")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = if (isSecure) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = stringResource(
                                    if (isSecure) R.string.cd_secure_lock else R.string.cd_insecure_lock
                                ),
                                tint = if (isSecure) colors.accent else colors.danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = UrlUtils.displayDomain(tab.url),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (tab.isPrivate) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = stringResource(R.string.pages_private_label),
                                    tint = colors.privateInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Show Forward only when forward history exists so normal UI stays uncluttered
                    if (tab.canGoForward) {
                        IconButton(
                            onClick = onForward,
                            modifier = Modifier.testTag("address_forward_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(R.string.cd_forward_page),
                                tint = colors.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    IconButton(
                        onClick = onReloadOrStop,
                        modifier = Modifier.testTag("address_reload_button")
                    ) {
                        Icon(
                            imageVector = if (tab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                            contentDescription = stringResource(
                                if (tab.isLoading) R.string.cd_stop_loading else R.string.cd_reload_page
                            ),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                HorizontalDivider(color = colors.border, thickness = 1.dp)
            }
        }

        // Thin progress bar while loading (never leave a blank screen without it)
        if (tab.isLoading || tab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { (tab.progress.coerceIn(5, 100)) / 100f },
                color = colors.accent,
                trackColor = colors.accentSoft,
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
                        // Detach without destroying so pooled WebView preserves state and avoids parent leaks
                        container.removeAllViews()
                        container.tag = null
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Friendly error screen (blocks click-through to WebView underneath)
            tab.error?.let { error ->
                WebErrorView(
                    error = error,
                    onRetry = onRetry,
                    onOpenExternal = { onOpenExternal(error.url) }
                )
            }

            // Crash recovery view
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
            .padding(28.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.error_retry),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
            }
            if (!isSecurityBlock && error.kind != PageErrorKind.NO_INTERNET && UrlUtils.isSafeHttpUrl(error.url)) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenExternal,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text(
                        text = stringResource(R.string.error_open_browser),
                        style = MaterialTheme.typography.titleSmall,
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
            .padding(28.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
            Button(
                onClick = onReload,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Text(
                    text = stringResource(R.string.error_retry),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
            }
        }
    }
}
