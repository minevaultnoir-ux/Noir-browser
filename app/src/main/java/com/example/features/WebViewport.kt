package com.example.features

import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.core.FindBarState
import com.example.core.PageErrorKind
import com.example.core.TabSnapshot
import com.example.design.GlassTone
import com.example.design.LiquidGlassButton
import com.example.design.Vela
import com.example.design.VelaMotion
import com.example.design.VelaSharedKeys
import com.example.design.liquidGlass
import com.example.design.velaPressScale
import com.example.design.velaSharedBounds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebViewport(
    tab: TabSnapshot,
    findBar: FindBarState,
    provideWebView: (TabSnapshot) -> WebView,
    onRefresh: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: () -> Unit,
    onFindPrev: () -> Unit,
    onFindClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Vela.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .velaSharedBounds(VelaSharedKeys.tabCard(tab.id), cornerRadiusDp = 0f)
            .background(colors.canvas)
    ) {
        if (tab.errorKind != null) {
            PageErrorView(
                kind = tab.errorKind,
                details = tab.errorMessage,
                onRetry = onRefresh,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PullToRefreshBox(
                isRefreshing = tab.isLoading && tab.progress in 1..40,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize().statusBarsPadding()
            ) {
                AndroidView(
                    factory = {
                        provideWebView(tab).apply {
                            (parent as? ViewGroup)?.removeView(this)
                        }
                    },
                    update = { view ->
                        val desired = provideWebView(tab)
                        if (view !== desired) {
                            (desired.parent as? ViewGroup)?.removeView(desired)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Find on Page floating top bar with liquid-morph entrance
        val reduceMotion = Vela.capabilities.reduceMotion
        AnimatedVisibility(
            visible = findBar.visible,
            enter = if (reduceMotion) {
                fadeIn(tween(VelaMotion.REDUCED_DURATION_MS))
            } else {
                slideInVertically(VelaMotion.liquidSpring()) { -it } +
                    scaleIn(initialScale = 0.92f, animationSpec = VelaMotion.liquidSpring()) +
                    fadeIn(tween(160))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(VelaMotion.REDUCED_DURATION_MS))
            } else {
                slideOutVertically(VelaMotion.snappySpring()) { -it } +
                    scaleOut(targetScale = 0.92f) +
                    fadeOut(tween(120))
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .liquidGlass(tone = GlassTone.CHROME, shape = CircleShape, elevation = 12.dp, borderWidth = 1.1.dp)
                    .padding(start = 16.dp, end = 6.dp)
                    .testTag("find_in_page_bar")
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (findBar.query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.find_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    }
                    BasicTextField(
                        value = findBar.query,
                        onValueChange = onFindQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth().testTag("find_query_input")
                    )
                }
                if (findBar.totalMatches > 0) {
                    Text(
                        text = "${findBar.activeMatch + 1}/${findBar.totalMatches}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                val prevInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .velaPressScale(prevInteraction, pressedScale = 0.86f)
                        .clip(CircleShape)
                        .clickable(interactionSource = prevInteraction, indication = null) { onFindPrev() }
                ) {
                    Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = stringResource(R.string.find_prev), tint = colors.ink, modifier = Modifier.size(20.dp))
                }
                val nextInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .velaPressScale(nextInteraction, pressedScale = 0.86f)
                        .clip(CircleShape)
                        .clickable(interactionSource = nextInteraction, indication = null) { onFindNext() }
                ) {
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = stringResource(R.string.find_next), tint = colors.ink, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = stringResource(R.string.find_done),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onFindClose() }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun PageErrorView(
    kind: PageErrorKind,
    details: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Vela.colors
    val title = when (kind) {
        PageErrorKind.OFFLINE -> R.string.error_offline_title
        PageErrorKind.CRASHED -> R.string.error_crash_title
        PageErrorKind.LOAD_FAILED -> R.string.error_page_title
    }
    val body = when (kind) {
        PageErrorKind.OFFLINE -> stringResource(R.string.error_offline_body)
        PageErrorKind.CRASHED -> stringResource(R.string.error_crash_body)
        PageErrorKind.LOAD_FAILED -> details.ifBlank { stringResource(R.string.error_offline_body) }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(horizontal = 32.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(68.dp)
                .liquidGlass(tone = GlassTone.CHROME, shape = CircleShape, elevation = 10.dp, accentRim = colors.accent.copy(alpha = 0.35f))
        ) {
            Icon(
                imageVector = if (kind == PageErrorKind.OFFLINE) Icons.Outlined.WifiOff else Icons.Outlined.Refresh,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        LiquidGlassButton(
            text = stringResource(R.string.error_retry),
            onClick = onRetry,
            primary = true,
            testTag = "error_retry_button"
        )
    }
}
