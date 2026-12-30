package com.example.features

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPasteGo
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.SearchSuggestion
import com.example.core.SuggestionKind
import com.example.design.GlassTone
import com.example.design.GroupedCard
import com.example.design.Vela
import com.example.design.VelaDivider
import com.example.design.liquidGlass

/**
 * Focused Safari address/search overlay anchored cleanly above the software keyboard.
 */
@Composable
fun AddressOverlay(
    visible: Boolean,
    draft: String,
    clipboardUrl: String?,
    suggestions: List<SearchSuggestion>,
    isPrivate: Boolean,
    onDraftChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = Vela.colors
    val focusRequester = remember { FocusRequester() }
    val accent = if (isPrivate) colors.privateAccent else colors.accent

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        LaunchedEffect(visible) {
            if (visible) focusRequester.requestFocus()
        }

        val fieldValue = remember(draft) {
            TextFieldValue(text = draft, selection = TextRange(draft.length))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (colors.isDark) Color(0xCC000000) else Color(0xCCF2F2F7))
                .clickable(onClick = onDismiss)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                // Suggestions list sitting right above the input bar
                if (suggestions.isNotEmpty() || clipboardUrl != null) {
                    GroupedCard(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clickable(enabled = false) {}
                    ) {
                        LazyColumn {
                            if (clipboardUrl != null) {
                                item(key = "paste_go") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSubmit(clipboardUrl) }
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                            .testTag("paste_and_go_row")
                                    ) {
                                        Icon(Icons.Outlined.ContentPasteGo, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.address_paste_go),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent
                                            )
                                            Text(
                                                text = clipboardUrl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.inkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (suggestions.isNotEmpty()) VelaDivider(startPadding = 46.dp)
                                }
                            }

                            items(suggestions) { item ->
                                val icon = when (item.kind) {
                                    SuggestionKind.OPEN_TAB -> Icons.Outlined.Tab
                                    SuggestionKind.BOOKMARK -> Icons.Outlined.BookmarkBorder
                                    SuggestionKind.HISTORY -> Icons.Outlined.History
                                    SuggestionKind.SEARCH -> Icons.Outlined.Search
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSubmit(item.targetUrl) }
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Icon(icon, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(19.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                VelaDivider(startPadding = 46.dp)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Active search/URL capsule directly above keyboard
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .liquidGlass(
                                tone = if (isPrivate) GlassTone.PRIVATE else GlassTone.CHROME,
                                shape = CircleShape,
                                elevation = 14.dp,
                                borderWidth = 1.25.dp,
                                accentRim = accent
                            )
                            .padding(start = 16.dp, end = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (draft.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.address_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkSecondary
                                )
                            }
                            BasicTextField(
                                value = fieldValue,
                                onValueChange = { onDraftChange(it.text) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
                                cursorBrush = SolidColor(accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { onSubmit(draft) }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("address_input_field")
                            )
                        }
                        if (draft.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onDraftChange("") }
                                    .testTag("address_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.address_clear),
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onVoiceSearch() }
                                    .testTag("address_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = stringResource(R.string.address_voice),
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() }
                            .padding(horizontal = 10.dp)
                            .testTag("address_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.address_cancel),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}
