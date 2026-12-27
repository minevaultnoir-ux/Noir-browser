package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ShortcutEntity
import com.example.ui.theme.PothTheme

@Composable
fun HomeScreen(
    shortcuts: List<ShortcutEntity>,
    privateMode: Boolean,
    onToggleLanguage: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenShortcut: (ShortcutEntity) -> Unit,
    onAddShortcut: () -> Unit,
    onEditShortcut: (ShortcutEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    var query by remember { mutableStateOf("") }

    fun submitSearch() {
        val text = query.trim()
        if (text.isNotEmpty()) {
            query = ""
            onSearch(text)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(if (privateMode) colors.privateBg else colors.bg)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .testTag("home_screen")
    ) {
        // Top row: Language switcher button at the top right
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(top = 14.dp, bottom = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (privateMode) colors.privateInk else colors.accent,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (privateMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.app_name_display),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (privateMode) colors.privateInk else colors.textPrimary
                )
            }

            // Language toggle button (top right of Home)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .height(48.dp)
                    .clickable { onToggleLanguage() }
                    .testTag("language_switch_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = stringResource(R.string.cd_switch_language),
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.lang_switch_button),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary
                    )
                }
            }
        }

        // Private mode notice if turned on
        if (privateMode) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.bg.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, colors.privateInk.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(bottom = 14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.private_home_badge),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.privateInk
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.private_home_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Friendly welcoming title
        Text(
            text = stringResource(R.string.app_name_display),
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
            color = if (privateMode) colors.privateInk else colors.accent,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Large rounded search box
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    color = colors.textSecondary
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(26.dp)
                )
            },
            trailingIcon = {
                if (query.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.accent,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clickable { submitSearch() }
                            .testTag("home_search_go")
                    ) {
                        Text(
                            text = stringResource(R.string.search_go),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                color = colors.textPrimary
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(
                onSearch = { submitSearch() },
                onGo = { submitSearch() }
            ),
            shape = RoundedCornerShape(26.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.border,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                cursorColor = colors.accent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .height(64.dp)
                .testTag("home_search_input")
        )

        Spacer(modifier = Modifier.height(30.dp))

        // Section label + long-press hint
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = stringResource(R.string.shortcuts_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = stringResource(R.string.shortcuts_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3-column grid of large shortcuts (+ Add button at end)
        val gridItems = shortcuts + listOf(null) // null represents the Add (+) tile
        val rows = gridItems.chunked(3)
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
        ) {
            rows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { shortcut ->
                        if (shortcut != null) {
                            ShortcutTile(
                                shortcut = shortcut,
                                onClick = { onOpenShortcut(shortcut) },
                                onLongClick = { onEditShortcut(shortcut) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            AddShortcutTile(
                                onClick = onAddShortcut,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    // Fill remaining empty slots cleanly so tiles keep equal width
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutTile(
    shortcut: ShortcutEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val localizedLabel = when (shortcut.id) {
        "google" -> stringResource(R.string.shortcut_google)
        "youtube" -> stringResource(R.string.shortcut_youtube)
        "facebook" -> stringResource(R.string.shortcut_facebook)
        "news" -> stringResource(R.string.shortcut_news)
        "cricket" -> stringResource(R.string.shortcut_cricket)
        else -> shortcut.title
    }
    val (icon, tint, softBg) = shortcutVisual(shortcut.iconKey, colors.isDark, colors.accent, colors.accentSoft)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .height(110.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("shortcut_${shortcut.id}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = softBg,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = localizedLabel,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AddShortcutTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.accentSoft,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
        modifier = modifier
            .height(110.dp)
            .clickable(onClick = onClick)
            .testTag("shortcut_add")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.accent,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.shortcut_add),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.shortcut_add),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.accent,
                maxLines = 1
            )
        }
    }
}

private data class ShortcutVisual(val icon: ImageVector, val tint: Color, val bg: Color)

private fun shortcutVisual(
    iconKey: String,
    isDark: Boolean,
    defaultAccent: Color,
    defaultSoft: Color
): ShortcutVisual = when (iconKey) {
    "google" -> ShortcutVisual(
        Icons.Rounded.Language,
        Color(if (isDark) 0xFF8AB4F8 else 0xFF1A73E8),
        Color(if (isDark) 0xFF1E2A3A else 0xFFE8F0FE)
    )
    "youtube" -> ShortcutVisual(
        Icons.Rounded.PlayArrow,
        Color(if (isDark) 0xFFFF7A70 else 0xFFD93025),
        Color(if (isDark) 0xFF3A1E1C else 0xFFFCE8E6)
    )
    "facebook" -> ShortcutVisual(
        Icons.Rounded.Public,
        Color(if (isDark) 0xFF7FB3FF else 0xFF1877F2),
        Color(if (isDark) 0xFF1B273A else 0xFFE7F3FF)
    )
    "news" -> ShortcutVisual(
        Icons.Rounded.Article,
        Color(if (isDark) 0xFFE8B45E else 0xFFB06000),
        Color(if (isDark) 0xFF352815 else 0xFFFEF0DB)
    )
    "cricket" -> ShortcutVisual(
        Icons.Rounded.SportsCricket,
        defaultAccent,
        defaultSoft
    )
    else -> ShortcutVisual(Icons.Rounded.Public, defaultAccent, defaultSoft)
}
