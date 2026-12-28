package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.browser.QrCodeGenerator
import com.example.data.DownloadEntity
import com.example.data.ProjectSpaceEntity
import com.example.data.ShortcutEntity
import com.example.data.UrlUtils
import com.example.ui.state.ExternalAppPrompt
import com.example.ui.state.SafeBrowsingPrompt
import com.example.ui.state.SitePermissionPrompt
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassDialogContainer
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme

private val SPACE_COLORS = listOf(
    0xFF0B7A5BL,
    0xFF1A73E8L,
    0xFF7B4FCEL,
    0xFFD93025L,
    0xFFE37400L,
    0xFF00897BL
)

@Composable
fun ShortcutEditorDialog(
    existing: ShortcutEntity?,
    onDismiss: () -> Unit,
    onSave: (existingId: String?, title: String, url: String) -> Unit,
    onDelete: (String) -> Unit,
    onMoveLeft: (String) -> Unit,
    onMoveRight: (String) -> Unit
) {
    val colors = PothTheme.colors
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var url by remember(existing) { mutableStateOf(existing?.url.orEmpty()) }

    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(
                text = stringResource(if (existing == null) R.string.shortcut_add_title else R.string.shortcut_edit_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.shortcut_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("shortcut_name_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text(stringResource(R.string.shortcut_url_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("shortcut_url_input")
            )

            if (existing != null) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NoirGlassCapsule(
                        onClick = { onMoveLeft(existing.id) },
                        tier = NoirGlassTier.CARD,
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.shortcut_move_left), style = MaterialTheme.typography.labelSmall)
                    }
                    NoirGlassCapsule(
                        onClick = { onMoveRight(existing.id) },
                        tier = NoirGlassTier.CARD,
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Text(stringResource(R.string.shortcut_move_right), style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (existing != null) {
                    TextButton(onClick = { onDelete(existing.id) }) {
                        Text(stringResource(R.string.shortcut_delete), color = colors.danger)
                    }
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(
                    onClick = { onSave(existing?.id, title, url) },
                    enabled = title.isNotBlank() && url.isNotBlank(),
                    height = 44.dp
                ) { Text(stringResource(R.string.shortcut_save)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpaceEditorDialog(
    existing: ProjectSpaceEntity?,
    onDismiss: () -> Unit,
    onSave: (id: String?, name: String, colorHex: Long, note: String) -> Unit
) {
    val colors = PothTheme.colors
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var selectedColor by remember(existing) { mutableLongStateOf(existing?.colorHex ?: SPACE_COLORS.first()) }

    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(
                text = stringResource(if (existing == null) R.string.spaces_add else R.string.spaces_edit),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.spaces_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("space_name_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.spaces_note_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.spaces_color_label), style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SPACE_COLORS.forEachIndexed { idx, hex ->
                    val isSel = selectedColor == hex
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (isSel) 2.5.dp else 0.dp, if (isSel) colors.textPrimary else Color.Transparent, CircleShape)
                            .clickable { selectedColor = hex }
                    ) {
                        if (isSel) Icon(
                            Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.spaces_color_label) + " ${idx + 1}",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(
                    onClick = { onSave(existing?.id, name, selectedColor, note) },
                    enabled = name.isNotBlank(),
                    height = 44.dp
                ) { Text(stringResource(R.string.shortcut_save)) }
            }
        }
    }
}

@Composable
fun ConfirmDeleteSpaceDialog(
    space: ProjectSpaceEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(stringResource(R.string.spaces_delete_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.danger)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.spaces_delete_desc, space.name), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(onClick = onConfirm, containerColor = colors.danger, height = 44.dp) {
                    Text(stringResource(R.string.shortcut_delete))
                }
            }
        }
    }
}

@Composable
fun RenameDownloadDialog(
    item: DownloadEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = PothTheme.colors
    var name by remember(item) { mutableStateOf(item.fileName) }
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(stringResource(R.string.download_rename_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.download_rename_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank(), height = 44.dp) {
                    Text(stringResource(R.string.shortcut_save))
                }
            }
        }
    }
}

@Composable
fun SafeBrowsingWarningDialog(
    prompt: SafeBrowsingPrompt,
    onGoBack: () -> Unit,
    onContinue: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onGoBack) {
        NoirGlassDialogContainer {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.danger, modifier = Modifier.size(38.dp))
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.safebrowsing_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.danger)
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.safebrowsing_desc, UrlUtils.displayDomain(prompt.url)),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NoirGlassPrimaryButton(onClick = onGoBack, modifier = Modifier.weight(1f), height = 46.dp) {
                    Text(stringResource(R.string.safebrowsing_go_back))
                }
                TextButton(onClick = onContinue, modifier = Modifier.height(46.dp)) {
                    Text(stringResource(R.string.safebrowsing_continue), color = colors.danger)
                }
            }
        }
    }
}

@Composable
fun SitePermissionDialog(
    prompt: SitePermissionPrompt,
    onDecision: (allow: Boolean, remember: Boolean) -> Unit
) {
    val colors = PothTheme.colors
    var rememberChoice by remember { mutableStateOf(true) }
    val permLabel = when {
        prompt.wantsCamera && prompt.wantsMic -> stringResource(R.string.perm_both)
        prompt.wantsCamera -> stringResource(R.string.perm_camera)
        else -> stringResource(R.string.perm_mic)
    }
    Dialog(onDismissRequest = { onDecision(false, false) }) {
        NoirGlassDialogContainer {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (prompt.wantsCamera) Icons.Outlined.Videocam else Icons.Outlined.Mic,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.perm_prompt_title, permLabel),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(prompt.host, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { rememberChoice = !rememberChoice }) {
                Checkbox(
                    checked = rememberChoice,
                    onCheckedChange = { rememberChoice = it },
                    colors = CheckboxDefaults.colors(checkedColor = colors.accent)
                )
                Text(stringResource(R.string.perm_remember), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { onDecision(false, rememberChoice) }, modifier = Modifier.weight(1f).height(46.dp)) {
                    Text(stringResource(R.string.perm_block), color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
                NoirGlassPrimaryButton(onClick = { onDecision(true, rememberChoice) }, modifier = Modifier.weight(1f), height = 46.dp) {
                    Text(stringResource(R.string.perm_allow))
                }
            }
        }
    }
}

@Composable
fun QrShareDialog(
    url: String,
    title: String,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    val matrix = remember(url) { QrCodeGenerator.encode(url) }

    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer(modifier = Modifier) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.more_qr_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(14.dp))
                if (matrix != null) {
                    Box(
                        modifier = Modifier
                            .size(230.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .padding(14.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cellW = size.width / matrix.size.toFloat()
                            val cellH = size.height / matrix.size.toFloat()
                            for (r in 0 until matrix.size) {
                                for (c in 0 until matrix.size) {
                                    if (matrix.isDark(r, c)) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(c * cellW, r * cellH),
                                            size = Size(cellW + 0.5f, cellH + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.qr_share_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                NoirGlassPrimaryButton(onClick = onDismiss, height = 44.dp, contentPadding = PaddingValues(horizontal = 24.dp)) {
                    Text(stringResource(R.string.msg_close))
                }
            }
        }
    }
}

@Composable
fun ConfirmClearDataDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(stringResource(R.string.clear_dialog_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.danger)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.clear_dialog_desc), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(onClick = onConfirm, containerColor = colors.danger, height = 44.dp) {
                    Text(stringResource(R.string.clear_dialog_confirm))
                }
            }
        }
    }
}

@Composable
fun ConfirmExitDialog(
    onDismiss: () -> Unit,
    onConfirmExit: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(stringResource(R.string.exit_confirm_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.exit_confirm_desc), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(onClick = onConfirmExit, height = 44.dp) {
                    Text(stringResource(R.string.exit_confirm_button))
                }
            }
        }
    }
}

@Composable
fun ExternalAppDialog(
    prompt: ExternalAppPrompt,
    onDismiss: () -> Unit,
    onOpen: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = colors.accent, modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.external_app_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.external_app_desc, prompt.sourceDomain, prompt.scheme), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(onClick = onOpen, height = 44.dp) {
                    Text(stringResource(R.string.external_app_open))
                }
            }
        }
    }
}

@Composable
fun AppLockScreen(
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(28.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.accentSoft)
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.lock_desc), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        NoirGlassPrimaryButton(onClick = onUnlockClick, testTag = "unlock_button") {
            Text(stringResource(R.string.lock_button), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun LocationPermissionDialog(
    prompt: com.example.ui.state.LocationPermissionPrompt,
    onDecision: (allow: Boolean, remember: Boolean) -> Unit
) {
    val colors = PothTheme.colors
    var rememberChoice by remember { mutableStateOf(true) }
    Dialog(onDismissRequest = { onDecision(false, false) }) {
        NoirGlassDialogContainer {
            Text(
                text = stringResource(R.string.perm_prompt_title, stringResource(R.string.perm_location)),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(prompt.host, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { rememberChoice = !rememberChoice }) {
                Checkbox(
                    checked = rememberChoice,
                    onCheckedChange = { rememberChoice = it },
                    colors = CheckboxDefaults.colors(checkedColor = colors.accent)
                )
                Text(stringResource(R.string.perm_remember), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { onDecision(false, rememberChoice) }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text(stringResource(R.string.perm_block), color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
                NoirGlassPrimaryButton(onClick = { onDecision(true, rememberChoice) }, modifier = Modifier.weight(1f), height = 48.dp) {
                    Text(stringResource(R.string.perm_allow))
                }
            }
        }
    }
}

@Composable
fun PasswordSaveDialog(
    pending: com.example.ui.state.PendingPasswordSave,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(
                text = stringResource(R.string.password_save_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.password_save_desc, pending.host, pending.username.ifBlank { "—" }),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(onClick = onSave, height = 48.dp) {
                    Text(stringResource(R.string.shortcut_save))
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteGroupDialog(
    group: com.example.data.TabGroupEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(stringResource(R.string.tabs_group_delete_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.danger)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.tabs_group_delete_desc, group.name), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(onClick = onConfirm, containerColor = colors.danger, height = 48.dp) {
                    Text(stringResource(R.string.shortcut_delete))
                }
            }
        }
    }
}

@Composable
fun ConfirmCloseAllTabsDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(stringResource(R.string.tabs_close_all_confirm_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colors.danger)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.tabs_close_all_confirm_desc), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.shortcut_cancel), color = colors.textSecondary) }
                Spacer(Modifier.width(8.dp))
                NoirGlassPrimaryButton(onClick = onConfirm, containerColor = colors.danger, height = 48.dp) {
                    Text(stringResource(R.string.tab_close_all))
                }
            }
        }
    }
}

