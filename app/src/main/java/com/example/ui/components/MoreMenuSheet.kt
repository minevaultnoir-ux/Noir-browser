package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.NoirGlassGroupCard
import com.example.ui.theme.NoirGlassSheetContainer
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface

private data class GridMenuAction(
    val icon: ImageVector,
    val label: String,
    val active: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Rounded glass More menu bottom sheet with a clean 4-column icon grid and inline Text Zoom slider.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreMenuSheet(
    desktopSiteForPage: Boolean,
    adBlockForPage: Boolean,
    privateMode: Boolean,
    nightMode: Boolean,
    textZoomPercent: Int,
    onDismiss: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onToggleAdBlockSite: () -> Unit,
    onFindInPage: () -> Unit,
    onTextZoomChange: (Int) -> Unit,
    onSaveOffline: () -> Unit,
    onOpenOfflinePages: () -> Unit,
    onQrShare: () -> Unit,
    onSplitScreen: () -> Unit,
    onSaveBookmark: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
    onTogglePrivate: () -> Unit,
    onToggleNight: () -> Unit,
    onOpenUsageStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val actions = listOf(
        GridMenuAction(Icons.Outlined.DesktopWindows, stringResource(R.string.more_desktop_site_title), desktopSiteForPage, "menu_desktop", onToggleDesktopSite),
        GridMenuAction(Icons.Outlined.Shield, stringResource(R.string.more_adblock_site_title), adBlockForPage, "menu_adblock_site", onToggleAdBlockSite),
        GridMenuAction(Icons.Outlined.FindInPage, stringResource(R.string.more_find_title), false, "menu_find", onFindInPage),
        GridMenuAction(Icons.Outlined.Splitscreen, stringResource(R.string.split_screen_title), false, "menu_split", onSplitScreen),
        GridMenuAction(Icons.Outlined.SaveAlt, stringResource(R.string.more_save_offline_title), false, "menu_save_offline", onSaveOffline),
        GridMenuAction(Icons.Outlined.OfflinePin, stringResource(R.string.more_offline_pages_title), false, "menu_offline_pages", onOpenOfflinePages),
        GridMenuAction(Icons.Outlined.QrCode2, stringResource(R.string.more_qr_title), false, "menu_qr", onQrShare),
        GridMenuAction(Icons.Outlined.BookmarkBorder, stringResource(R.string.more_save_title), false, "menu_save_bm", onSaveBookmark),
        GridMenuAction(Icons.Outlined.Download, stringResource(R.string.more_downloads_title), false, "menu_downloads", onOpenDownloads),
        GridMenuAction(Icons.Outlined.History, stringResource(R.string.more_history_title), false, "menu_history", onOpenHistory),
        GridMenuAction(Icons.Outlined.VisibilityOff, stringResource(R.string.more_private_title), privateMode, "menu_private", onTogglePrivate),
        GridMenuAction(Icons.Outlined.DarkMode, stringResource(R.string.more_night_title), nightMode, "menu_night", onToggleNight),
        GridMenuAction(Icons.Outlined.DataUsage, stringResource(R.string.more_usage_title), false, "menu_usage", onOpenUsageStats),
        GridMenuAction(Icons.Outlined.Settings, stringResource(R.string.more_settings_title), false, "menu_settings", onOpenSettings)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        NoirGlassSheetContainer(testTag = "more_menu_sheet") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.more_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )

                Spacer(Modifier.height(8.dp))

                // 4-column icon grid
                val rows = (actions.size + 3) / 4
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (c in 0 until 4) {
                                val idx = r * 4 + c
                                if (idx < actions.size) {
                                    val act = actions[idx]
                                    MenuGridTile(action = act, modifier = Modifier.weight(1f))
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Inline text zoom slider
                NoirGlassGroupCard {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.FormatSize, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.more_text_zoom_title),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$textZoomPercent%",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accent
                            )
                        }
                        Slider(
                            value = textZoomPercent.toFloat(),
                            onValueChange = { onTextZoomChange(it.toInt()) },
                            valueRange = 75f..150f,
                            steps = 14,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accent,
                                activeTrackColor = colors.accent
                            ),
                            modifier = Modifier.testTag("text_zoom_slider")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuGridTile(
    action: GridMenuAction,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val tint = if (action.active) colors.accent else colors.textPrimary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { action.onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(action.testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .noirGlassSurface(
                    tier = if (action.active) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                    shape = RoundedCornerShape(16.dp),
                    elevationOverride = 2.dp
                )
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = if (action.active) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (action.active) colors.accent else colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 13.sp
        )
    }
}
