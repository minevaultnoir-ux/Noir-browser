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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Translate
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.design.GlassTone
import com.example.design.GroupedCard
import com.example.design.SheetHandle
import com.example.design.SheetSpacer
import com.example.design.SheetSurface
import com.example.design.Vela
import com.example.design.VelaDivider
import com.example.design.liquidGlass
import com.example.design.rubberBandOverscroll
import com.example.design.velaPressScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageMenuSheet(
    onWebPage: Boolean,
    isDarkMode: Boolean,
    desktopSite: Boolean,
    shieldActive: Boolean,
    isSpeaking: Boolean,
    textZoom: Int,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onAddBookmark: () -> Unit,
    onSaveReadingList: () -> Unit,
    onReaderMode: () -> Unit,
    onFindInPage: () -> Unit,
    onToggleDesktop: () -> Unit,
    onZoomChange: (Int) -> Unit,
    onTranslate: () -> Unit,
    onListen: () -> Unit,
    onToggleShield: () -> Unit,
    onScreenshot: () -> Unit,
    onSavePdf: () -> Unit,
    onAddToHomeScreen: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = Vela.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        SheetSurface(testTag = "page_menu_sheet") {
            SheetHandle()
            SheetSpacer(12.dp)

            Column(
                modifier = Modifier
                    .clipToBounds()
                    .rubberBandOverscroll(maxPullPx = 110f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Quick Safari top action strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickPillAction(Icons.Outlined.Share, stringResource(R.string.nav_share), onShare, Modifier.weight(1f), enabled = onWebPage)
                    QuickPillAction(Icons.Outlined.ContentCopy, stringResource(R.string.tabs_copy_link), onCopyLink, Modifier.weight(1f), enabled = onWebPage)
                    QuickPillAction(
                        if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        stringResource(if (isDarkMode) R.string.menu_light_mode else R.string.menu_dark_mode),
                        onToggleTheme,
                        Modifier.weight(1f),
                        testTag = "menu_theme_toggle"
                    )
                }

                SheetSpacer(14.dp)

                // Text Size Aa control
                if (onWebPage) {
                    GroupedCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            val decInteraction = remember { MutableInteractionSource() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .velaPressScale(decInteraction, pressedScale = 0.85f)
                                    .clip(CircleShape)
                                    .clickable(interactionSource = decInteraction, indication = null) { onZoomChange(textZoom - 10) }
                            ) {
                                Text("A", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
                            }
                            Text(
                                text = "${stringResource(R.string.menu_text_size)} · $textZoom%",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.ink
                            )
                            val incInteraction = remember { MutableInteractionSource() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .velaPressScale(incInteraction, pressedScale = 0.85f)
                                    .clip(CircleShape)
                                    .clickable(interactionSource = incInteraction, indication = null) { onZoomChange(textZoom + 10) }
                            ) {
                                Text("A", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.ink)
                            }
                        }
                    }
                    SheetSpacer(14.dp)
                }

                // Page Tools group
                if (onWebPage) {
                    GroupedCard {
                        MenuListRow(Icons.Outlined.MenuBook, stringResource(R.string.menu_reader_mode), onReaderMode, testTag = "menu_reader")
                        VelaDivider(50.dp)
                        MenuListRow(Icons.Outlined.FindInPage, stringResource(R.string.menu_find_in_page), onFindInPage, testTag = "menu_find")
                        VelaDivider(50.dp)
                        MenuListRow(
                            Icons.Outlined.DesktopWindows,
                            stringResource(if (desktopSite) R.string.menu_mobile_site else R.string.menu_desktop_site),
                            onToggleDesktop,
                            active = desktopSite
                        )
                        VelaDivider(50.dp)
                        MenuListRow(Icons.Outlined.Translate, stringResource(R.string.menu_translate), onTranslate)
                        VelaDivider(50.dp)
                        MenuListRow(
                            if (isSpeaking) Icons.Outlined.StopCircle else Icons.Outlined.RecordVoiceOver,
                            stringResource(if (isSpeaking) R.string.menu_listen_stop else R.string.menu_listen),
                            onListen,
                            active = isSpeaking
                        )
                        VelaDivider(50.dp)
                        MenuListRow(
                            Icons.Outlined.Shield,
                            stringResource(if (shieldActive) R.string.menu_shield_on else R.string.menu_shield_off),
                            onToggleShield,
                            active = shieldActive
                        )
                    }
                    SheetSpacer(14.dp)

                    // Save & Export group
                    GroupedCard {
                        MenuListRow(Icons.Outlined.BookmarkAdd, stringResource(R.string.menu_add_bookmark), onAddBookmark)
                        VelaDivider(50.dp)
                        MenuListRow(Icons.Outlined.Book, stringResource(R.string.menu_save_reading), onSaveReadingList)
                        VelaDivider(50.dp)
                        MenuListRow(Icons.Outlined.CameraAlt, stringResource(R.string.menu_screenshot), onScreenshot)
                        VelaDivider(50.dp)
                        MenuListRow(Icons.Outlined.PictureAsPdf, stringResource(R.string.menu_save_pdf), onSavePdf)
                        VelaDivider(50.dp)
                        MenuListRow(Icons.Outlined.AddToHomeScreen, stringResource(R.string.menu_add_home), onAddToHomeScreen)
                    }
                    SheetSpacer(14.dp)
                }

                // App Destinations
                GroupedCard {
                    MenuListRow(Icons.Outlined.Download, stringResource(R.string.menu_downloads), onOpenDownloads, testTag = "menu_downloads")
                    VelaDivider(50.dp)
                    MenuListRow(Icons.Outlined.Settings, stringResource(R.string.menu_settings), onOpenSettings, testTag = "menu_settings")
                }
            }
        }
    }
}

@Composable
private fun QuickPillAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val colors = Vela.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .velaPressScale(interaction, enabled = enabled, pressedScale = 0.93f)
            .liquidGlass(
                tone = GlassTone.CARD,
                shape = RoundedCornerShape(18.dp),
                elevation = 6.dp,
                borderWidth = 0.85.dp
            )
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) { onClick() }
            .padding(vertical = 12.dp, horizontal = 6.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) colors.accent else colors.inkSecondary.copy(alpha = 0.4f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = if (enabled) colors.ink else colors.inkSecondary.copy(alpha = 0.4f),
            maxLines = 1
        )
    }
}

@Composable
private fun MenuListRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    active: Boolean = false,
    testTag: String = ""
) {
    val colors = Vela.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .velaPressScale(interaction, pressedScale = 0.97f, pressedAlpha = 0.82f)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(horizontal = 14.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) colors.accent else colors.ink,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
            color = if (active) colors.accent else colors.ink,
            modifier = Modifier.weight(1f)
        )
    }
}
