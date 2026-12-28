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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.ResumableDownloader
import com.example.data.AdBlocker
import com.example.data.BookmarkEntity
import com.example.data.BrowserPreferences
import com.example.data.BrowserPrefs
import com.example.data.BrowserRepository
import com.example.data.ClosedTabEntity
import com.example.data.DownloadEntity
import com.example.data.HistoryEntity
import com.example.data.OfflinePageEntity
import com.example.data.ProjectSpaceEntity
import com.example.data.SiteSettingEntity
import com.example.data.UrlUtils
import com.example.data.UsageDailyEntity
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassDivider
import com.example.ui.theme.NoirGlassGroupCard
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassSectionLabel
import com.example.ui.theme.NoirGlassSheetContainer
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    prefs: BrowserPrefs,
    isAdBlockUpdating: Boolean,
    onDismiss: () -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetAppearanceMode: (String) -> Unit,
    onPickWallpaper: () -> Unit,
    onResetWallpaper: () -> Unit,
    onToggleDesktop: (Boolean) -> Unit,
    onToggleAdBlock: (Boolean) -> Unit,
    onUpdateAdBlockList: () -> Unit,
    onAutoCloseModeChange: (String) -> Unit,
    onTextZoomChange: (Int) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onTogglePrivateLock: (Boolean) -> Unit,
    onSetDefaultBrowser: () -> Unit,
    onOpenSitePermissions: () -> Unit,
    onOpenUsageStats: () -> Unit,
    onClearCacheOnly: () -> Unit,
    onRequestClearAllData: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    fun matches(vararg labels: String): Boolean = q.isEmpty() || labels.any { it.lowercase().contains(q) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        NoirGlassSheetContainer(testTag = "settings_sheet") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )

                // Settings search bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .noirGlassSurface(tier = NoirGlassTier.CARD, shape = RoundedCornerShape(18.dp), elevationOverride = 1.dp)
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.settings_search_hint), fontSize = 14.sp) },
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
                        modifier = Modifier.weight(1f).testTag("settings_search_input")
                    )
                }

                // General section
                if (matches("language", "ভাষা", "appearance", "theme", "light", "dark", "day", "night", "system", "থিম", "দিন", "রাত", "wallpaper", "ওয়ালপেপার", "gallery", "photo", "default", "browser", "ডিফল্ট")) {
                    NoirGlassSectionLabel(stringResource(R.string.settings_section_general))
                    NoirGlassGroupCard {
                        if (matches("appearance", "theme", "light", "dark", "day", "night", "system", "থিম", "দিন", "রাত")) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (colors.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.settings_appearance_title), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val modes = listOf(
                                        BrowserPreferences.APPEARANCE_LIGHT to R.string.appearance_light,
                                        BrowserPreferences.APPEARANCE_DARK to R.string.appearance_dark,
                                        BrowserPreferences.APPEARANCE_SYSTEM to R.string.appearance_system
                                    )
                                    modes.forEach { (key, labelRes) ->
                                        val selected = prefs.appearanceMode == key
                                        NoirGlassCapsule(
                                            onClick = { onSetAppearanceMode(key) },
                                            tier = if (selected) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            testTag = "appearance_$key"
                                        ) {
                                            Text(
                                                text = stringResource(labelRes),
                                                color = if (selected) colors.accent else colors.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            NoirGlassDivider()
                        }

                        if (matches("language", "ভাষা")) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Language, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.settings_language_title), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NoirGlassCapsule(
                                        onClick = { onSetLanguage("en") },
                                        tier = if (prefs.language == "en") NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("English", color = if (prefs.language == "en") colors.accent else colors.textPrimary, fontWeight = FontWeight.SemiBold) }
                                    NoirGlassCapsule(
                                        onClick = { onSetLanguage("bn") },
                                        tier = if (prefs.language == "bn") NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("বাংলা", color = if (prefs.language == "bn") colors.accent else colors.textPrimary, fontWeight = FontWeight.SemiBold) }
                                }
                            }
                            NoirGlassDivider()
                        }

                        if (matches("wallpaper", "ওয়ালপেপার", "gallery", "photo")) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Image, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.settings_wallpaper_title), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NoirGlassCapsule(
                                        onClick = onPickWallpaper,
                                        tier = NoirGlassTier.ACCENT,
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        testTag = "settings_pick_wallpaper"
                                    ) { Text(stringResource(R.string.settings_wallpaper_pick), color = colors.accent, fontSize = 13.sp, maxLines = 1) }
                                    if (prefs.wallpaperPath.isNotBlank()) {
                                        NoirGlassCapsule(
                                            onClick = onResetWallpaper,
                                            tier = NoirGlassTier.CARD,
                                            modifier = Modifier.height(48.dp)
                                        ) { Text(stringResource(R.string.settings_wallpaper_reset), color = colors.textSecondary, fontSize = 13.sp) }
                                    }
                                }
                            }
                            NoirGlassDivider()
                        }

                        if (matches("default", "browser", "ডিফল্ট")) {
                            SettingsActionRow(
                                icon = Icons.Outlined.OpenInBrowser,
                                title = stringResource(R.string.settings_default_browser_title),
                                desc = stringResource(R.string.settings_default_browser_desc),
                                onClick = onSetDefaultBrowser
                            )
                        }
                    }
                }

                // Browsing & Ad Block section
                if (matches("desktop", "ডেস্কটপ", "ad block", "adblock", "filter", "text", "size", "zoom", "auto", "close", "tab", "অ্যাড", "লেখার", "ট্যাব")) {
                    NoirGlassSectionLabel(stringResource(R.string.settings_section_browsing))
                    NoirGlassGroupCard {
                        if (matches("desktop", "ডেস্কটপ")) {
                            SettingsToggleRow(
                                icon = Icons.Outlined.DesktopWindows,
                                title = stringResource(R.string.more_desktop_title),
                                desc = stringResource(R.string.more_desktop_desc),
                                checked = prefs.desktopSite,
                                onCheckedChange = onToggleDesktop
                            )
                            NoirGlassDivider()
                        }
                        if (matches("ad block", "adblock", "filter", "অ্যাড")) {
                            SettingsToggleRow(
                                icon = Icons.Outlined.Shield,
                                title = stringResource(R.string.settings_adblock_title),
                                desc = stringResource(R.string.settings_adblock_rules, AdBlocker.totalRuleCount()),
                                checked = prefs.adBlockEnabled,
                                onCheckedChange = onToggleAdBlock
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isAdBlockUpdating) { onUpdateAdBlockList() }
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                if (isAdBlockUpdating) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = colors.accent, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(if (isAdBlockUpdating) R.string.settings_adblock_updating else R.string.settings_adblock_update),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.accent
                                )
                            }
                            NoirGlassDivider()
                        }
                        if (matches("auto", "close", "tab", "ট্যাব")) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.settings_autoclose_title), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val options = listOf(
                                        BrowserPreferences.AUTO_CLOSE_NEVER to R.string.autoclose_never,
                                        BrowserPreferences.AUTO_CLOSE_1D to R.string.autoclose_1d,
                                        BrowserPreferences.AUTO_CLOSE_1W to R.string.autoclose_1w,
                                        BrowserPreferences.AUTO_CLOSE_1M to R.string.autoclose_1m
                                    )
                                    options.forEach { (key, labelRes) ->
                                        val selected = prefs.autoCloseTabsMode == key
                                        NoirGlassCapsule(
                                            onClick = { onAutoCloseModeChange(key) },
                                            tier = if (selected) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text(
                                                text = stringResource(labelRes),
                                                fontSize = 11.5.sp,
                                                color = if (selected) colors.accent else colors.textPrimary,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            NoirGlassDivider()
                        }
                        if (matches("text", "size", "zoom", "লেখার")) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.FormatSize, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.more_text_zoom_title), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    Text("${prefs.textZoom}%", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                                }
                                Slider(
                                    value = prefs.textZoom.toFloat(),
                                    onValueChange = { onTextZoomChange(it.toInt()) },
                                    valueRange = 75f..150f,
                                    steps = 14,
                                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                                )
                            }
                        }
                    }
                }

                // Security & Permissions section
                if (matches("lock", "fingerprint", "private", "permission", "site", "camera", "mic", "location", "লক", "গোপন", "ক্যামেরা", "মাইক", "অবস্থান", "অনুমতি")) {
                    NoirGlassSectionLabel(stringResource(R.string.settings_section_security))
                    NoirGlassGroupCard {
                        SettingsToggleRow(
                            icon = Icons.Outlined.Fingerprint,
                            title = stringResource(R.string.settings_applock_title),
                            desc = stringResource(R.string.settings_applock_desc),
                            checked = prefs.appLockEnabled,
                            onCheckedChange = onToggleAppLock
                        )
                        NoirGlassDivider()
                        SettingsToggleRow(
                            icon = Icons.Outlined.VisibilityOff,
                            title = stringResource(R.string.settings_privatelock_title),
                            desc = stringResource(R.string.settings_privatelock_desc),
                            checked = prefs.privateLockEnabled,
                            onCheckedChange = onTogglePrivateLock
                        )
                        NoirGlassDivider()
                        SettingsActionRow(
                            icon = Icons.Outlined.Videocam,
                            title = stringResource(R.string.settings_site_permissions_title),
                            desc = stringResource(R.string.settings_site_permissions_desc),
                            onClick = onOpenSitePermissions
                        )
                    }
                }

                // Storage & Stats section
                if (matches("cache", "clear", "data", "usage", "stats", "privacy", "report", "ক্যাশ", "ডেটা", "ব্যবহার", "গোপনীয়তা")) {
                    NoirGlassSectionLabel(stringResource(R.string.settings_section_storage))
                    NoirGlassGroupCard {
                        SettingsActionRow(
                            icon = Icons.Outlined.DataUsage,
                            title = stringResource(R.string.privacy_report_title),
                            desc = stringResource(R.string.usage_disclaimer),
                            onClick = onOpenUsageStats
                        )
                        NoirGlassDivider()
                        SettingsActionRow(
                            icon = Icons.Outlined.CleaningServices,
                            title = stringResource(R.string.settings_clear_cache_title),
                            desc = stringResource(R.string.settings_clear_cache_desc),
                            onClick = onClearCacheOnly
                        )
                        NoirGlassDivider()
                        SettingsActionRow(
                            icon = Icons.Outlined.DeleteForever,
                            title = stringResource(R.string.settings_clear_title),
                            desc = stringResource(R.string.settings_clear_desc),
                            tint = colors.danger,
                            onClick = onRequestClearAllData
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = PothTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = colors.textPrimary)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    desc: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val colors = PothTheme.colors
    val resolvedTint = tint ?: colors.accent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = resolvedTint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = if (tint != null) tint else colors.textPrimary)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpacesSheet(
    spaces: List<ProjectSpaceEntity>,
    activeSpaceId: String,
    isMultiProfileSupported: Boolean,
    onDismiss: () -> Unit,
    onSelectSpace: (String) -> Unit,
    onCreateSpace: () -> Unit,
    onEditSpace: (ProjectSpaceEntity) -> Unit,
    onRequestDeleteSpace: (ProjectSpaceEntity) -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "spaces_sheet") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                Text(stringResource(R.string.spaces_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                NoirGlassCapsule(onClick = onCreateSpace, tier = NoirGlassTier.ACCENT, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), modifier = Modifier.height(38.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.spaces_add), color = colors.accent, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                }
            }

            if (!isMultiProfileSupported) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .noirGlassSurface(tier = NoirGlassTier.DANGER, shape = RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.danger, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.spaces_multi_unsupported), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                items(spaces, key = { it.id }) { space ->
                    val active = space.id == activeSpaceId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .noirGlassSurface(
                                tier = if (active) NoirGlassTier.ACCENT else NoirGlassTier.CARD,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectSpace(space.id) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(space.colorHex)))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(space.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                            val sub = space.note.ifBlank { if (space.id == DownloadEntity.DEFAULT_SPACE_ID) stringResource(R.string.spaces_default_note) else "" }
                            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (active) {
                            Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.spaces_active_label), tint = colors.accent)
                        }
                        IconButton(onClick = { onEditSpace(space) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.spaces_edit), tint = colors.textSecondary)
                        }
                        if (space.id != DownloadEntity.DEFAULT_SPACE_ID) {
                            IconButton(onClick = { onRequestDeleteSpace(space) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.shortcut_delete), tint = colors.danger)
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
fun SavedPagesSheet(
    bookmarks: List<BookmarkEntity>,
    onDismiss: () -> Unit,
    onSaveCurrent: () -> Unit,
    onOpenBookmark: (String) -> Unit,
    onRemoveBookmark: (String) -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "saved_pages_sheet") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                Text(stringResource(R.string.saved_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                NoirGlassPrimaryButton(onClick = onSaveCurrent, height = 40.dp, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.saved_add_current), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            if (bookmarks.isEmpty()) {
                Text(stringResource(R.string.saved_empty), color = colors.textSecondary, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(bookmarks, key = { it.url }) { bm ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onOpenBookmark(bm.url) }.padding(horizontal = 10.dp, vertical = 10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bm.title, color = colors.textPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(UrlUtils.displayDomain(bm.url), color = colors.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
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
fun HistorySheet(
    history: List<HistoryEntity>,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "history_sheet") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                Text(stringResource(R.string.history_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearAll) { Text(stringResource(R.string.history_clear_all), color = colors.danger) }
                }
            }
            if (history.isEmpty()) {
                Text(stringResource(R.string.history_empty), color = colors.textSecondary, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    items(history, key = { it.id }) { item ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(item.url) }.padding(horizontal = 10.dp, vertical = 10.dp)) {
                            Icon(Icons.Outlined.History, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = colors.textPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.domain, color = colors.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflinePagesSheet(
    pages: List<OfflinePageEntity>,
    onDismiss: () -> Unit,
    onOpenPage: (OfflinePageEntity) -> Unit,
    onDeletePage: (OfflinePageEntity) -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "offline_pages_sheet") {
            Text(stringResource(R.string.more_offline_pages_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary, modifier = Modifier.padding(6.dp))
            if (pages.isEmpty()) {
                Text(stringResource(R.string.offline_empty), color = colors.textSecondary, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(pages, key = { it.id }) { page ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onOpenPage(page) }.padding(10.dp)) {
                            Icon(Icons.Outlined.OfflinePin, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(page.title, color = colors.textPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${UrlUtils.displayDomain(page.url)} • ${ResumableDownloader.formatBytes(page.sizeBytes)}", color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onDeletePage(page) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.download_delete), tint = colors.danger)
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
fun ClosedTabsSheet(
    closedTabs: List<ClosedTabEntity>,
    onDismiss: () -> Unit,
    onReopen: (ClosedTabEntity) -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "closed_tabs_sheet") {
            Text(stringResource(R.string.closed_tabs_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary, modifier = Modifier.padding(6.dp))
            if (closedTabs.isEmpty()) {
                Text(stringResource(R.string.closed_tabs_empty), color = colors.textSecondary, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(closedTabs, key = { it.id }) { tab ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onReopen(tab) }.padding(10.dp)) {
                            Icon(Icons.Outlined.History, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tab.title, color = colors.textPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(UrlUtils.displayDomain(tab.url), color = colors.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                            Text(stringResource(R.string.closed_tabs_reopen), color = colors.accent, style = MaterialTheme.typography.labelLarge)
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
fun SitePermissionsSheet(
    settings: List<SiteSettingEntity>,
    onDismiss: () -> Unit,
    onUpdate: (host: String, cam: Boolean?, mic: Boolean?, loc: Boolean?) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = PothTheme.colors
    val permItems = settings.filter { it.cameraAllowed != null || it.micAllowed != null || it.locationAllowed != null }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun nextState(current: Boolean?): Boolean? = when (current) {
        null -> true
        true -> false
        false -> null
    }
    @Composable
    fun labelFor(baseRes: Int, value: Boolean?): String {
        val stateRes = when (value) {
            true -> R.string.perm_allow
            false -> R.string.perm_block
            null -> R.string.site_perm_ask
        }
        return "${stringResource(baseRes)} • ${stringResource(stateRes)}"
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "site_permissions_sheet") {
            Text(stringResource(R.string.settings_site_permissions_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary, modifier = Modifier.padding(6.dp))
            if (permItems.isEmpty()) {
                Text(stringResource(R.string.site_permissions_empty), color = colors.textSecondary, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                    items(permItems, key = { it.host }) { site ->
                        Column(modifier = Modifier.fillMaxWidth().noirGlassSurface(tier = NoirGlassTier.CARD, shape = RoundedCornerShape(16.dp)).padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(site.host, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDelete(site.host) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.download_delete), tint = colors.danger)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (site.cameraAllowed != null) {
                                    val camLabel = labelFor(R.string.perm_camera, site.cameraAllowed)
                                    NoirGlassCapsule(
                                        onClick = { onUpdate(site.host, nextState(site.cameraAllowed), site.micAllowed, site.locationAllowed) },
                                        tier = if (site.cameraAllowed == true) NoirGlassTier.ACCENT else if (site.cameraAllowed == false) NoirGlassTier.DANGER else NoirGlassTier.CARD,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Videocam, contentDescription = camLabel, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(camLabel, fontSize = 12.5.sp)
                                    }
                                }
                                if (site.micAllowed != null) {
                                    val micLabel = labelFor(R.string.perm_mic, site.micAllowed)
                                    NoirGlassCapsule(
                                        onClick = { onUpdate(site.host, site.cameraAllowed, nextState(site.micAllowed), site.locationAllowed) },
                                        tier = if (site.micAllowed == true) NoirGlassTier.ACCENT else if (site.micAllowed == false) NoirGlassTier.DANGER else NoirGlassTier.CARD,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Mic, contentDescription = micLabel, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(micLabel, fontSize = 12.5.sp)
                                    }
                                }
                                if (site.locationAllowed != null) {
                                    val locLabel = labelFor(R.string.perm_location, site.locationAllowed)
                                    NoirGlassCapsule(
                                        onClick = { onUpdate(site.host, site.cameraAllowed, site.micAllowed, nextState(site.locationAllowed)) },
                                        tier = if (site.locationAllowed == true) NoirGlassTier.ACCENT else if (site.locationAllowed == false) NoirGlassTier.DANGER else NoirGlassTier.CARD,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.LocationOn, contentDescription = locLabel, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(locLabel, fontSize = 12.5.sp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageStatsSheet(
    usageDaily: List<UsageDailyEntity>,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    val todayKey = remember { BrowserRepository.todayKey() }
    val monthPrefix = remember(todayKey) { todayKey.take(7) }
    val todayItem = usageDaily.firstOrNull { it.dayKey == todayKey }
    val monthBytes = usageDaily.filter { it.dayKey.startsWith(monthPrefix) }.sumOf { it.bytesUsed }
    val monthAds = usageDaily.filter { it.dayKey.startsWith(monthPrefix) }.sumOf { it.adsBlocked }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Color.Transparent, dragHandle = null) {
        NoirGlassSheetContainer(testTag = "usage_stats_sheet") {
            Text(stringResource(R.string.privacy_report_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary, modifier = Modifier.padding(6.dp))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                UsageStatCard(
                    title = stringResource(R.string.usage_today),
                    dataValue = ResumableDownloader.formatBytes(todayItem?.bytesUsed ?: 0L),
                    adsValue = (todayItem?.adsBlocked ?: 0L).toString(),
                    modifier = Modifier.weight(1f)
                )
                UsageStatCard(
                    title = stringResource(R.string.usage_month),
                    dataValue = ResumableDownloader.formatBytes(monthBytes),
                    adsValue = monthAds.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.usage_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun UsageStatCard(title: String, dataValue: String, adsValue: String, modifier: Modifier = Modifier) {
    val colors = PothTheme.colors
    Column(
        modifier = modifier
            .noirGlassSurface(tier = NoirGlassTier.CARD, shape = RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = colors.accent)
        Spacer(Modifier.height(8.dp))
        Text(dataValue, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
        Text(stringResource(R.string.usage_data_used), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Spacer(Modifier.height(10.dp))
        Text(adsValue, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.accent)
        Text(stringResource(R.string.usage_ads_blocked), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}
