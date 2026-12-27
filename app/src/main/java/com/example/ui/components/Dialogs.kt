package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.ShortcutEntity
import com.example.ui.state.ExternalAppPrompt
import com.example.ui.theme.NoirGlassDialogContainer
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface

@Composable
fun ShortcutEditorDialog(
    existing: ShortcutEntity?,
    onSave: (title: String, url: String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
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
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(24) },
                label = { Text(stringResource(R.string.shortcut_name_label)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedContainerColor = colors.surface.copy(alpha = 0.65f),
                    unfocusedContainerColor = colors.surface.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text(stringResource(R.string.shortcut_url_label)) },
                placeholder = { Text("example.com") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedContainerColor = colors.surface.copy(alpha = 0.65f),
                    unfocusedContainerColor = colors.surface.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.shortcut_delete),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.danger
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.shortcut_cancel),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary
                        )
                    }
                    NoirGlassPrimaryButton(
                        onClick = {
                            if (title.trim().isNotEmpty() && url.trim().isNotEmpty()) {
                                onSave(title, url)
                            }
                        },
                        height = 46.dp,
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shortcut_save),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClearDataConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(
                text = stringResource(R.string.clear_dialog_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.clear_dialog_desc),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.shortcut_cancel),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                NoirGlassPrimaryButton(
                    onClick = onConfirm,
                    containerColor = colors.danger,
                    height = 46.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp)
                ) {
                    Text(
                        text = stringResource(R.string.clear_dialog_confirm),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ExternalAppDialog(
    prompt: ExternalAppPrompt,
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PothTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        NoirGlassDialogContainer {
            Text(
                text = stringResource(R.string.external_app_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.external_app_desc, prompt.sourceDomain, prompt.scheme),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.shortcut_cancel),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                NoirGlassPrimaryButton(
                    onClick = onAllow,
                    height = 46.dp,
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Text(
                        text = stringResource(R.string.external_app_open),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun AppLockOverlay(
    onUnlockClick: () -> Unit
) {
    val colors = PothTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .clickable(enabled = true, onClick = {})
            .padding(28.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(32.dp))
                .padding(horizontal = 28.dp, vertical = 34.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(88.dp)
                    .noirGlassSurface(tier = NoirGlassTier.ACCENT, shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(46.dp)
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.lock_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.lock_desc),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            NoirGlassPrimaryButton(
                onClick = onUnlockClick,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.lock_button),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White
                )
            }
        }
    }
}
