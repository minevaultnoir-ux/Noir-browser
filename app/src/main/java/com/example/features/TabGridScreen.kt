package com.example.features

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.TabGroupRecord
import com.example.core.TabSnapshot
import com.example.design.GlassIconButton
import com.example.design.GlassTone
import com.example.design.LiquidGlassMenu
import com.example.design.LiquidGlassMenuItem
import com.example.design.Vela
import com.example.design.VelaLogoMark
import com.example.design.VelaSharedKeys
import com.example.design.liquidGlass
import com.example.design.rubberBandOverscroll
import com.example.design.velaPressScale
import com.example.design.velaPressTilt
import com.example.design.velaScrollDepth
import com.example.design.velaSharedBounds

/**
 * Safari Tab Overview:
 * - Horizontal Tab Groups pill bar + Private switcher
 * - 2-column preview cards with blue border on active, pin indicator, close button, long-press context menu
 * - Floating bottom capsule: + New Tab, Close All, Done
 */
@Composable
fun TabGridScreen(
    tabs: List<TabSnapshot>,
    activeTabId: String?,
    groups: List<TabGroupRecord>,
    activeGroupId: String,
    isPrivate: Boolean,
    thumbnailFor: (String) -> Bitmap?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onCopyLink: (String) -> Unit,
    onMoveTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onSelectGroup: (String) -> Unit,
    onCreateGroup: () -> Unit,
    onRenameGroup: (TabGroupRecord) -> Unit,
    onDeleteGroup: (TabGroupRecord) -> Unit,
    onTogglePrivate: (Boolean) -> Unit,
    onCloseAll: () -> Unit,
    onDone: () -> Unit
) {
    val colors = Vela.colors
    val accent = if (isPrivate) colors.privateAccent else colors.accent
    val bg = if (isPrivate) colors.privateCanvas else colors.canvas

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .testTag("tab_grid_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            // Top bar: Title + Private toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (isPrivate) stringResource(R.string.tabs_private) else stringResource(R.string.tabs_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.ink
                )
                val privInteraction = remember { MutableInteractionSource() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(48.dp)
                        .velaPressScale(privInteraction, pressedScale = 0.94f)
                        .liquidGlass(
                            tone = if (isPrivate) GlassTone.PRIVATE else GlassTone.CHROME,
                            shape = CircleShape,
                            elevation = 8.dp,
                            borderWidth = if (isPrivate) 1.15.dp else 0.9.dp,
                            accentRim = if (isPrivate) colors.privateAccent else null
                        )
                        .clickable(interactionSource = privInteraction, indication = null) { onTogglePrivate(!isPrivate) }
                        .padding(horizontal = 14.dp)
                        .testTag("tabs_private_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        tint = if (isPrivate) colors.privateAccent else colors.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.tabs_private),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isPrivate) colors.privateAccent else colors.ink
                    )
                }
            }

            // Tab Groups pill strip (shown outside Private)
            if (!isPrivate) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    groups.forEach { group ->
                        val selected = group.id == activeGroupId
                        var menuOpen by remember(group.id) { mutableStateOf(false) }
                        val chipInteraction = remember { MutableInteractionSource() }
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .height(42.dp)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (selected) Modifier.velaSharedBounds(VelaSharedKeys.GROUP_CHIP, cornerRadiusDp = 24f)
                                        else Modifier
                                    )
                                    .velaPressScale(chipInteraction, pressedScale = 0.93f)
                                    .liquidGlass(
                                        tone = if (selected) GlassTone.ACCENT else GlassTone.CHROME,
                                        shape = CircleShape,
                                        elevation = if (selected) 8.dp else 5.dp,
                                        borderWidth = 0.85.dp
                                    )
                                    .clickable(interactionSource = chipInteraction, indication = null) {
                                        if (selected && groups.size > 1) menuOpen = true
                                        else onSelectGroup(group.id)
                                    }
                                    .padding(horizontal = 14.dp)
                                    .testTag("tab_group_chip_${group.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else colors.inkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else colors.ink
                                )
                            }
                            LiquidGlassMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                LiquidGlassMenuItem(
                                    text = stringResource(R.string.tabs_rename_group),
                                    icon = Icons.Outlined.Edit,
                                    onClick = {
                                        menuOpen = false
                                        onRenameGroup(group)
                                    }
                                )
                                LiquidGlassMenuItem(
                                    text = stringResource(R.string.tabs_delete_group),
                                    icon = Icons.Outlined.DeleteOutline,
                                    destructive = true,
                                    onClick = {
                                        menuOpen = false
                                        onDeleteGroup(group)
                                    }
                                )
                            }
                        }
                    }

                    val newGroupInteraction = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(42.dp)
                            .minimumInteractiveComponentSize()
                            .velaPressScale(newGroupInteraction, pressedScale = 0.93f)
                            .liquidGlass(
                                tone = GlassTone.CHROME,
                                shape = CircleShape,
                                elevation = 5.dp,
                                borderWidth = 0.9.dp,
                                accentRim = accent.copy(alpha = 0.5f)
                            )
                            .clickable(interactionSource = newGroupInteraction, indication = null) { onCreateGroup() }
                            .padding(horizontal = 14.dp)
                            .testTag("tabs_new_group_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.tabs_new_group), style = MaterialTheme.typography.labelLarge, color = accent)
                    }
                }
            }

            // Tab Grid
            if (tabs.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.tabs_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.tabs_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                }
            } else {
                var gridOverscrollPx by remember { mutableFloatStateOf(0f) }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .rubberBandOverscroll(onOffsetChanged = { gridOverscrollPx = it })
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        TabPreviewCard(
                            tab = tab,
                            isActive = tab.id == activeTabId,
                            accent = accent,
                            overscrollPx = gridOverscrollPx,
                            thumbnail = thumbnailFor(tab.id),
                            onSelect = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) },
                            onTogglePin = { onTogglePin(tab.id) },
                            onCopyLink = { onCopyLink(tab.url) },
                            onMoveGroup = { onMoveTab(tab.id) }
                        )
                    }
                }
            }
        }

        // Bottom floating Safari Tab Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            GlassIconButton(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.nav_new_tab),
                isPrivate = isPrivate,
                onClick = onNewTab,
                testTag = "tabs_add_button"
            )

            val closeAllInteraction = remember { MutableInteractionSource() }
            val hasUnpinned = tabs.any { !it.isPinned }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .velaPressScale(closeAllInteraction, enabled = hasUnpinned, pressedScale = 0.94f)
                    .liquidGlass(
                        tone = if (isPrivate) GlassTone.PRIVATE else GlassTone.CHROME,
                        shape = CircleShape,
                        elevation = 10.dp,
                        borderWidth = 1.dp
                    )
                    .clickable(interactionSource = closeAllInteraction, indication = null, enabled = hasUnpinned) { onCloseAll() }
                    .padding(horizontal = 16.dp)
                    .testTag("tabs_close_all_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = if (hasUnpinned) colors.destructive else colors.inkSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.tabs_close_all),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hasUnpinned) colors.destructive else colors.inkSecondary.copy(alpha = 0.4f)
                )
            }

            val doneInteraction = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(48.dp)
                    .velaPressScale(doneInteraction, pressedScale = 0.93f)
                    .liquidGlass(
                        tone = GlassTone.ACCENT,
                        shape = CircleShape,
                        elevation = 10.dp,
                        borderWidth = 1.dp
                    )
                    .clickable(interactionSource = doneInteraction, indication = null) { onDone() }
                    .padding(horizontal = 20.dp)
                    .testTag("tabs_done_button")
            ) {
                Text(
                    text = stringResource(R.string.tabs_done),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabPreviewCard(
    tab: TabSnapshot,
    isActive: Boolean,
    accent: Color,
    overscrollPx: Float = 0f,
    thumbnail: Bitmap?,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onTogglePin: () -> Unit,
    onCopyLink: () -> Unit,
    onMoveGroup: () -> Unit
) {
    val colors = Vela.colors
    var menuOpen by remember { mutableStateOf(false) }

    val cardInteraction = remember { MutableInteractionSource() }
    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isActive) Modifier.velaSharedBounds(VelaSharedKeys.tabCard(tab.id), cornerRadiusDp = 22f)
                    else Modifier
                )
                .velaScrollDepth(overscrollPx, maxDegrees = 5.5f)
                .velaPressTilt(cardInteraction, tiltDegrees = 4f)
                .velaPressScale(cardInteraction, pressedScale = 0.96f)
                .liquidGlass(
                    tone = GlassTone.CARD,
                    shape = RoundedCornerShape(22.dp),
                    elevation = if (isActive) 12.dp else 6.dp,
                    borderWidth = if (isActive) 2.2.dp else 0.85.dp,
                    accentRim = if (isActive) accent else null
                )
                .combinedClickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = onSelect,
                    onLongClick = { menuOpen = true }
                )
                .testTag("tab_card_${tab.id}")
        ) {
            // Card header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
            ) {
                if (tab.isPinned) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = if (tab.isStartPage) stringResource(R.string.nav_home) else tab.title.ifBlank { tab.domain },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!tab.isPinned) {
                    val closeInteraction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .velaPressScale(closeInteraction, pressedScale = 0.85f)
                            .clip(CircleShape)
                            .clickable(interactionSource = closeInteraction, indication = null) { onClose() }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.tabs_close),
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.height(40.dp))
                }
            }

            // Preview body
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.88f)
                    .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(if (tab.isPrivate) colors.privateCanvas else colors.canvas)
            ) {
                if (thumbnail != null && !tab.isStartPage) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = tab.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                        if (tab.isStartPage) {
                            VelaLogoMark(size = 52.dp)
                        } else {
                            val badge = tab.domain.take(1).uppercase()
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f))
                            ) {
                                Text(badge, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (tab.isStartPage) stringResource(R.string.app_name) else tab.domain,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        LiquidGlassMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            LiquidGlassMenuItem(
                text = stringResource(if (tab.isPinned) R.string.tabs_unpin else R.string.tabs_pin),
                icon = Icons.Outlined.PushPin,
                onClick = { menuOpen = false; onTogglePin() }
            )
            if (!tab.isPrivate) {
                LiquidGlassMenuItem(
                    text = stringResource(R.string.tabs_move_group),
                    icon = Icons.Outlined.DriveFileMove,
                    onClick = { menuOpen = false; onMoveGroup() }
                )
            }
            if (!tab.isStartPage) {
                LiquidGlassMenuItem(
                    text = stringResource(R.string.tabs_copy_link),
                    icon = Icons.Outlined.ContentCopy,
                    onClick = { menuOpen = false; onCopyLink() }
                )
            }
            if (!tab.isPinned) {
                LiquidGlassMenuItem(
                    text = stringResource(R.string.tabs_close),
                    icon = Icons.Outlined.Close,
                    destructive = true,
                    onClick = { menuOpen = false; onClose() }
                )
            }
        }
    }
}
