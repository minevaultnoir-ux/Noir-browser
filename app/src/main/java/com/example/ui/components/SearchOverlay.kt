package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BookmarkEntity
import com.example.data.UrlUtils
import com.example.ui.theme.NocturneTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchOverlay(
    canReplaceCurrent: Boolean,
    defaultNewCard: Boolean,
    currentUrl: String,
    bookmarks: List<BookmarkEntity>,
    onSubmit: (queryOrUrl: String, purpose: String, openInNewCard: Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette
    var query by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var openNewCard by remember { mutableStateOf(if (canReplaceCurrent) defaultNewCard else true) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    fun submitNow() {
        val text = query.trim()
        if (text.isNotEmpty()) {
            onSubmit(text, purpose.trim(), openNewCard)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(palette.voidBg.copy(alpha = 0.86f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .imePadding()
            .padding(horizontal = 20.dp)
            .testTag("search_overlay")
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.deepPanel,
            border = BorderStroke(1.2.dp, palette.borderGlow),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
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
                    Text(
                        text = "Search or enter URL",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close search",
                            tint = palette.inkMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Large centered URL / Google Search input
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = "google search or example.com",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.inkSubtle
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.accent
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { submitNow() },
                            modifier = Modifier.testTag("search_go_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Go",
                                tint = palette.accent
                            )
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(onGo = { submitNow() }),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.cardSurface,
                        unfocusedContainerColor = palette.cardSurface,
                        cursorColor = palette.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Optional one-line "purpose" input for the new card
                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it.take(120) },
                    placeholder = {
                        Text(
                            text = "Optional purpose (e.g. Compare prices, Read tonight)",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSubtle
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = palette.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { submitNow() }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.secondary,
                        unfocusedBorderColor = palette.border.copy(alpha = 0.7f),
                        focusedContainerColor = palette.cardSurface.copy(alpha = 0.7f),
                        unfocusedContainerColor = palette.cardSurface.copy(alpha = 0.55f),
                        cursorColor = palette.secondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_purpose_input")
                )

                if (canReplaceCurrent) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (openNewCard) palette.accentDim else palette.cardSurface,
                            border = BorderStroke(1.dp, if (openNewCard) palette.accent else palette.border),
                            modifier = Modifier.clickable { openNewCard = true }
                        ) {
                            Text(
                                text = "New card",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (openNewCard) palette.accent else palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (!openNewCard) palette.secondaryDim else palette.cardSurface,
                            border = BorderStroke(1.dp, if (!openNewCard) palette.secondary else palette.border),
                            modifier = Modifier.clickable { openNewCard = false }
                        ) {
                            Text(
                                text = "Replace ${UrlUtils.displayDomain(currentUrl).take(16)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!openNewCard) palette.secondary else palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Quick bookmarks
                if (bookmarks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "BOOKMARKS",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkSubtle
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bookmarks.take(6).forEach { bm ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.clickable {
                                    onSubmit(bm.url, purpose.trim(), openNewCard)
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bookmark,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = bm.title.ifBlank { UrlUtils.displayDomain(bm.url) }.take(20),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
