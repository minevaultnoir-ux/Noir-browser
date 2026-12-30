package com.example.features

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.PermissionKind
import com.example.core.PermissionRequestUi
import com.example.core.ReaderArticle
import com.example.core.ReaderTheme
import com.example.core.TabGroupRecord
import com.example.design.GlassTone
import com.example.design.GroupedCard
import com.example.design.SheetHandle
import com.example.design.SheetSpacer
import com.example.design.SheetSurface
import com.example.design.Vela
import com.example.design.VelaDivider
import com.example.design.VelaLogoMark
import com.example.design.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderModeSheet(
    article: ReaderArticle,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var readerTheme by remember { mutableStateOf(ReaderTheme.LIGHT) }
    var fontSize by remember { mutableFloatStateOf(17f) }

    val (bg, fg, sub) = when (readerTheme) {
        ReaderTheme.LIGHT -> Triple(Color(0xFFFFFFFF), Color(0xFF111111), Color(0xFF666666))
        ReaderTheme.SEPIA -> Triple(Color(0xFFF6EFE1), Color(0xFF3E3021), Color(0xFF7B6751))
        ReaderTheme.DARK -> Triple(Color(0xFF18181A), Color(0xFFF2F2F7), Color(0xFF98989F))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg)
                .padding(horizontal = 22.dp, vertical = 14.dp)
        ) {
            SheetHandle()
            SheetSpacer(10.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderTheme.entries.forEach { t ->
                        val chipBg = when (t) {
                            ReaderTheme.LIGHT -> Color(0xFFF2F2F7)
                            ReaderTheme.SEPIA -> Color(0xFFE7DAC0)
                            ReaderTheme.DARK -> Color(0xFF2C2C2E)
                        }
                        val selected = readerTheme == t
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(chipBg)
                                .border(
                                    width = if (selected) 2.dp else 0.75.dp,
                                    color = if (selected) Vela.colors.accent else fg.copy(alpha = 0.2f),
                                    shape = CircleShape
                                )
                                .clickable { readerTheme = t }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { fontSize = (fontSize - 2f).coerceAtLeast(14f) }) { Text("A-", color = fg) }
                    TextButton(onClick = { fontSize = (fontSize + 2f).coerceAtMost(24f) }) { Text("A+", color = fg) }
                }
            }
            SheetSpacer(10.dp)
            Column(modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                Text(
                    text = article.title,
                    fontSize = (fontSize + 7).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    lineHeight = (fontSize + 13).sp,
                    color = fg
                )
                if (article.byline.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(article.byline, fontSize = 13.sp, color = sub)
                }
                Spacer(Modifier.height(16.dp))
                article.paragraphs.forEach { para ->
                    Text(
                        text = para,
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 1.55f).sp,
                        fontFamily = FontFamily.Serif,
                        color = fg
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
fun FavoriteEditorDialog(
    isEdit: Boolean,
    initialTitle: String,
    initialUrl: String,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (isEdit) R.string.favorite_edit else R.string.favorite_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.favorite_title_label)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.favorite_url_label)) },
                    singleLine = true
                )
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.action_delete), color = Vela.colors.destructive)
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
        confirmButton = {
            TextButton(enabled = url.isNotBlank(), onClick = { onSave(title, url) }) {
                Text(stringResource(R.string.action_save))
            }
        }
    )
}

@Composable
fun GroupEditorDialog(
    isRename: Boolean,
    initialName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (isRename) R.string.tabs_rename_group else R.string.tabs_new_group)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.group_name_label)) },
                singleLine = true
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name) }) { Text(stringResource(R.string.action_save)) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveTabSheet(
    groups: List<TabGroupRecord>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        SheetSurface {
            SheetHandle()
            SheetSpacer(10.dp)
            Text(stringResource(R.string.tabs_move_group), style = MaterialTheme.typography.titleMedium, color = Vela.colors.ink)
            SheetSpacer(10.dp)
            GroupedCard {
                groups.forEachIndexed { idx, g ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(g.id) }.padding(14.dp)
                    ) {
                        Text(g.name, style = MaterialTheme.typography.bodyLarge, color = Vela.colors.ink)
                    }
                    if (idx != groups.lastIndex) VelaDivider()
                }
            }
        }
    }
}

@Composable
fun SimpleConfirmDialog(
    title: String,
    body: String,
    confirmText: String,
    destructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = if (destructive) Vela.colors.destructive else Vela.colors.accent)
            }
        }
    )
}

@Composable
fun SslWarningDialog(host: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Security, contentDescription = null, tint = Vela.colors.destructive) },
        title = { Text(stringResource(R.string.ssl_warning_title)) },
        text = { Text(stringResource(R.string.ssl_warning_body, host)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        }
    )
}

@Composable
fun SitePermissionDialog(
    request: PermissionRequestUi,
    onAllow: () -> Unit,
    onBlock: () -> Unit
) {
    val kindLabel = stringResource(
        when (request.kind) {
            PermissionKind.CAMERA -> R.string.perm_camera
            PermissionKind.MICROPHONE -> R.string.perm_mic
            PermissionKind.LOCATION -> R.string.perm_location
        }
    )
    AlertDialog(
        onDismissRequest = onBlock,
        title = { Text(stringResource(R.string.permission_title)) },
        text = { Text(stringResource(R.string.permission_body, request.host, kindLabel)) },
        dismissButton = { TextButton(onClick = onBlock) { Text(stringResource(R.string.action_block)) } },
        confirmButton = { TextButton(onClick = onAllow) { Text(stringResource(R.string.action_allow)) } }
    )
}

@Composable
fun LockOverlay(onUnlock: () -> Unit) {
    val colors = Vela.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().background(colors.canvas).padding(32.dp)
    ) {
        VelaLogoMark(size = 76.dp)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineSmall, color = colors.ink)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.lock_subtitle), style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
        Spacer(Modifier.height(22.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(48.dp)
                .liquidGlass(
                    tone = GlassTone.ACCENT,
                    shape = CircleShape,
                    elevation = 10.dp,
                    borderWidth = 1.dp
                )
                .clickable { onUnlock() }
                .padding(horizontal = 28.dp)
        ) {
            Text(stringResource(R.string.lock_button), fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}
