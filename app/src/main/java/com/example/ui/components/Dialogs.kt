package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.CardEntity
import com.example.data.GroupEntity
import com.example.ui.state.ClearDataSelection
import com.example.ui.state.ExternalAppRequest
import com.example.ui.theme.NocturneTheme

@Composable
fun ExternalAppConfirmDialog(
    request: ExternalAppRequest,
    onAllow: () -> Unit,
    onCancel: () -> Unit
) {
    val palette = NocturneTheme.palette
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.deepPanel,
            border = BorderStroke(1.dp, palette.borderGlow)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Open another app?",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${request.sourceDomain.ifBlank { "This page" }} wants to open a “${request.scheme}:” link outside Nocturne.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = request.rawUri.take(120),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkSubtle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.inkMuted,
                        modifier = Modifier
                            .clickable { onCancel() }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent,
                        modifier = Modifier.clickable { onAllow() }
                    ) {
                        Text(
                            text = "Open app",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.voidBg,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClearBrowsingDataDialog(
    onConfirm: (ClearDataSelection) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = NocturneTheme.palette
    var clearHistory by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(true) }
    var clearCache by remember { mutableStateOf(true) }
    var clearUnkept by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.deepPanel,
            border = BorderStroke(1.dp, palette.borderGlow)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = "Clear browsing data",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(10.dp))

                CheckRow("History", clearHistory) { clearHistory = it }
                CheckRow("Cookies & site storage", clearCookies) { clearCookies = it }
                CheckRow("Cached pages & images", clearCache) { clearCache = it }
                CheckRow("Close all unkept cards", clearUnkept) { clearUnkept = it }

                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.inkMuted,
                        modifier = Modifier
                            .clickable { onDismiss() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.danger,
                        modifier = Modifier.clickable {
                            onConfirm(
                                ClearDataSelection(
                                    clearHistory = clearHistory,
                                    clearCookiesAndStorage = clearCookies,
                                    clearCache = clearCache,
                                    clearUnkeptCards = clearUnkept
                                )
                            )
                        }
                    ) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.voidBg,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = NocturneTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(
                checkedColor = palette.accent,
                checkmarkColor = palette.voidBg,
                uncheckedColor = palette.inkSubtle
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.ink
        )
    }
}

@Composable
fun ManageGroupDialog(
    existing: GroupEntity?,
    onSave: (name: String, colorIndex: Int) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val palette = NocturneTheme.palette
    var name by remember(existing) { mutableStateOf(existing?.name ?: "Cluster") }
    var colorIdx by remember(existing) { mutableIntStateOf(existing?.colorIndex ?: 0) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.deepPanel,
            border = BorderStroke(1.dp, palette.borderGlow)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (existing == null) "New group" else "Edit group",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink
                    )
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete group",
                                tint = palette.danger
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    label = { Text("Group name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.groupColors.forEachIndexed { idx, color ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(color, CircleShape)
                                .border(
                                    width = if (colorIdx == idx) 2.5.dp else 0.dp,
                                    color = palette.ink,
                                    shape = CircleShape
                                )
                                .clickable { colorIdx = idx }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.inkMuted,
                        modifier = Modifier
                            .clickable { onDismiss() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent,
                        modifier = Modifier.clickable { onSave(name, colorIdx) }
                    ) {
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.voidBg,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditPurposeDialog(
    card: CardEntity,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = NocturneTheme.palette
    var purpose by remember(card) { mutableStateOf(card.purpose) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.deepPanel,
            border = BorderStroke(1.dp, palette.borderGlow)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = "Card purpose",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = card.title.ifBlank { card.url },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it.take(120) },
                    placeholder = { Text("Why did you open this page?", color = palette.inkSubtle) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.inkMuted,
                        modifier = Modifier
                            .clickable { onDismiss() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent,
                        modifier = Modifier.clickable { onSave(purpose) }
                    ) {
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.voidBg,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
