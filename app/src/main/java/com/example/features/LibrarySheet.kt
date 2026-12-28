package com.example.features

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.BookmarkRecord
import com.example.core.HistoryRecord
import com.example.core.LibraryTab
import com.example.core.ReadingRecord
import com.example.core.UrlResolver
import com.example.design.GroupedCard
import com.example.design.SheetHandle
import com.example.design.SheetSpacer
import com.example.design.SheetSurface
import com.example.design.Vela
import com.example.design.VelaDivider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrarySheet(
    initialTab: LibraryTab,
    bookmarks: List<BookmarkRecord>,
    readingList: List<ReadingRecord>,
    history: List<HistoryRecord>,
    onDismiss: () -> Unit,
    onOpenUrl: (String, String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDeleteReading: (String) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistory: () -> Unit
) {
    val colors = Vela.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        SheetSurface(testTag = "library_sheet") {
            SheetHandle()
            SheetSpacer(10.dp)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.ink
                )
                if (selectedTab == LibraryTab.HISTORY && history.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.library_clear_history),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.destructive,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onClearHistory() }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            SheetSpacer(10.dp)

            // Segmented control: Bookmarks | Reading List | History
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.card)
                    .padding(4.dp)
            ) {
                val tabs = listOf(
                    LibraryTab.BOOKMARKS to R.string.library_bookmarks,
                    LibraryTab.READING_LIST to R.string.library_reading,
                    LibraryTab.HISTORY to R.string.library_history
                )
                tabs.forEach { (tab, labelRes) ->
                    val active = selectedTab == tab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) colors.accent else Color.Transparent)
                            .clickable { selectedTab = tab }
                            .testTag("library_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else colors.ink,
                            maxLines = 1
                        )
                    }
                }
            }

            SheetSpacer(10.dp)

            // Search bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.card)
                    .padding(horizontal = 12.dp)
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.library_search_hint), style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth().testTag("library_search_input")
                    )
                }
            }

            SheetSpacer(12.dp)

            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 420.dp)) {
                when (selectedTab) {
                    LibraryTab.BOOKMARKS -> {
                        val filtered = bookmarks.filter {
                            q.isEmpty() || it.title.lowercase().contains(q) || it.url.lowercase().contains(q) || it.folder.lowercase().contains(q)
                        }
                        if (filtered.isEmpty()) {
                            item { EmptyLibraryHint(stringResource(R.string.library_empty_bookmarks)) }
                        } else {
                            item {
                                GroupedCard {
                                    filtered.forEachIndexed { i, bm ->
                                        LibraryRow(
                                            icon = Icons.Outlined.BookmarkBorder,
                                            title = bm.title,
                                            subtitle = "${bm.folder} · ${UrlResolver.displayHost(bm.url)}",
                                            onClick = { onOpenUrl(bm.url, bm.title) },
                                            onDelete = { onDeleteBookmark(bm.url) }
                                        )
                                        if (i != filtered.lastIndex) VelaDivider(48.dp)
                                    }
                                }
                            }
                        }
                    }

                    LibraryTab.READING_LIST -> {
                        val filtered = readingList.filter {
                            q.isEmpty() || it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
                        }
                        if (filtered.isEmpty()) {
                            item { EmptyLibraryHint(stringResource(R.string.library_empty_reading)) }
                        } else {
                            item {
                                GroupedCard {
                                    filtered.forEachIndexed { i, item ->
                                        LibraryRow(
                                            icon = Icons.Outlined.Book,
                                            title = item.title,
                                            subtitle = UrlResolver.displayHost(item.url),
                                            onClick = { onOpenUrl(item.url, item.title) },
                                            onDelete = { onDeleteReading(item.url) }
                                        )
                                        if (i != filtered.lastIndex) VelaDivider(48.dp)
                                    }
                                }
                            }
                        }
                    }

                    LibraryTab.HISTORY -> {
                        val filtered = history.filter {
                            q.isEmpty() || it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
                        }
                        if (filtered.isEmpty()) {
                            item { EmptyLibraryHint(stringResource(R.string.library_empty_history)) }
                        } else {
                            item {
                                GroupedCard {
                                    filtered.forEachIndexed { i, h ->
                                        LibraryRow(
                                            icon = Icons.Outlined.History,
                                            title = h.title,
                                            subtitle = UrlResolver.displayHost(h.url),
                                            onClick = { onOpenUrl(h.url, h.title) },
                                            onDelete = { onDeleteHistory(h.id) }
                                        )
                                        if (i != filtered.lastIndex) VelaDivider(48.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = Vela.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onDelete() }
        ) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = colors.inkSecondary, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun EmptyLibraryHint(text: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Vela.colors.inkSecondary)
    }
}
