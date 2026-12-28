package com.example.ui.components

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
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.RemoveRedEye
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Translate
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
import com.example.ui.theme.NoirGlassSectionLabel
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
 * Safari-style 28dp rounded Menu sheet containing every requested page tool,
 * library destination, privacy report, and settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreMenuSheet(
    desktopSiteForPage: Boolean,
    adBlockForPage: Boolean,
    privateMode: Boolean,
    isDarkMode: Boolean,
    hideDistractingMode: Boolean,
    isSpeakingTts: Boolean,
    textZoomPercent: Int,
    onDismiss: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onFindInPage: () -> Unit,
    onTextZoomChange: (Int) -> Unit,
    onReaderMode: () -> Unit,
    onTranslateBangla: () -> Unit,
    onTranslateEnglish: () -> Unit,
    onListenToPage: () -> Unit,
    onScreenshotVisible: () -> Unit,
    onScreenshotFull: () -> Unit,
    onSavePdf: () -> Unit,
    onQrShare: () -> Unit,
    onToggleHideDistracting: () -> Unit,
    onSplitScreen: () -> Unit,
    onAddToHomeScreen: () -> Unit,
    onSaveBookmark: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenOfflinePages: () -> Unit,
    onSaveOffline: () -> Unit,
    onOpenPasswords: () -> Unit,
    onToggleAdBlockSite: () -> Unit,
    onOpenPrivacyReport: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSpaces: () -> Unit,
    onTogglePrivate: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val pageTools = listOf(
        GridMenuAction(Icons.Outlined.DesktopWindows, stringResource(R.string.more_desktop_site_title), desktopSiteForPage, "menu_desktop", onToggleDesktopSite),
        GridMenuAction(Icons.Outlined.FindInPage, stringResource(R.string.more_find_title), false, "menu_find", onFindInPage),
        GridMenuAction(Icons.Outlined.MenuBook, stringResource(R.string.more_reader_title), false, "menu_reader", onReaderMode),
        GridMenuAction(
            if (isSpeakingTts) Icons.Outlined.StopCircle else Icons.Outlined.RecordVoiceOver,
            stringResource(if (isSpeakingTts) R.string.more_listen_stop else R.string.more_listen_title),
            isSpeakingTts,
            "menu_listen",
            onListenToPage
        ),
        GridMenuAction(Icons.Outlined.Translate, stringResource(R.string.more_translate_bn), false, "menu_translate_bn", onTranslateBangla),
        GridMenuAction(Icons.Outlined.Translate, stringResource(R.string.more_translate_en), false, "menu_translate_en", onTranslateEnglish),
        GridMenuAction(Icons.Outlined.Screenshot, stringResource(R.string.more_screenshot_visible), false, "menu_shot_visible", onScreenshotVisible),
        GridMenuAction(Icons.Outlined.CameraAlt, stringResource(R.string.more_screenshot_full), false, "menu_shot_full", onScreenshotFull),
        GridMenuAction(Icons.Outlined.PictureAsPdf, stringResource(R.string.more_save_pdf), false, "menu_pdf", onSavePdf),
        GridMenuAction(Icons.Outlined.QrCode2, stringResource(R.string.more_qr_title), false, "menu_qr", onQrShare),
        GridMenuAction(Icons.Outlined.RemoveRedEye, stringResource(R.string.more_hide_items), hideDistractingMode, "menu_hide_items", onToggleHideDistracting),
        GridMenuAction(Icons.Outlined.Splitscreen, stringResource(R.string.split_screen_title), false, "menu_split", onSplitScreen),
        GridMenuAction(Icons.Outlined.AddToHomeScreen, stringResource(R.string.more_add_home_screen), false, "menu_add_home", onAddToHomeScreen),
        GridMenuAction(Icons.Outlined.Shield, stringResource(R.string.more_adblock_site_title), adBlockForPage, "menu_adblock_site", onToggleAdBlockSite),
        GridMenuAction(Icons.Outlined.OfflinePin, stringResource(R.string.more_save_offline_title), false, "menu_save_offline", onSaveOffline),
        GridMenuAction(Icons.Outlined.BookmarkBorder, stringResource(R.string.more_save_title), false, "menu_save_bm", onSaveBookmark)
    )

    val libraryActions = listOf(
        GridMenuAction(Icons.Outlined.BookmarkBorder, stringResource(R.string.saved_title), false, "menu_bookmarks", onOpenBookmarks),
        GridMenuAction(Icons.Outlined.History, stringResource(R.string.more_history_title), false, "menu_history", onOpenHistory),
        GridMenuAction(Icons.Outlined.OfflinePin, stringResource(R.string.more_offline_pages_title), false, "menu_offline_pages", onOpenOfflinePages),
        GridMenuAction(Icons.Outlined.Key, stringResource(R.string.passwords_title), false, "menu_passwords", onOpenPasswords),
        GridMenuAction(Icons.Outlined.Download, stringResource(R.string.more_downloads_title), false, "menu_downloads", onOpenDownloads),
        GridMenuAction(Icons.Outlined.Groups, stringResource(R.string.spaces_title), false, "menu_spaces", onOpenSpaces),
        GridMenuAction(Icons.Outlined.Shield, stringResource(R.string.privacy_report_title), false, "menu_privacy_report", onOpenPrivacyReport),
        GridMenuAction(Icons.Outlined.VisibilityOff, stringResource(R.string.more_private_title), privateMode, "menu_private", onTogglePrivate),
        GridMenuAction(
            if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            stringResource(if (isDarkMode) R.string.menu_light_mode else R.string.menu_dark_mode),
            isDarkMode,
            "menu_theme_toggle",
            onToggleTheme
        ),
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
                    text = stringResource(R.string.nav_menu),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )

                NoirGlassSectionLabel(stringResource(R.string.menu_section_page_tools))
                MenuGrid(pageTools)

                Spacer(Modifier.height(10.dp))

                // Text zoom per site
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

                NoirGlassSectionLabel(stringResource(R.string.more_section_library))
                MenuGrid(libraryActions)
            }
        }
    }
}

@Composable
private fun MenuGrid(actions: List<GridMenuAction>) {
    val rows = (actions.size + 3) / 4
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (r in 0 until rows) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (c in 0 until 4) {
                    val idx = r * 4 + c
                    if (idx < actions.size) {
                        MenuGridTile(action = actions[idx], modifier = Modifier.weight(1f))
                    } else {
                        Spacer(Modifier.weight(1f))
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
            .clip(RoundedCornerShape(16.dp))
            .clickable { action.onClick() }
            .padding(vertical = 6.dp, horizontal = 2.dp)
            .testTag(action.testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .noirGlassSurface(
                    tier = if (action.active) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                    shape = RoundedCornerShape(14.dp),
                    elevationOverride = 1.dp
                )
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (action.active) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (action.active) colors.accent else colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 13.sp
        )
    }
}
