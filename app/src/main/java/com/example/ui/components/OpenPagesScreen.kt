package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ProjectSpaceEntity
import com.example.data.UrlUtils
import com.example.ui.state.BrowserTab
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface

/**
 * Upgraded Open Pages (Tabs) screen:
 * - Current Space chip with 1-tap switcher
 * - "Private" button for isolated private tabs
 * - Pinned tabs always first with Pin indicator
 * - Long-press menu (Pin/Unpin, Split screen, Close)
 * - "Close all" keeping pinned tabs intact
 * - Recently closed tabs button (last 20)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OpenPagesScreen(
    tabs: List<BrowserTab>,
    activeTabId: String?,
    currentSpace: ProjectSpaceEntity?,
    closedTabsCount: Int,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onTogglePinTab: (String) -> Unit,
    onSplitTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onCloseAllKeepPinned: () -> Unit,
    onOpenSpaces: () -> Unit,
    onOpenClosedTabs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val sortedTabs = remember(tabs) {
        tabs.sortedWith(compareByDescending<BrowserTab> { it.isPinned }.thenByDescending { it.lastUsedAt })
    }

    val bgBrush = remember(colors.isDark) {
        if (colors.isDark) Brush.verticalGradient(listOf(Color(0xFF17211F), colors.bg))
        else Brush.verticalGradient(listOf(Color(0xFFEDF6F3), colors.bg))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp).weight(1f)) {
            // Header row: Space chip + title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.pages_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.pages_count_format, sortedTabs.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                NoirGlassCapsule(
                    onClick = onOpenSpaces,
                    tier = NoirGlassTier.ACCENT,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.height(42.dp),
                    testTag = "tabs_space_switcher_chip"
                ) {
                    val dotColor = currentSpace?.let { Color(it.colorHex) } ?: colors.accent
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = currentSpace?.name ?: stringResource(R.string.spaces_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Quick action chips row: Private | Closed (20) | Close all
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                NoirGlassCapsule(
                    onClick = onNewPrivateTab,
                    tier = NoirGlassTier.PRIVATE,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.height(44.dp),
                    testTag = "tabs_private_button"
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        tint = colors.privateInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pages_private_label),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = colors.privateInk
                    )
                }

                if (closedTabsCount > 0) {
                    NoirGlassCapsule(
                        onClick = onOpenClosedTabs,
                        tier = NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(44.dp),
                        testTag = "tabs_recent_closed_button"
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = closedTabsCount.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            color = colors.textPrimary
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                if (sortedTabs.any { !it.isPinned }) {
                    NoirGlassCapsule(
                        onClick = onCloseAllKeepPinned,
                        tier = NoirGlassTier.DANGER,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(44.dp),
                        testTag = "tabs_close_all_button"
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tab_close_all),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            color = colors.danger
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (sortedTabs.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.pages_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 170.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(sortedTabs, key = { it.id }) { tab ->
                        TabRowCard(
                            tab = tab,
                            isActive = tab.id == activeTabId,
                            onClick = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) },
                            onTogglePin = { onTogglePinTab(tab.id) },
                            onSplit = { onSplitTab(tab.id) }
                        )
                    }
                }
            }
        }

        // New tab floating pill positioned safely above bottom Liquid bar
        NoirGlassPrimaryButton(
            onClick = onNewTab,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .padding(bottom = 96.dp),
            testTag = "new_tab_button"
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.pages_new_button), fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabRowCard(
    tab: BrowserTab,
    isActive: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit,
    onTogglePin: () -> Unit,
    onSplit: () -> Unit
) {
    val colors = PothTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    val tier = when {
        tab.isPrivate -> NoirGlassTier.PRIVATE
        isActive -> NoirGlassTier.ACCENT
        else -> NoirGlassTier.CARD
    }

    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .noirGlassSurface(
                    tier = tier,
                    shape = RoundedCornerShape(20.dp),
                    borderOverride = if (isActive) (if (tab.isPrivate) colors.privateInk else colors.accent).copy(alpha = 0.55f) else null
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true }
                )
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                .testTag("tab_card_${tab.id}")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            tab.isPrivate -> colors.privateInk.copy(alpha = 0.16f)
                            tab.isPinned -> colors.accent.copy(alpha = 0.20f)
                            else -> colors.accentSoft
                        }
                    )
            ) {
                Icon(
                    imageVector = when {
                        tab.isPrivate -> Icons.Outlined.VisibilityOff
                        tab.isPinned -> Icons.Rounded.PushPin
                        else -> Icons.Outlined.Splitscreen
                    },
                    contentDescription = null,
                    tint = if (tab.isPrivate) colors.privateInk else colors.accent,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tab.title.ifBlank { UrlUtils.displayDomain(tab.url) },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tab.isPinned) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tab_pinned_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                    }
                }
                Text(
                    text = UrlUtils.displayDomain(tab.url),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_tab_${tab.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_close_tab),
                    tint = colors.textSecondary
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(if (tab.isPinned) R.string.tab_unpin else R.string.tab_pin)) },
                leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.split_screen_pick_second)) },
                leadingIcon = { Icon(Icons.Outlined.Splitscreen, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onSplit()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.pages_close)) },
                leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onClose()
                }
            )
        }
    }
}
