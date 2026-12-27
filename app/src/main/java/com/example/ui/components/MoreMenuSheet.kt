package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.PothTheme

/**
 * "More" bottom sheet with exact required order:
 * 1. Desktop site (on/off switch, visible first)
 * 2. Translate to Bangla
 * 3. Save page
 * 4. Downloads
 * 5. History
 * 6. Private browsing (on/off switch)
 * 7. Night mode (on/off switch)
 * 8. Settings
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreMenuSheet(
    desktopSite: Boolean,
    privateMode: Boolean,
    nightMode: Boolean,
    onToggleDesktopSite: (Boolean) -> Unit,
    onTranslateBangla: () -> Unit,
    onOpenSavedPages: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
    onTogglePrivateMode: (Boolean) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp)
                .testTag("more_menu_sheet")
        ) {
            Text(
                text = stringResource(R.string.more_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))

            // 1. Desktop site / ডেস্কটপ সাইট — visible FIRST with switch
            MenuSwitchRow(
                icon = Icons.Rounded.Computer,
                title = stringResource(R.string.more_desktop_title),
                description = stringResource(R.string.more_desktop_desc),
                checked = desktopSite,
                onCheckedChange = onToggleDesktopSite,
                testTag = "more_desktop_switch"
            )
            HorizontalDivider(color = colors.border)

            // 2. Translate / বাংলায় পড়ুন
            MenuActionRow(
                icon = Icons.Rounded.Translate,
                title = stringResource(R.string.more_translate_title),
                description = stringResource(R.string.more_translate_desc),
                onClick = onTranslateBangla,
                testTag = "more_translate"
            )
            HorizontalDivider(color = colors.border)

            // 3. Save page / পেজ রেখে দিন
            MenuActionRow(
                icon = Icons.Rounded.BookmarkBorder,
                title = stringResource(R.string.more_save_title),
                description = stringResource(R.string.more_save_desc),
                onClick = onOpenSavedPages,
                testTag = "more_save"
            )
            HorizontalDivider(color = colors.border)

            // 4. Downloads / ডাউনলোড
            MenuActionRow(
                icon = Icons.Rounded.Download,
                title = stringResource(R.string.more_downloads_title),
                description = stringResource(R.string.more_downloads_desc),
                onClick = onOpenDownloads,
                testTag = "more_downloads"
            )
            HorizontalDivider(color = colors.border)

            // 5. History / আগে যা দেখেছেন
            MenuActionRow(
                icon = Icons.Rounded.History,
                title = stringResource(R.string.more_history_title),
                description = stringResource(R.string.more_history_desc),
                onClick = onOpenHistory,
                testTag = "more_history"
            )
            HorizontalDivider(color = colors.border)

            // 6. Private browsing / গোপনে দেখুন
            MenuSwitchRow(
                icon = Icons.Rounded.VisibilityOff,
                title = stringResource(R.string.more_private_title),
                description = stringResource(R.string.more_private_desc),
                checked = privateMode,
                onCheckedChange = onTogglePrivateMode,
                testTag = "more_private_switch"
            )
            HorizontalDivider(color = colors.border)

            // 7. Night mode / রাতের রং
            MenuSwitchRow(
                icon = Icons.Rounded.DarkMode,
                title = stringResource(R.string.more_night_title),
                description = stringResource(R.string.more_night_desc),
                checked = nightMode,
                onCheckedChange = onToggleNightMode,
                testTag = "more_night_switch"
            )
            HorizontalDivider(color = colors.border)

            // 8. Settings / সেটিংস
            MenuActionRow(
                icon = Icons.Rounded.Settings,
                title = stringResource(R.string.more_settings_title),
                description = stringResource(R.string.more_settings_desc),
                onClick = onOpenSettings,
                testTag = "more_settings"
            )
        }
    }
}

@Composable
internal fun MenuActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    tint: Color? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = PothTheme.colors
    val iconColor = tint ?: colors.accent

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = tint ?: colors.textPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = colors.textSecondary
            )
        }
    }
}

@Composable
internal fun MenuSwitchRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = PothTheme.colors

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent
            )
        )
    }
}
