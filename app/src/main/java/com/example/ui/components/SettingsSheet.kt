package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.browser.WebViewPoolStatus
import com.example.data.AdBlocker
import com.example.data.UrlUtils
import com.example.data.UserPrefs
import com.example.ui.theme.NocturneTheme

@Composable
fun SettingsSheet(
    prefs: UserPrefs,
    activeUrl: String?,
    siteAdBlockEnabled: Boolean,
    poolStatus: WebViewPoolStatus,
    onToggleNightMode: (Boolean) -> Unit,
    onNightDimChange: (Float) -> Unit,
    onToggleGlobalAdBlock: (Boolean) -> Unit,
    onToggleSiteAdBlock: (host: String, enabled: Boolean) -> Unit,
    onOpenHomeCanvas: () -> Unit,
    onOpenHistory: (tab: Int) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenClearData: () -> Unit,
    onOpenGestureGuide: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette
    val activeHost = UrlUtils.extractHost(activeUrl)

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxSize()
            .background(palette.voidBg.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .testTag("settings_sheet")
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = palette.deepPanel,
            border = BorderStroke(1.dp, palette.borderGlow),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume */ }
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Nocturne Controls",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.ink
                        )
                        Text(
                            text = "Private · local only · zero telemetry",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSubtle
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close settings",
                            tint = palette.inkMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Night Mode Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, if (prefs.nightMode) palette.accent.copy(alpha = 0.55f) else palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.NightsStay,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Night mode",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.ink
                                    )
                                    Text(
                                        text = "Warm dim overlay & muted cards",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted
                                    )
                                }
                            }
                            Switch(
                                checked = prefs.nightMode,
                                onCheckedChange = onToggleNightMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.voidBg,
                                    checkedTrackColor = palette.accent
                                ),
                                modifier = Modifier.testTag("settings_night_mode_switch")
                            )
                        }
                        if (prefs.nightMode) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Warmth & dimness ${(prefs.nightDimIntensity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted
                            )
                            Slider(
                                value = prefs.nightDimIntensity,
                                onValueChange = onNightDimChange,
                                valueRange = 0.08f..0.45f,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.accent,
                                    activeTrackColor = palette.accent,
                                    inactiveTrackColor = palette.border
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Ad Blocking (Global + Per-Site)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = palette.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Local ad & popup shield",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.ink
                                    )
                                    Text(
                                        text = "${AdBlocker.ruleCount} local domains · Safe Browsing ON",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted
                                    )
                                }
                            }
                            Switch(
                                checked = prefs.globalAdBlockEnabled,
                                onCheckedChange = onToggleGlobalAdBlock,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.voidBg,
                                    checkedTrackColor = palette.secondary
                                ),
                                modifier = Modifier.testTag("settings_global_adblock_switch")
                            )
                        }
                        if (!activeHost.isNullOrBlank()) {
                            HorizontalDivider(
                                color = palette.border,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "This site (${activeHost.removePrefix("www.")})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.ink
                                    )
                                    Text(
                                        text = if (siteAdBlockEnabled && prefs.globalAdBlockEnabled) {
                                            "Blocking ads & trackers here"
                                        } else {
                                            "Paused for this domain"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkSubtle
                                    )
                                }
                                Switch(
                                    checked = siteAdBlockEnabled && prefs.globalAdBlockEnabled,
                                    enabled = prefs.globalAdBlockEnabled,
                                    onCheckedChange = { onToggleSiteAdBlock(activeHost, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = palette.voidBg,
                                        checkedTrackColor = palette.accent
                                    ),
                                    modifier = Modifier.testTag("settings_site_adblock_switch")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Memory Pool Info Chip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSurface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "WebView pool: ${poolStatus.liveCount} / ${poolStatus.maxLive} live" +
                                (if (poolStatus.isLowRamDevice) " (low-RAM limit)" else "") +
                                " · ${poolStatus.savedCount} saved",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Navigation Rows
                SettingsActionRow(
                    icon = Icons.Rounded.Dashboard,
                    title = "Home Canvas",
                    subtitle = "Kept cards, groups & linked notes",
                    onClick = {
                        onDismiss()
                        onOpenHomeCanvas()
                    },
                    testTag = "settings_home_canvas"
                )
                SettingsActionRow(
                    icon = Icons.Rounded.Bookmark,
                    title = "Bookmarks",
                    subtitle = "Saved favorite sites",
                    onClick = { onOpenHistory(1) },
                    testTag = "settings_bookmarks"
                )
                SettingsActionRow(
                    icon = Icons.Rounded.History,
                    title = "History",
                    subtitle = "Browse & manage visited pages",
                    onClick = { onOpenHistory(0) },
                    testTag = "settings_history"
                )
                SettingsActionRow(
                    icon = Icons.Rounded.Upload,
                    title = "Backup to file",
                    subtitle = "Export cards, notes, bookmarks & history (JSON)",
                    onClick = onExportBackup,
                    testTag = "settings_export_backup"
                )
                SettingsActionRow(
                    icon = Icons.Rounded.Download,
                    title = "Restore from file",
                    subtitle = "Import a saved Nocturne backup",
                    onClick = onImportBackup,
                    testTag = "settings_import_backup"
                )
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Clear browsing data",
                    subtitle = "Cookies, cache, site storage & history",
                    isDestructive = true,
                    onClick = onOpenClearData,
                    testTag = "settings_clear_data"
                )
                SettingsActionRow(
                    icon = Icons.Rounded.HelpOutline,
                    title = "Gesture guide",
                    subtitle = "View the thumb wheel & card swipe tips",
                    onClick = onOpenGestureGuide,
                    testTag = "settings_gesture_guide"
                )
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = NocturneTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 11.dp, horizontal = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isDestructive) palette.danger else palette.accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isDestructive) palette.danger else palette.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted
            )
        }
    }
}
