package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.StickyNote2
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.UrlUtils
import com.example.ui.state.NoteDraft
import com.example.ui.theme.NocturneTheme

@Composable
fun NoteComposerSheet(
    draft: NoteDraft,
    onSave: (NoteDraft, Int) -> Unit,
    onDelete: (String) -> Unit,
    onOpenSource: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette
    var text by remember(draft) { mutableStateOf(draft.text) }
    var tintIndex by remember(draft) { mutableIntStateOf(0) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(palette.voidBg.copy(alpha = 0.80f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .imePadding()
            .padding(20.dp)
            .testTag("note_composer")
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.deepPanel,
            border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.6f)),
            shadowElevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume */ }
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.StickyNote2,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (draft.existingNoteId == null) "Pin note to canvas" else "Edit canvas note",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close note editor",
                            tint = palette.inkMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(1200) },
                    placeholder = { Text("Saved quote or note...", color = palette.inkSubtle) },
                    minLines = 3,
                    maxLines = 7,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.noteTints[tintIndex.mod(palette.noteTints.size)],
                        unfocusedContainerColor = palette.noteTints[tintIndex.mod(palette.noteTints.size)]
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_text_input")
                )

                if (draft.sourceUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSource() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Linked source",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSubtle
                                )
                                Text(
                                    text = "${draft.sourceTitle.ifBlank { UrlUtils.displayDomain(draft.sourceUrl) }} · ${UrlUtils.displayDomain(draft.sourceUrl)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        palette.noteTints.forEachIndexed { idx, tint ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(tint, CircleShape)
                                    .border(
                                        width = if (tintIndex == idx) 2.dp else 1.dp,
                                        color = if (tintIndex == idx) palette.accent else palette.borderGlow,
                                        shape = CircleShape
                                    )
                                    .clickable { tintIndex = idx }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (draft.existingNoteId != null) {
                            IconButton(onClick = { onDelete(draft.existingNoteId) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete note",
                                    tint = palette.danger
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accent,
                            modifier = Modifier
                                .clickable {
                                    if (text.trim().isNotEmpty()) {
                                        onSave(draft.copy(text = text), tintIndex)
                                    }
                                }
                                .testTag("note_save_button")
                        ) {
                            Text(
                                text = "Pin note",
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
}
