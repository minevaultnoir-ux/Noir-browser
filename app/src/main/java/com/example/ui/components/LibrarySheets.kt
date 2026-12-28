package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.PasswordVault
import com.example.browser.ReaderArticle
import com.example.data.BookmarkEntity
import com.example.data.HistoryEntity
import com.example.data.SavedPasswordEntity
import com.example.data.TabGroupEntity
import com.example.data.UrlUtils
import com.example.ui.state.BrowserTab
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassDivider
import com.example.ui.theme.NoirGlassGroupCard
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassSectionLabel
import com.example.ui.theme.NoirGlassSheetContainer
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksFolderSheet(
    bookmarks: List<BookmarkEntity>,
    onDismiss: () -> Unit,
    onSaveCurrent: (folder: String) -> Unit,
    onOpenBookmark: (String) -> Unit,
    onUpdateFolder: (url: String, folder: String) -> Unit,
    onRemoveBookmark: (String) -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var activeFolder by remember { mutableStateOf("") }
    var newFolderInput by remember { mutableStateOf("") }
    var showFolderInput by remember { mutableStateOf(false) }

    val folders = remember(bookmarks) {
        bookmarks.map { it.folder.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    }

    val filtered = remember(bookmarks, query, activeFolder) {
        val q = query.trim().lowercase()
        bookmarks.filter { bm ->
            val matchesFolder = activeFolder.isEmpty() || bm.folder == activeFolder
            val matchesQuery = q.isEmpty() || bm.title.lowercase().contains(q) || bm.url.lowercase().contains(q)
            matchesFolder && matchesQuery
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "saved_pages_sheet") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.saved_title), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                NoirGlassPrimaryButton(
                    onClick = { onSaveCurrent(activeFolder) },
                    height = 48.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    testTag = "bookmark_save_current_button"
                ) {
                    Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.saved_add_current), fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Search bar
            SearchInlineField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.library_search_hint),
                testTag = "bookmarks_search_input"
            )

            Spacer(Modifier.height(8.dp))

            // Folder filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    NoirGlassCapsule(
                        onClick = { activeFolder = "" },
                        tier = if (activeFolder.isEmpty()) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(40.dp)
                    ) { Text(stringResource(R.string.tabs_group_all), fontSize = 12.5.sp, color = if (activeFolder.isEmpty()) colors.accent else colors.textPrimary) }
                }
                items(folders) { folder ->
                    NoirGlassCapsule(
                        onClick = { activeFolder = folder },
                        tier = if (activeFolder == folder) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (activeFolder == folder) colors.accent else colors.textSecondary)
                        Spacer(Modifier.width(4.dp))
                        Text(folder, fontSize = 12.5.sp, color = if (activeFolder == folder) colors.accent else colors.textPrimary)
                    }
                }
                item {
                    NoirGlassCapsule(
                        onClick = { showFolderInput = !showFolderInput },
                        tier = NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.accent)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.bookmark_folder_new), fontSize = 12.5.sp, color = colors.accent)
                    }
                }
            }

            if (showFolderInput) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newFolderInput,
                        onValueChange = { newFolderInput = it },
                        placeholder = { Text(stringResource(R.string.bookmark_folder_label)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    NoirGlassPrimaryButton(
                        onClick = {
                            if (newFolderInput.isNotBlank()) {
                                activeFolder = newFolderInput.trim()
                                newFolderInput = ""
                                showFolderInput = false
                            }
                        },
                        height = 48.dp
                    ) { Text(stringResource(R.string.shortcut_save)) }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Text(stringResource(R.string.saved_empty), color = colors.textSecondary, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(filtered, key = { it.url }) { bm ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenBookmark(bm.url) }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bm.title, color = colors.textPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = if (bm.folder.isNotBlank()) "${bm.folder} · ${UrlUtils.displayDomain(bm.url)}" else UrlUtils.displayDomain(bm.url)
                                Text(meta, color = colors.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            if (activeFolder.isNotBlank() && bm.folder != activeFolder) {
                                IconButton(onClick = { onUpdateFolder(bm.url, activeFolder) }) {
                                    Icon(Icons.Outlined.Folder, contentDescription = stringResource(R.string.bookmark_folder_label), tint = colors.accent)
                                }
                            }
                            IconButton(onClick = { onRemoveBookmark(bm.url) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.shortcut_delete), tint = colors.danger)
                            }
                        }
                        NoirGlassDivider()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryByDateSheet(
    history: List<HistoryEntity>,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()) }

    val grouped = remember(history, query) {
        val q = query.trim().lowercase()
        history
            .filter { q.isEmpty() || it.title.lowercase().contains(q) || it.url.lowercase().contains(q) }
            .groupBy { dateFmt.format(Date(it.visitedAt)) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "history_sheet") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.history_title), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text(stringResource(R.string.history_clear_all), color = colors.danger)
                    }
                }
            }
            SearchInlineField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.library_search_hint),
                testTag = "history_search_input"
            )
            Spacer(Modifier.height(6.dp))
            if (grouped.isEmpty()) {
                Text(stringResource(R.string.history_empty), color = colors.textSecondary, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    grouped.forEach { (dateLabel, entries) ->
                        item(key = "hdr_$dateLabel") {
                            NoirGlassSectionLabel(dateLabel)
                        }
                        items(entries, key = { it.id }) { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUrl(item.url) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, color = colors.textPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.domain, color = colors.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                                IconButton(onClick = { onDeleteItem(item.id) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.shortcut_delete), tint = colors.textSecondary)
                                }
                            }
                            NoirGlassDivider()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordsVaultSheet(
    passwords: List<SavedPasswordEntity>,
    unlocked: Boolean,
    currentHost: String?,
    onRequestUnlock: () -> Unit,
    onAutofill: (username: String, password: String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var revealedId by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "passwords_vault_sheet") {
            Text(stringResource(R.string.passwords_title), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.passwords_note), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Spacer(Modifier.height(12.dp))

            if (!unlocked) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(64.dp).clip(CircleShape).background(colors.accentSoft)
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null, tint = colors.accent, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.passwords_locked_desc), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(14.dp))
                    NoirGlassPrimaryButton(onClick = onRequestUnlock, testTag = "vault_unlock_button") {
                        Text(stringResource(R.string.lock_button))
                    }
                }
            } else if (passwords.isEmpty()) {
                Text(stringResource(R.string.passwords_empty), color = colors.textSecondary, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                    items(passwords, key = { it.id }) { entry ->
                        val isRevealed = revealedId == entry.id
                        val decrypted = remember(entry, isRevealed) {
                            if (isRevealed) PasswordVault.decrypt(entry.encryptedPassword, entry.iv).orEmpty() else ""
                        }
                        val matchesHost = currentHost != null && entry.host.equals(currentHost, ignoreCase = true)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .noirGlassSurface(
                                    tier = if (matchesHost) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Key, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.host, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                    Text(entry.username.ifBlank { "—" }, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                                IconButton(onClick = { revealedId = if (isRevealed) null else entry.id }) {
                                    Icon(
                                        imageVector = if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = stringResource(R.string.passwords_toggle_reveal),
                                        tint = colors.textSecondary
                                    )
                                }
                                IconButton(onClick = { onDelete(entry.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.download_delete), tint = colors.danger)
                                }
                            }
                            if (isRevealed) {
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(decrypted.ifBlank { "Error" }, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(decrypted)) }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.link_copy), tint = colors.accent)
                                    }
                                }
                            }
                            if (matchesHost) {
                                Spacer(Modifier.height(6.dp))
                                NoirGlassPrimaryButton(
                                    onClick = {
                                        val pw = PasswordVault.decrypt(entry.encryptedPassword, entry.iv).orEmpty()
                                        if (pw.isNotEmpty()) onAutofill(entry.username, pw)
                                    },
                                    height = 44.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.passwords_autofill))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabGroupsSheet(
    groups: List<TabGroupEntity>,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
    onRename: (TabGroupEntity, String) -> Unit,
    onRequestDelete: (TabGroupEntity) -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newName by remember { mutableStateOf("") }
    var editingGroup by remember { mutableStateOf<TabGroupEntity?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "tab_groups_sheet") {
            Text(stringResource(R.string.tabs_groups_title), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text(stringResource(R.string.tabs_group_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("tab_group_name_input")
                )
                NoirGlassPrimaryButton(
                    onClick = {
                        val target = editingGroup
                        if (target != null) {
                            onRename(target, newName)
                            editingGroup = null
                        } else {
                            onCreate(newName)
                        }
                        newName = ""
                    },
                    enabled = newName.isNotBlank(),
                    height = 48.dp
                ) {
                    Text(stringResource(if (editingGroup != null) R.string.shortcut_save else R.string.shortcut_add))
                }
            }
            Spacer(Modifier.height(12.dp))
            if (groups.isEmpty()) {
                Text(stringResource(R.string.tabs_groups_empty), color = colors.textSecondary, modifier = Modifier.padding(16.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(groups, key = { it.id }) { grp ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.Folder, contentDescription = null, tint = colors.accent)
                            Spacer(Modifier.width(10.dp))
                            Text(grp.name, color = colors.textPrimary, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                editingGroup = grp
                                newName = grp.name
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.spaces_edit), tint = colors.textSecondary)
                            }
                            IconButton(onClick = { onRequestDelete(grp) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.shortcut_delete), tint = colors.danger)
                            }
                        }
                        NoirGlassDivider()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveTabToGroupSheet(
    tab: BrowserTab,
    groups: List<TabGroupEntity>,
    onDismiss: () -> Unit,
    onSelectGroup: (String) -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer {
            Text(stringResource(R.string.tab_move_to_group), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Spacer(Modifier.height(10.dp))
            NoirGlassGroupCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { onSelectGroup("") }.padding(14.dp)
                ) {
                    Text(stringResource(R.string.tabs_group_none), color = if (tab.groupName.isEmpty()) colors.accent else colors.textPrimary)
                }
                groups.forEach { grp ->
                    NoirGlassDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onSelectGroup(grp.name) }.padding(14.dp)
                    ) {
                        Icon(Icons.Outlined.Folder, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(grp.name, color = if (tab.groupName == grp.name) colors.accent else colors.textPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderModeSheet(
    article: ReaderArticle,
    url: String,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "reader_mode_sheet") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.more_reader_title), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    Text(UrlUtils.displayDomain(url), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.msg_close), color = colors.accent) }
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp)
            ) {
                if (article.title.isNotBlank()) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(14.dp))
                }
                Text(
                    text = article.bodyText,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 27.sp),
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkActionsSheet(
    url: String,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onOpenBackground: () -> Unit,
    onOpenPrivate: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "link_actions_sheet") {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text(UrlUtils.displayDomain(url), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(url, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            NoirGlassGroupCard {
                LinkActionRow(Icons.Outlined.OpenInBrowser, stringResource(R.string.link_open), onOpen)
                NoirGlassDivider()
                LinkActionRow(Icons.Outlined.Tab, stringResource(R.string.link_open_background), onOpenBackground)
                NoirGlassDivider()
                LinkActionRow(Icons.Outlined.VisibilityOff, stringResource(R.string.link_open_private), onOpenPrivate)
                NoirGlassDivider()
                LinkActionRow(Icons.Outlined.ContentCopy, stringResource(R.string.link_copy), onCopy)
                NoirGlassDivider()
                LinkActionRow(Icons.Outlined.Share, stringResource(R.string.download_share), onShare)
            }
        }
    }
}

@Composable
private fun LinkActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val colors = PothTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
    }
}

@Composable
private fun SearchInlineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String
) {
    val colors = PothTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .noirGlassSurface(tier = NoirGlassTier.CARD, shape = RoundedCornerShape(14.dp), elevationOverride = 0.dp)
            .padding(horizontal = 12.dp)
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        TextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, fontSize = 14.sp) },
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
            modifier = Modifier.weight(1f).testTag(testTag)
        )
    }
}
