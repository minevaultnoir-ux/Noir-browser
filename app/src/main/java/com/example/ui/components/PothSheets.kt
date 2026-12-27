package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BookmarkEntity
import com.example.data.BrowserPrefs
import com.example.data.DownloadEntity
import com.example.data.HistoryEntity
import com.example.data.SearchEngine
import com.example.data.UrlUtils
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassDivider
import com.example.ui.theme.NoirGlassGroupCard
import com.example.ui.theme.NoirGlassIconButton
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
fun SettingsSheet(
    prefs: BrowserPrefs,
    onToggleDesktopSite: (Boolean) -> Unit,
    onToggleAdBlock: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onOpenClearData: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.34f)
    ) {
        NoirGlassSheetContainer(
            testTag = "settings_sheet",
            modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Group 1: Browsing & privacy (Desktop site FIRST!)
            NoirGlassSectionLabel(text = stringResource(R.string.settings_section_browsing))
            NoirGlassGroupCard {
                MenuSwitchRow(
                    icon = Icons.Rounded.Computer,
                    title = stringResource(R.string.more_desktop_title),
                    description = stringResource(R.string.more_desktop_desc),
                    checked = prefs.desktopSite,
                    onCheckedChange = onToggleDesktopSite,
                    testTag = "settings_desktop_switch"
                )
                NoirGlassDivider()
                MenuSwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.settings_adblock_title),
                    description = stringResource(R.string.settings_adblock_desc),
                    checked = prefs.adBlockEnabled,
                    onCheckedChange = onToggleAdBlock,
                    testTag = "settings_adblock_switch"
                )
                NoirGlassDivider()
                MenuSwitchRow(
                    icon = Icons.Rounded.DataSaverOn,
                    title = stringResource(R.string.settings_datasaver_title),
                    description = stringResource(R.string.settings_datasaver_desc),
                    checked = prefs.dataSaverEnabled,
                    onCheckedChange = onToggleDataSaver,
                    testTag = "settings_datasaver_switch"
                )
                NoirGlassDivider()
                MenuSwitchRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = stringResource(R.string.settings_applock_title),
                    description = stringResource(R.string.settings_applock_desc),
                    checked = prefs.appLockEnabled,
                    onCheckedChange = onToggleAppLock,
                    testTag = "settings_applock_switch"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Language glass selector pills
            NoirGlassSectionLabel(text = stringResource(R.string.settings_language_title))
            NoirGlassGroupCard {
                listOf(
                    "en" to stringResource(R.string.settings_language_english),
                    "bn" to stringResource(R.string.settings_language_bangla)
                ).forEachIndexed { index, (code, label) ->
                    if (index > 0) NoirGlassDivider()
                    val selected = prefs.language == code
                    GlassChoiceRow(
                        label = label,
                        selected = selected,
                        onClick = { onSelectLanguage(code) },
                        testTag = "settings_lang_$code"
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Search engine glass selector pills
            NoirGlassSectionLabel(text = stringResource(R.string.settings_search_title))
            NoirGlassGroupCard {
                SearchEngine.entries.forEachIndexed { index, engine ->
                    if (index > 0) NoirGlassDivider()
                    val label = when (engine) {
                        SearchEngine.GOOGLE -> stringResource(R.string.settings_search_google)
                        SearchEngine.DUCKDUCKGO -> stringResource(R.string.settings_search_duckduckgo)
                        SearchEngine.BING -> stringResource(R.string.settings_search_bing)
                    }
                    GlassChoiceRow(
                        label = label,
                        selected = prefs.searchEngine == engine,
                        onClick = { onSelectSearchEngine(engine) },
                        testTag = "settings_search_${engine.key}"
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Clear data danger glass card
            NoirGlassGroupCard {
                MenuActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = stringResource(R.string.settings_clear_title),
                    description = stringResource(R.string.settings_clear_desc),
                    tint = colors.danger,
                    onClick = onOpenClearData,
                    testTag = "settings_clear_data"
                )
            }
        }
    }
}

@Composable
private fun GlassChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = PothTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) colors.accent else colors.textPrimary
        )
        Surface(
            shape = CircleShape,
            color = if (selected) colors.accent else colors.border.copy(alpha = 0.45f),
            modifier = Modifier.size(24.dp)
        ) {
            if (selected) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedPagesSheet(
    bookmarks: List<BookmarkEntity>,
    canSaveCurrent: Boolean,
    onSaveCurrent: () -> Unit,
    onOpenUrl: (String, String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.34f)
    ) {
        NoirGlassSheetContainer {
            Text(
                text = stringResource(R.string.saved_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            if (canSaveCurrent) {
                Spacer(modifier = Modifier.height(12.dp))
                NoirGlassPrimaryButton(
                    onClick = onSaveCurrent,
                    height = 52.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.saved_add_current),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (bookmarks.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.saved_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    items(bookmarks, key = { it.url }) { bm ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .noirGlassSurface(
                                    tier = NoirGlassTier.CARD,
                                    shape = RoundedCornerShape(18.dp),
                                    elevationOverride = 2.dp
                                )
                                .clickable { onOpenUrl(bm.url, bm.title) }
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bm.title.ifBlank { UrlUtils.displayDomain(bm.url) },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = UrlUtils.displayDomain(bm.url),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            NoirGlassIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.shortcut_delete),
                                onClick = { onDeleteBookmark(bm.url) },
                                tier = NoirGlassTier.DANGER,
                                tint = colors.danger,
                                visualSize = 36.dp,
                                iconSize = 18.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(
    history: List<HistoryEntity>,
    onOpenUrl: (String, String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.34f)
    ) {
        NoirGlassSheetContainer {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                if (history.isNotEmpty()) {
                    NoirGlassCapsule(
                        onClick = onClearAll,
                        tier = NoirGlassTier.DANGER,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.history_clear_all),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.danger
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (history.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.history_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .noirGlassSurface(
                                    tier = NoirGlassTier.CARD,
                                    shape = RoundedCornerShape(18.dp),
                                    elevationOverride = 2.dp
                                )
                                .clickable { onOpenUrl(item.url, item.title) }
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title.ifBlank { item.domain },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.domain} · ${dateFmt.format(Date(item.visitedAt))}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            NoirGlassIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.shortcut_delete),
                                onClick = { onDeleteItem(item.id) },
                                tier = NoirGlassTier.CARD,
                                tint = colors.textSecondary,
                                visualSize = 36.dp,
                                iconSize = 18.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSheet(
    downloads: List<DownloadEntity>,
    onOpenSystemDownloads: () -> Unit,
    onOpenDownload: (DownloadEntity) -> Unit,
    onShareDownload: (DownloadEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.34f)
    ) {
        NoirGlassSheetContainer {
            Text(
                text = stringResource(R.string.downloads_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            NoirGlassCapsule(
                onClick = onOpenSystemDownloads,
                tier = NoirGlassTier.ACCENT,
                contentPadding = PaddingValues(horizontal = 18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = colors.accent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.downloads_open_system),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (downloads.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp)
                ) {
                    Text(
                        text = stringResource(R.string.downloads_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    items(downloads, key = { it.id }) { item ->
                        val statusLabel = when (item.status) {
                            DownloadEntity.STATUS_SUCCESS -> stringResource(R.string.download_status_success)
                            DownloadEntity.STATUS_FAILED -> stringResource(R.string.download_status_failed)
                            DownloadEntity.STATUS_PAUSED -> stringResource(R.string.download_status_paused)
                            else -> stringResource(R.string.download_status_running)
                        }
                        val statusColor = when (item.status) {
                            DownloadEntity.STATUS_SUCCESS -> colors.accent
                            DownloadEntity.STATUS_FAILED -> colors.danger
                            else -> colors.textSecondary
                        }
                        val isCompleted = item.status == DownloadEntity.STATUS_SUCCESS && item.downloadId >= 0L

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .noirGlassSurface(
                                    tier = NoirGlassTier.CARD,
                                    shape = RoundedCornerShape(18.dp),
                                    elevationOverride = 2.dp
                                )
                                .clickable(enabled = isCompleted) { onOpenDownload(item) }
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = statusColor.copy(alpha = 0.12f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = statusColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.fileName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$statusLabel · ${dateFmt.format(Date(item.createdAt))}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = statusColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCompleted) {
                                NoirGlassIconButton(
                                    icon = Icons.Rounded.OpenInNew,
                                    contentDescription = stringResource(R.string.download_open),
                                    onClick = { onOpenDownload(item) },
                                    tier = NoirGlassTier.ACCENT,
                                    tint = colors.accent,
                                    visualSize = 36.dp,
                                    iconSize = 17.dp
                                )
                                NoirGlassIconButton(
                                    icon = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.download_share),
                                    onClick = { onShareDownload(item) },
                                    tier = NoirGlassTier.CARD,
                                    tint = colors.textSecondary,
                                    visualSize = 36.dp,
                                    iconSize = 17.dp
                                )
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
fun EditAddressSheet(
    initialUrl: String,
    bookmarks: List<BookmarkEntity> = emptyList(),
    history: List<HistoryEntity> = emptyList(),
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    var text by remember(initialUrl) { mutableStateOf(initialUrl) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val suggestions by remember(text, initialUrl, bookmarks, history) {
        derivedStateOf {
            val clean = text.trim().lowercase()
            if (clean.isEmpty() || clean == initialUrl.trim().lowercase()) return@derivedStateOf emptyList()
            val seen = mutableSetOf<String>()
            val out = mutableListOf<Triple<String, String, Boolean>>()
            bookmarks.forEach { bm ->
                if (out.size < 4 && (bm.title.lowercase().contains(clean) || bm.url.lowercase().contains(clean))) {
                    if (seen.add(bm.url)) out += Triple(bm.title.ifBlank { UrlUtils.displayDomain(bm.url) }, bm.url, true)
                }
            }
            history.forEach { h ->
                if (out.size < 4 && (h.title.lowercase().contains(clean) || h.url.lowercase().contains(clean))) {
                    if (seen.add(h.url)) out += Triple(h.title.ifBlank { h.domain }, h.url, false)
                }
            }
            out
        }
    }

    fun submit() {
        val clean = text.trim()
        if (clean.isNotEmpty()) onSubmit(clean)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.34f)
    ) {
        NoirGlassSheetContainer(modifier = Modifier.imePadding()) {
            Text(
                text = stringResource(R.string.address_edit_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .noirGlassSurface(tier = NoirGlassTier.BAR, shape = RoundedCornerShape(999.dp), elevationOverride = 4.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(stringResource(R.string.search_placeholder)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.accent) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, color = colors.textPrimary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        cursorColor = colors.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AnimatedVisibility(
                visible = suggestions.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                NoirGlassGroupCard(modifier = Modifier.padding(top = 10.dp)) {
                    suggestions.forEachIndexed { idx, (title, url, isBm) ->
                        if (idx > 0) NoirGlassDivider()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onSubmit(url) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                if (isBm) Icons.Rounded.Bookmark else Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(UrlUtils.displayDomain(url), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Rounded.NorthWest, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            NoirGlassPrimaryButton(
                onClick = { submit() },
                height = 52.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.search_go),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
        }
    }
}
