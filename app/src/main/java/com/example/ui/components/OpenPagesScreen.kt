package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ProjectSpaceEntity
import com.example.data.TabGroupEntity
import com.example.data.UrlUtils
import com.example.ui.state.BrowserTab
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface

/**
 * Safari-style 2-column Tab Switcher:
 * - Captured WebView preview thumbnails
 * - Blue border on active tab, X button, swipe-to-close (pinned cannot be swiped away)
 * - Long press: Pin, Move to group, Copy link, Close
 * - Groups filter chips + Manage Groups button
 * - Recently closed (last 20), Close all (confirm, keep pinned), Private, Space switcher
 */
@Composable
fun OpenPagesScreen(
    tabs: List<BrowserTab>,
    tabGroups: List<TabGroupEntity>,
    activeTabId: String?,
    currentSpace: ProjectSpaceEntity?,
    closedTabsCount: Int,
    getThumbnail: (String) -> Bitmap?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onTogglePinTab: (String) -> Unit,
    onMoveToGroup: (BrowserTab) -> Unit,
    onManageGroups: () -> Unit,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onCloseAllKeepPinned: () -> Unit,
    onOpenSpaces: () -> Unit,
    onOpenClosedTabs: () -> Unit,
    onLinkCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    var selectedGroupFilter by remember { mutableStateOf("") } // "" = All, "__private__" = Private
    val spaceGroups = remember(tabGroups, currentSpace) {
        tabGroups.filter { it.spaceId == (currentSpace?.id ?: "default") }
    }

    val filteredTabs = remember(tabs, selectedGroupFilter) {
        val base = when (selectedGroupFilter) {
            "" -> tabs
            "__private__" -> tabs.filter { it.isPrivate }
            else -> tabs.filter { !it.isPrivate && it.groupName == selectedGroupFilter }
        }
        base.sortedWith(compareByDescending<BrowserTab> { it.isPinned }.thenByDescending { it.lastUsedAt })
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).weight(1f)) {
            // Header row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.pages_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.pages_count_format, filteredTabs.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }

                NoirGlassCapsule(
                    onClick = onOpenSpaces,
                    tier = NoirGlassTier.CARD,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.height(48.dp),
                    testTag = "tabs_space_switcher_chip"
                ) {
                    val dotColor = currentSpace?.let { Color(it.colorHex) } ?: colors.accent
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = currentSpace?.name ?: stringResource(R.string.spaces_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quick filter & group row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    NoirGlassCapsule(
                        onClick = { selectedGroupFilter = "" },
                        tier = if (selectedGroupFilter == "") NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp),
                        testTag = "tabs_filter_all"
                    ) {
                        Text(
                            text = stringResource(R.string.tabs_group_all),
                            color = if (selectedGroupFilter == "") colors.accent else colors.textPrimary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                item {
                    NoirGlassCapsule(
                        onClick = onNewPrivateTab,
                        tier = NoirGlassTier.PRIVATE,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp),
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
                            color = colors.privateInk,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                items(spaceGroups, key = { it.id }) { grp ->
                    val selected = selectedGroupFilter == grp.name
                    NoirGlassCapsule(
                        onClick = { selectedGroupFilter = if (selected) "" else grp.name },
                        tier = if (selected) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = if (selected) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = grp.name,
                            color = if (selected) colors.accent else colors.textPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
                item {
                    NoirGlassCapsule(
                        onClick = onManageGroups,
                        tier = NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp),
                        testTag = "tabs_manage_groups_button"
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.tabs_groups_title),
                            color = colors.accent,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Secondary actions: Recently closed (20) | Close all
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (closedTabsCount > 0) {
                    NoirGlassCapsule(
                        onClick = onOpenClosedTabs,
                        tier = NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp),
                        testTag = "tabs_recent_closed_button"
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${stringResource(R.string.closed_tabs_title)} ($closedTabsCount)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (filteredTabs.any { !it.isPinned }) {
                    NoirGlassCapsule(
                        onClick = onCloseAllKeepPinned,
                        tier = NoirGlassTier.DANGER,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp),
                        testTag = "tabs_close_all_button"
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = colors.danger, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tab_close_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.danger
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (filteredTabs.isEmpty()) {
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
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 170.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(filteredTabs, key = { it.id }) { tab ->
                        TabPreviewCard(
                            tab = tab,
                            thumbnail = getThumbnail(tab.id),
                            isActive = tab.id == activeTabId,
                            onClick = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) },
                            onTogglePin = { onTogglePinTab(tab.id) },
                            onMoveToGroup = { onMoveToGroup(tab) },
                            onLinkCopied = onLinkCopied
                        )
                    }
                }
            }
        }

        // Floating New Tab pill
        NoirGlassPrimaryButton(
            onClick = onNewTab,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .padding(bottom = 94.dp),
            testTag = "new_tab_button"
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.pages_new_button), fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabPreviewCard(
    tab: BrowserTab,
    thumbnail: Bitmap?,
    isActive: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveToGroup: () -> Unit,
    onLinkCopied: () -> Unit
) {
    val colors = PothTheme.colors
    val clipboard = LocalClipboardManager.current
    var menuExpanded by remember { mutableStateOf(false) }
    var swipeOffsetX by remember { mutableFloatStateOf(0f) }

    val borderColor = when {
        isActive -> colors.accent
        tab.isPrivate -> colors.privateInk.copy(alpha = 0.4f)
        else -> null
    }

    Box(
        modifier = Modifier
            .graphicsLayer {
                translationX = swipeOffsetX
                alpha = (1f - (kotlin.math.abs(swipeOffsetX) / 420f)).coerceIn(0.35f, 1f)
            }
            .pointerInput(tab.id, tab.isPinned) {
                if (tab.isPinned) return@pointerInput
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        swipeOffsetX += dragAmount
                    },
                    onDragCancel = { swipeOffsetX = 0f },
                    onDragEnd = {
                        if (kotlin.math.abs(swipeOffsetX) > 160f) {
                            onClose()
                        } else {
                            swipeOffsetX = 0f
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .noirGlassSurface(
                    tier = if (tab.isPrivate) NoirGlassTier.PRIVATE else NoirGlassTier.CARD,
                    shape = RoundedCornerShape(16.dp),
                    borderOverride = borderColor
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true }
                )
                .testTag("tab_card_${tab.id}")
        ) {
            // Card header: icon + title + X
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 0.dp)
            ) {
                Icon(
                    imageVector = when {
                        tab.isPrivate -> Icons.Outlined.VisibilityOff
                        tab.isPinned -> Icons.Outlined.PushPin
                        else -> Icons.Outlined.Public
                    },
                    contentDescription = null,
                    tint = when {
                        tab.isPinned -> colors.accent
                        tab.isPrivate -> colors.privateInk
                        else -> colors.textSecondary
                    },
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tab.title.ifBlank { UrlUtils.displayDomain(tab.url) },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_tab_${tab.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_tab),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Thumbnail preview box
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .padding(horizontal = 6.dp)
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
            ) {
                if (thumbnail != null && !thumbnail.isRecycled) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = tab.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Icon(
                            imageVector = if (tab.isPrivate) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                            contentDescription = null,
                            tint = colors.textSecondary.copy(alpha = 0.55f),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = UrlUtils.displayDomain(tab.url),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (tab.groupName.isNotBlank()) {
                    Text(
                        text = tab.groupName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.accent.copy(alpha = 0.90f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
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
            if (!tab.isPrivate) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tab_move_to_group)) },
                    leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onMoveToGroup()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.link_copy)) },
                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    clipboard.setText(AnnotatedString(tab.url))
                    onLinkCopied()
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
