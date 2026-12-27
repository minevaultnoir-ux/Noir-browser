package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UrlUtils
import com.example.ui.state.BrowserTab
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface
import kotlin.math.abs

/**
 * iOS Safari-inspired 2-column visual Tab Grid Switcher inside NOIR Liquid Glass cards.
 * Each card displays a tinted monogram preview canvas, site header, active emerald halo,
 * and top-right close badge with a 48dp accessible touch target.
 */
@Composable
fun OpenPagesScreen(
    tabs: List<BrowserTab>,
    activeTabId: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onOpenNewPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val backdropBrush = remember(colors.isDark, colors.bg) {
        if (colors.isDark) {
            Brush.verticalGradient(listOf(Color(0xFF171B20), Color(0xFF101317)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFF6F9F8), Color(0xFFECF1EF)))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush)
            .statusBarsPadding()
            .testTag("open_pages_screen")
    ) {
        // Safari-style header with floating count capsule
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.pages_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = colors.textPrimary
            )
            if (tabs.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .noirGlassSurface(
                            tier = NoirGlassTier.ACCENT,
                            shape = RoundedCornerShape(999.dp),
                            elevationOverride = 2.dp
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pages_count_format, tabs.size),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent
                    )
                }
            }
        }

        // Visual 2-column (adaptive 3-column on tablets) Tab Grid
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (tabs.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(30.dp))
                            .padding(horizontal = 36.dp, vertical = 32.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(62.dp)
                                .noirGlassSurface(tier = NoirGlassTier.ACCENT, shape = CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.pages_empty),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .align(Alignment.TopCenter)
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        SafariTabGridCard(
                            tab = tab,
                            isActive = tab.id == activeTabId,
                            onSelect = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        // Bottom floating luminous "+ Open new page" capsule
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            NoirGlassPrimaryButton(
                onClick = onOpenNewPage,
                height = 54.dp,
                testTag = "open_new_page_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pages_new_button),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun SafariTabGridCard(
    tab: BrowserTab,
    isActive: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "safari_tab_grid_scale"
    )
    val domain = UrlUtils.displayDomain(tab.url).ifBlank { tab.url }
    val monogram = domain.removePrefix("www.").firstOrNull()?.uppercaseChar()?.toString() ?: "N"
    val previewAccent = remember(domain, tab.isPrivate, colors.isDark) {
        if (tab.isPrivate) {
            colors.privateInk
        } else {
            val palette = if (colors.isDark) {
                listOf(Color(0xFF4CC29E), Color(0xFF7FB3FF), Color(0xFFE8B45E), Color(0xFFBA8AF8), Color(0xFFFF8E80))
            } else {
                listOf(Color(0xFF0B7A5B), Color(0xFF1A73E8), Color(0xFFB06000), Color(0xFF6A3CC8), Color(0xFFC23932))
            }
            palette[abs(domain.hashCode()) % palette.size]
        }
    }
    val cardTier = when {
        tab.isPrivate -> NoirGlassTier.PRIVATE
        isActive -> NoirGlassTier.OVERLAY
        else -> NoirGlassTier.CARD
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.84f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .noirGlassSurface(
                tier = cardTier,
                shape = RoundedCornerShape(24.dp),
                borderOverride = when {
                    isActive && tab.isPrivate -> colors.privateInk
                    isActive -> colors.accent
                    else -> null
                },
                elevationOverride = if (isActive) 8.dp else 4.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onSelect
            )
            .testTag("tab_item_${tab.id}")
    ) {
        // Card top chrome bar (mini Safari header + circular close badge)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 2.dp)
        ) {
            Icon(
                imageVector = if (tab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                contentDescription = null,
                tint = previewAccent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = domain,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clickable(onClick = onClose)
                    .testTag("tab_close_${tab.id}")
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.dangerSoft.copy(alpha = if (colors.isDark) 0.9f else 0.95f),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.pages_close),
                            tint = colors.danger,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Visual preview card canvas (clean tinted gradient + crisp site monogram + title)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            previewAccent.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                            previewAccent.copy(alpha = if (colors.isDark) 0.06f else 0.04f)
                        )
                    )
                )
                .padding(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(previewAccent.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = monogram,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = previewAccent
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = tab.title.ifBlank { domain },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (tab.isPrivate) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.pages_private_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.privateInk
                    )
                }
            }
        }
    }
}
