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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AutoClosePolicy
import com.example.core.BrowserConfig
import com.example.core.SearchProvider
import com.example.core.ThemeMode
import com.example.design.GroupedCard
import com.example.design.SectionHeader
import com.example.design.SheetHandle
import com.example.design.SheetSpacer
import com.example.design.SheetSurface
import com.example.design.Vela
import com.example.design.VelaDivider
import com.example.engine.DownloadEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    config: BrowserConfig,
    onDismiss: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onPickWallpaper: () -> Unit,
    onResetWallpaper: () -> Unit,
    onSearchProviderChange: (SearchProvider) -> Unit,
    onDesktopDefaultChange: (Boolean) -> Unit,
    onTextZoomChange: (Int) -> Unit,
    onAutoCloseChange: (AutoClosePolicy) -> Unit,
    onSetDefaultBrowser: () -> Unit,
    onShieldChange: (Boolean) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onRequestClearData: () -> Unit
) {
    val colors = Vela.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        SheetSurface(testTag = "settings_sheet") {
            SheetHandle()
            SheetSpacer(10.dp)
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink
            )
            SheetSpacer(10.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Appearance (Default: Light / Day Mode)
                SectionHeader(stringResource(R.string.settings_section_appearance))
                GroupedCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (colors.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.settings_appearance), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.ink)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val items = listOf(
                                ThemeMode.LIGHT to R.string.theme_light,
                                ThemeMode.DARK to R.string.theme_dark,
                                ThemeMode.SYSTEM to R.string.theme_system
                            )
                            items.forEach { (mode, labelRes) ->
                                val selected = config.themeMode == mode
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) colors.accent else colors.canvas)
                                        .clickable { onThemeChange(mode) }
                                        .testTag("settings_theme_${mode.key}")
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else colors.ink
                                    )
                                }
                            }
                        }
                    }
                    VelaDivider()
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Image, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.settings_wallpaper), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.ink)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.accentSoft)
                                    .clickable { onPickWallpaper() }
                            ) {
                                Text(stringResource(R.string.settings_wallpaper_pick), style = MaterialTheme.typography.labelLarge, color = colors.accent)
                            }
                            if (config.wallpaperPath.isNotBlank()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.canvas)
                                        .clickable { onResetWallpaper() }
                                ) {
                                    Text(stringResource(R.string.settings_wallpaper_reset), style = MaterialTheme.typography.labelLarge, color = colors.ink)
                                }
                            }
                        }
                    }
                }

                SheetSpacer(14.dp)
                SectionHeader(stringResource(R.string.settings_section_general))
                GroupedCard {
                    // Search Engine
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.settings_search_engine), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.ink)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            SearchProvider.entries.forEach { provider ->
                                val selected = config.searchProvider == provider
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) colors.accent else colors.canvas)
                                        .clickable { onSearchProviderChange(provider) }
                                ) {
                                    Text(
                                        text = provider.label.take(6),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.White else colors.ink
                                    )
                                }
                            }
                        }
                    }
                    VelaDivider()
                    SwitchRow(
                        icon = Icons.Outlined.DesktopWindows,
                        title = stringResource(R.string.settings_desktop_default),
                        checked = config.desktopDefault,
                        onCheckedChange = onDesktopDefaultChange
                    )
                    VelaDivider()
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.FormatSize, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.settings_text_zoom), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.ink, modifier = Modifier.weight(1f))
                            Text("${config.textZoom}%", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                        }
                        Slider(
                            value = config.textZoom.toFloat(),
                            onValueChange = { onTextZoomChange(it.toInt()) },
                            valueRange = 75f..150f,
                            steps = 14,
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                        )
                    }
                    VelaDivider()
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.settings_auto_close), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.ink)
                        }
                        Spacer(Modifier.height(10.dp))
                        val policies = listOf(
                            AutoClosePolicy.MANUAL to R.string.auto_close_manual,
                            AutoClosePolicy.ONE_DAY to R.string.auto_close_day,
                            AutoClosePolicy.ONE_WEEK to R.string.auto_close_week,
                            AutoClosePolicy.ONE_MONTH to R.string.auto_close_month
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            policies.forEach { (policy, res) ->
                                val selected = config.autoClosePolicy == policy
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) colors.accent else colors.canvas)
                                        .clickable { onAutoCloseChange(policy) }
                                ) {
                                    Text(
                                        text = when (policy) {
                                            AutoClosePolicy.MANUAL -> "Off"
                                            AutoClosePolicy.ONE_DAY -> "1d"
                                            AutoClosePolicy.ONE_WEEK -> "1w"
                                            AutoClosePolicy.ONE_MONTH -> "1m"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.White else colors.ink
                                    )
                                }
                            }
                        }
                    }
                    VelaDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetDefaultBrowser() }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_default_browser), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.ink)
                            Text(stringResource(R.string.settings_default_browser_sub), style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        }
                    }
                }

                SheetSpacer(14.dp)
                SectionHeader(stringResource(R.string.settings_section_privacy))
                GroupedCard {
                    SwitchRow(
                        icon = Icons.Outlined.Shield,
                        title = stringResource(R.string.settings_shield_title),
                        subtitle = stringResource(R.string.settings_shield_sub),
                        checked = config.shieldEnabled,
                        onCheckedChange = onShieldChange
                    )
                    VelaDivider()
                    SwitchRow(
                        icon = Icons.Outlined.Fingerprint,
                        title = stringResource(R.string.settings_app_lock),
                        checked = config.appLockEnabled,
                        onCheckedChange = onAppLockChange
                    )
                    VelaDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRequestClearData() }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.destructive, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.settings_clear_data),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = colors.destructive
                        )
                    }
                }

                SheetSpacer(14.dp)
                SectionHeader(stringResource(R.string.settings_section_about))
                GroupedCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "${stringResource(R.string.app_name)} · ${stringResource(R.string.settings_version)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.settings_stats,
                                config.trackersBlockedTotal.toInt(),
                                DownloadEngine.formatBytes(config.bytesDownloadedTotal)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                }
                SheetSpacer(8.dp)
            }
        }
    }
}

@Composable
private fun SwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = Vela.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = colors.ink)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent)
        )
    }
}
