package com.example.features

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DownloadItemUi
import com.example.core.DownloadStatus
import com.example.design.GroupedCard
import com.example.design.LiquidProgressBar
import com.example.design.SheetHandle
import com.example.design.SheetSpacer
import com.example.design.SheetSurface
import com.example.design.Vela
import com.example.design.VelaDivider
import com.example.design.rubberBandOverscroll
import com.example.design.velaPressScale
import com.example.engine.DownloadEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSheet(
    items: List<DownloadItemUi>,
    onDismiss: () -> Unit,
    onOpen: (DownloadItemUi) -> Unit,
    onShare: (DownloadItemUi) -> Unit,
    onPause: (DownloadItemUi) -> Unit,
    onResume: (DownloadItemUi) -> Unit,
    onCancel: (DownloadItemUi) -> Unit,
    onDelete: (DownloadItemUi) -> Unit
) {
    val colors = Vela.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        SheetSurface(testTag = "downloads_sheet") {
            SheetHandle()
            SheetSpacer(10.dp)
            Text(
                text = stringResource(R.string.downloads_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink
            )
            SheetSpacer(12.dp)

            if (items.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.downloads_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .clipToBounds()
                        .rubberBandOverscroll(maxPullPx = 110f)
                ) {
                    item {
                        GroupedCard {
                            items.forEachIndexed { idx, item ->
                                DownloadRow(
                                    item = item,
                                    onOpen = { onOpen(item) },
                                    onShare = { onShare(item) },
                                    onPause = { onPause(item) },
                                    onResume = { onResume(item) },
                                    onCancel = { onCancel(item) },
                                    onDelete = { onDelete(item) }
                                )
                                if (idx != items.lastIndex) VelaDivider(52.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    item: DownloadItemUi,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = Vela.colors
    val statusText = when (item.status) {
        DownloadStatus.RUNNING -> {
            val speed = if (item.speedBytesPerSec > 0L) " · ${DownloadEngine.formatBytes(item.speedBytesPerSec)}/s" else ""
            "${DownloadEngine.formatBytes(item.downloadedBytes)} / ${DownloadEngine.formatBytes(item.totalBytes)}$speed"
        }
        DownloadStatus.COMPLETED -> "${stringResource(R.string.downloads_status_done)} · ${DownloadEngine.formatBytes(item.downloadedBytes)}"
        DownloadStatus.PAUSED -> "${stringResource(R.string.downloads_status_paused)} · ${DownloadEngine.formatBytes(item.downloadedBytes)}"
        DownloadStatus.FAILED -> stringResource(R.string.downloads_status_failed)
        DownloadStatus.CANCELED -> stringResource(R.string.downloads_status_canceled)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.status == DownloadStatus.COMPLETED) { onOpen() }
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft)
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.status == DownloadStatus.FAILED) colors.destructive else colors.inkSecondary,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.End) {
                when (item.status) {
                    DownloadStatus.RUNNING -> {
                        IconAction(Icons.Outlined.Pause, stringResource(R.string.downloads_pause), onPause)
                        IconAction(Icons.Outlined.Close, stringResource(R.string.downloads_cancel), onCancel)
                    }
                    DownloadStatus.PAUSED -> {
                        IconAction(Icons.Outlined.PlayArrow, stringResource(R.string.downloads_resume), onResume)
                        IconAction(Icons.Outlined.DeleteOutline, stringResource(R.string.downloads_delete), onDelete)
                    }
                    DownloadStatus.FAILED, DownloadStatus.CANCELED -> {
                        IconAction(Icons.Outlined.Refresh, stringResource(R.string.downloads_retry), onResume)
                        IconAction(Icons.Outlined.DeleteOutline, stringResource(R.string.downloads_delete), onDelete)
                    }
                    DownloadStatus.COMPLETED -> {
                        IconAction(Icons.Outlined.Share, stringResource(R.string.downloads_share), onShare)
                        IconAction(Icons.Outlined.DeleteOutline, stringResource(R.string.downloads_delete), onDelete)
                    }
                }
            }
        }
        if (item.status == DownloadStatus.RUNNING) {
            Spacer(Modifier.height(8.dp))
            LiquidProgressBar(
                progress = item.progressFraction,
                modifier = Modifier.fillMaxWidth().padding(start = 48.dp, end = 12.dp),
                height = 5.dp
            )
        }
    }
}

@Composable
private fun IconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    cd: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .velaPressScale(interaction, pressedScale = 0.86f)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
    ) {
        Icon(icon, contentDescription = cd, tint = Vela.colors.inkSecondary, modifier = Modifier.size(20.dp))
    }
}
