package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.SearchSuggestionsClient
import com.example.data.BookmarkEntity
import com.example.data.HistoryEntity
import com.example.data.ShortcutEntity
import com.example.data.UrlUtils
import com.example.ui.state.BrowserTab
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassDivider
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface
import kotlinx.coroutines.delay

private enum class SuggestionKind { TAB, BOOKMARK, HISTORY, GOOGLE }

private data class OverlaySuggestion(
    val title: String,
    val subtitle: String,
    val actionValue: String,
    val kind: SuggestionKind,
    val tabId: String? = null
)

/**
 * Safari-style search overlay rising directly above the keyboard:
 * - Current URL auto-selected
 * - X (clear) and Cancel buttons
 * - "Paste and go" for copied links
 * - Voice search button
 * - Live suggestions: open tabs, history, bookmarks, and Google (never in private mode)
 */
@Composable
fun SearchOverlay(
    visible: Boolean,
    query: String,
    isPrivate: Boolean,
    openTabs: List<BrowserTab>,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    shortcuts: List<ShortcutEntity>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onSelectOpenTab: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val clipboard = LocalClipboardManager.current
    val focusRequester = remember { FocusRequester() }
    var copiedLink by remember { mutableStateOf<String?>(null) }
    var googleSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var fieldValue by remember { mutableStateOf(TextFieldValue(query, TextRange(0, query.length))) }

    LaunchedEffect(visible) {
        if (visible) {
            fieldValue = TextFieldValue(query, TextRange(0, query.length))
            val clipText = clipboard.getText()?.text?.trim().orEmpty()
            copiedLink = if (UrlUtils.isSafeHttpUrl(clipText)) clipText else null
            runCatching { focusRequester.requestFocus() }
        } else {
            googleSuggestions = emptyList()
        }
    }

    LaunchedEffect(query) {
        if (fieldValue.text != query) {
            fieldValue = TextFieldValue(query, TextRange(query.length))
        }
    }

    // Fetch Google search suggestions only when NOT in private mode
    LaunchedEffect(visible, query, isPrivate) {
        if (!visible || isPrivate || query.trim().length < 2) {
            googleSuggestions = emptyList()
            return@LaunchedEffect
        }
        delay(220L)
        googleSuggestions = SearchSuggestionsClient.fetch(query.trim(), limit = 5)
    }

    val suggestions = remember(query, isPrivate, openTabs, bookmarks, history, shortcuts, googleSuggestions) {
        val q = query.trim().lowercase()
        val local = buildList {
            openTabs.forEach {
                if (!it.isPrivate || isPrivate) {
                    add(OverlaySuggestion(it.title, UrlUtils.displayDomain(it.url), it.url, SuggestionKind.TAB, tabId = it.id))
                }
            }
            if (!isPrivate) {
                bookmarks.forEach {
                    add(OverlaySuggestion(it.title, UrlUtils.displayDomain(it.url), it.url, SuggestionKind.BOOKMARK))
                }
                shortcuts.forEach {
                    add(OverlaySuggestion(it.title, UrlUtils.displayDomain(it.url), it.url, SuggestionKind.BOOKMARK))
                }
                history.forEach {
                    add(OverlaySuggestion(it.title, UrlUtils.displayDomain(it.url), it.url, SuggestionKind.HISTORY))
                }
            }
        }.distinctBy { it.actionValue }

        val filteredLocal = if (q.isEmpty()) local.take(6)
        else local.filter {
            it.title.lowercase().contains(q) || it.actionValue.lowercase().contains(q)
        }.take(5)

        val remote = if (!isPrivate && q.length >= 2) {
            googleSuggestions.map { s ->
                OverlaySuggestion(s, "Google", s, SuggestionKind.GOOGLE)
            }
        } else emptyList()

        filteredLocal + remote
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.30f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    // "Paste and go" chip for copied links
                    val link = copiedLink
                    if (link != null) {
                        NoirGlassCapsule(
                            onClick = { onSubmit(link) },
                            tier = NoirGlassTier.ACCENT,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            testTag = "open_copied_link_chip",
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = stringResource(R.string.search_paste_and_go),
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.search_paste_and_go),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                                    color = colors.accent
                                )
                                Text(
                                    text = UrlUtils.displayDomain(link),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Suggestions card
                    if (suggestions.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                                .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(16.dp))
                                .padding(vertical = 4.dp)
                        ) {
                            items(suggestions, key = { "${it.kind.name}_${it.actionValue}_${it.tabId.orEmpty()}" }) { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            if (item.kind == SuggestionKind.TAB && item.tabId != null) {
                                                onSelectOpenTab(item.tabId)
                                            } else {
                                                onSubmit(item.actionValue)
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(colors.accentSoft)
                                    ) {
                                        val icon = when (item.kind) {
                                            SuggestionKind.TAB -> Icons.Outlined.Tab
                                            SuggestionKind.BOOKMARK -> Icons.Outlined.BookmarkBorder
                                            SuggestionKind.HISTORY -> Icons.Outlined.History
                                            SuggestionKind.GOOGLE -> Icons.Outlined.Search
                                        }
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                NoirGlassDivider()
                            }
                        }
                    }

                    // Search field row anchored directly above keyboard with X, Voice, and Cancel
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .noirGlassSurface(
                                    tier = NoirGlassTier.OVERLAY,
                                    shape = RoundedCornerShape(999.dp),
                                    borderOverride = colors.accent.copy(alpha = 0.50f)
                                )
                                .padding(start = 12.dp, end = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            TextField(
                                value = fieldValue,
                                onValueChange = { next ->
                                    fieldValue = next
                                    onQueryChange(next.text)
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.search_placeholder),
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        if (fieldValue.text.isNotBlank()) onSubmit(fieldValue.text)
                                    }
                                ),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary,
                                    cursorColor = colors.accent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .testTag("search_overlay_input")
                            )
                            if (fieldValue.text.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        fieldValue = TextFieldValue("")
                                        onQueryChange("")
                                    },
                                    modifier = Modifier.testTag("search_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.search_clear),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = onVoiceSearch,
                                    modifier = Modifier.testTag("search_voice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = stringResource(R.string.search_voice),
                                        tint = colors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("search_cancel_button")
                        ) {
                            Text(
                                text = stringResource(R.string.shortcut_cancel),
                                color = colors.accent,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
