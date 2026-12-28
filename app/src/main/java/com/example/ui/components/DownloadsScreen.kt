package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.ResumableDownloader
import com.example.data.DownloadEntity
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface

private enum class DownloadSort { DATE, NAME, SIZE }

/**
 * Full-screen NOIR Downloads Manager:
 * - Active & Completed tabs
 * - File-type icons (APK, PDF/Doc, Image, Video, Audio, Archive, Generic)
 * - Search + Sort (Newest / Name / Size)
 * - Live progress bar, speed & bytes
 * - Pause, Resume, Cancel, Retry, Open / Install APK, Rename, Share, Delete
 */
@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    onBack: () -> Unit,
    onPause: (Long) -> Unit,
    onResumeOrRetry: (DownloadEntity) -> Unit,
    onCancel: (Long) -> Unit,
    onOpenOrInstall: (DownloadEntity) -> Unit,
    onRename: (DownloadEntity) -> Unit,
    onShare: (DownloadEntity) -> Unit,
    onDelete: (DownloadEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    var showActiveTab by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(DownloadSort.DATE) }

    val filtered = remember(downloads, showActiveTab, searchQuery, sortMode) {
        val byTab = downloads.filter { item ->
            val isCompleted = item.status == DownloadEntity.STATUS_SUCCESS
            if (showActiveTab) !isCompleted else isCompleted
        }
        val q = searchQuery.trim().lowercase()
        val bySearch = if (q.isEmpty()) byTab else byTab.filter {
            it.fileName.lowercase().contains(q) || it.url.lowercase().contains(q)
        }
        when (sortMode) {
            DownloadSort.DATE -> bySearch.sortedByDescending { it.createdAt }
            DownloadSort.NAME -> bySearch.sortedBy { it.fileName.lowercase() }
            DownloadSort.SIZE -> bySearch.sortedByDescending { maxOf(it.totalBytes, it.downloadedBytes) }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp).weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("downloads_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.nav_back),
                        tint = colors.textPrimary
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.downloads_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }

            Spacer(Modifier.height(8.dp))

            // Search bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .noirGlassSurface(tier = NoirGlassTier.CARD, shape = RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.downloads_search_hint), fontSize = 14.sp) },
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
                    modifier = Modifier.weight(1f).testTag("downloads_search_input")
                )
            }

            Spacer(Modifier.height(10.dp))

            // Active / Completed toggle pills
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                val activeCount = downloads.count { it.status != DownloadEntity.STATUS_SUCCESS }
                val doneCount = downloads.count { it.status == DownloadEntity.STATUS_SUCCESS }

                NoirGlassCapsule(
                    onClick = { showActiveTab = true },
                    tier = if (showActiveTab) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                    modifier = Modifier.weight(1f).height(44.dp),
                    testTag = "downloads_tab_active"
                ) {
                    Text(
                        text = "${stringResource(R.string.downloads_tab_active)} ($activeCount)",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (showActiveTab) colors.accent else colors.textSecondary
                    )
                }
                NoirGlassCapsule(
                    onClick = { showActiveTab = false },
                    tier = if (!showActiveTab) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                    modifier = Modifier.weight(1f).height(44.dp),
                    testTag = "downloads_tab_completed"
                ) {
                    Text(
                        text = "${stringResource(R.string.downloads_tab_completed)} ($doneCount)",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!showActiveTab) colors.accent else colors.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Sort chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortChip(stringResource(R.string.downloads_sort_date), sortMode == DownloadSort.DATE) { sortMode = DownloadSort.DATE }
                SortChip(stringResource(R.string.downloads_sort_name), sortMode == DownloadSort.NAME) { sortMode = DownloadSort.NAME }
                SortChip(stringResource(R.string.downloads_sort_size), sortMode == DownloadSort.SIZE) { sortMode = DownloadSort.SIZE }
            }

            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Text(
                        text = stringResource(R.string.downloads_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        DownloadCard(
                            item = item,
                            onPause = { onPause(item.id) },
                            onResumeOrRetry = { onResumeOrRetry(item) },
                            onCancel = { onCancel(item.id) },
                            onOpenOrInstall = { onOpenOrInstall(item) },
                            onRename = { onRename(item) },
                            onShare = { onShare(item) },
                            onDelete = { onDelete(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SortChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = PothTheme.colors
    NoirGlassCapsule(
        onClick = onClick,
        tier = if (selected) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.height(36.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) colors.accent else colors.textSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadCard(
    item: DownloadEntity,
    onPause: () -> Unit,
    onResumeOrRetry: () -> Unit,
    onCancel: () -> Unit,
    onOpenOrInstall: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = PothTheme.colors
    val isApk = item.fileName.endsWith(".apk", ignoreCase = true)
    val icon = fileTypeIcon(item.fileName, item.mimeType)
    val statusText = when (item.status) {
        DownloadEntity.STATUS_RUNNING -> stringResource(R.string.download_status_running)
        DownloadEntity.STATUS_PAUSED -> stringResource(R.string.download_status_paused)
        DownloadEntity.STATUS_SUCCESS -> stringResource(R.string.download_status_success)
        DownloadEntity.STATUS_CANCELLED -> stringResource(R.string.download_status_cancelled)
        else -> item.errorMessage.ifBlank { stringResource(R.string.download_status_failed) }
    }

    val progressFraction = if (item.totalBytes > 0L) {
        (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .noirGlassSurface(tier = NoirGlassTier.CARD, shape = RoundedCornerShape(20.dp))
            .clickable(enabled = item.status == DownloadEntity.STATUS_SUCCESS) { onOpenOrInstall() }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isApk) Color(0xFF3DDC84).copy(alpha = 0.22f) else colors.accentSoft)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isApk) Color(0xFF1F9D55) else colors.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sizeLine = buildString {
                    append(statusText)
                    if (item.downloadedBytes > 0L || item.totalBytes > 0L) {
                        append(" • ")
                        append(ResumableDownloader.formatBytes(item.downloadedBytes))
                        if (item.totalBytes > 0L) {
                            append(" / ")
                            append(ResumableDownloader.formatBytes(item.totalBytes))
                        }
                    }
                    if (item.status == DownloadEntity.STATUS_RUNNING && item.speedBytesPerSec > 0L) {
                        append(" • ")
                        append(ResumableDownloader.formatBytes(item.speedBytesPerSec))
                        append("/s")
                    }
                }
                Text(
                    text = sizeLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.status == DownloadEntity.STATUS_FAILED) colors.danger else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (item.status == DownloadEntity.STATUS_RUNNING || item.status == DownloadEntity.STATUS_PAUSED) {
            Spacer(Modifier.height(10.dp))
            if (item.totalBytes > 0L) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    color = colors.accent,
                    trackColor = colors.border.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                )
            } else if (item.status == DownloadEntity.STATUS_RUNNING) {
                LinearProgressIndicator(
                    color = colors.accent,
                    trackColor = colors.border.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Action row (wraps cleanly on narrow phones or long Bangla labels)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                when (item.status) {
                    DownloadEntity.STATUS_RUNNING -> {
                        SmallDownloadBtn(Icons.Outlined.Pause, stringResource(R.string.download_pause), onPause)
                        SmallDownloadBtn(Icons.Outlined.Cancel, stringResource(R.string.download_cancel), onCancel)
                    }
                    DownloadEntity.STATUS_PAUSED -> {
                        SmallDownloadBtn(Icons.Outlined.PlayArrow, stringResource(R.string.download_resume), onResumeOrRetry)
                        SmallDownloadBtn(Icons.Outlined.Cancel, stringResource(R.string.download_cancel), onCancel)
                    }
                    DownloadEntity.STATUS_FAILED, DownloadEntity.STATUS_CANCELLED -> {
                        SmallDownloadBtn(Icons.Outlined.Refresh, stringResource(R.string.download_retry), onResumeOrRetry)
                    }
                    DownloadEntity.STATUS_SUCCESS -> {
                        SmallDownloadBtn(
                            if (isApk) Icons.Outlined.Android else Icons.Outlined.PlayArrow,
                            stringResource(if (isApk) R.string.download_install_apk else R.string.download_open),
                            onOpenOrInstall
                        )
                        SmallDownloadBtn(Icons.Outlined.DriveFileRenameOutline, stringResource(R.string.download_rename), onRename)
                        SmallDownloadBtn(Icons.Outlined.Share, stringResource(R.string.download_share), onShare)
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.download_delete), tint = colors.danger)
            }
        }
    }
}

@Composable
private fun SmallDownloadBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = PothTheme.colors
    NoirGlassCapsule(
        onClick = onClick,
        tier = NoirGlassTier.CARD,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = Modifier.height(36.dp)
    ) {
        Icon(icon, contentDescription = label, tint = colors.accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
    }
}

private fun fileTypeIcon(fileName: String, mime: String): ImageVector {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return when {
        ext == "apk" -> Icons.Outlined.Android
        ext in listOf("jpg", "jpeg", "png", "gif", "webp") || mime.startsWith("image/") -> Icons.Outlined.Image
        ext in listOf("mp4", "mkv", "webm", "avi", "mov") || mime.startsWith("video/") -> Icons.Outlined.VideoFile
        ext in listOf("mp3", "wav", "m4a", "ogg", "flac") || mime.startsWith("audio/") -> Icons.Outlined.AudioFile
        ext in listOf("zip", "rar", "7z", "tar", "gz") -> Icons.Outlined.FolderZip
        ext in listOf("pdf", "doc", "docx", "txt", "ppt", "xlsx") -> Icons.Outlined.Description
        else -> Icons.Outlined.InsertDriveFile
    }
}
