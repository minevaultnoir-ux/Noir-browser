package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NorthWest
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.data.BookmarkEntity
import com.example.data.HistoryEntity
import com.example.data.ShortcutEntity
import com.example.data.UrlUtils
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassDivider
import com.example.ui.theme.NoirGlassPrimaryButton
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface

private data class HomeSuggestion(
    val title: String,
    val url: String,
    val isBookmark: Boolean
)

/**
 * iOS Safari-inspired Start Page with atmospheric wash backdrop, glossy squircle
 * Favorites grid, floating Liquid Glass search capsule with live real-data
 * suggestions, and horizontal Saved Favorites glass strip.
 */
@Composable
fun HomeScreen(
    shortcuts: List<ShortcutEntity>,
    bookmarks: List<BookmarkEntity> = emptyList(),
    history: List<HistoryEntity> = emptyList(),
    privateMode: Boolean,
    onToggleLanguage: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenShortcut: (ShortcutEntity) -> Unit,
    onOpenBookmark: (String, String) -> Unit = { url, _ -> onSearch(url) },
    onAddShortcut: () -> Unit,
    onEditShortcut: (ShortcutEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    var query by remember { mutableStateOf("") }

    val backdropBrush = remember(colors.isDark, privateMode, colors.bg, colors.privateBg) {
        when {
            privateMode -> Brush.verticalGradient(
                listOf(
                    colors.privateBg,
                    if (colors.isDark) Color(0xFF1A1424) else Color(0xFFE9E2F5)
                )
            )
            colors.isDark -> Brush.verticalGradient(
                listOf(Color(0xFF171B20), Color(0xFF101317))
            )
            else -> Brush.verticalGradient(
                listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F4))
            )
        }
    }

    val suggestions by remember(query, bookmarks, history, shortcuts) {
        derivedStateOf {
            val trimmed = query.trim().lowercase()
            if (trimmed.isEmpty()) return@derivedStateOf emptyList()
            val seen = mutableSetOf<String>()
            val out = mutableListOf<HomeSuggestion>()
            bookmarks.forEach { bm ->
                if (out.size < 5 && (bm.title.lowercase().contains(trimmed) || bm.url.lowercase().contains(trimmed))) {
                    if (seen.add(bm.url)) out += HomeSuggestion(bm.title.ifBlank { UrlUtils.displayDomain(bm.url) }, bm.url, true)
                }
            }
            history.forEach { item ->
                if (out.size < 5 && (item.title.lowercase().contains(trimmed) || item.url.lowercase().contains(trimmed) || item.domain.lowercase().contains(trimmed))) {
                    if (seen.add(item.url)) out += HomeSuggestion(item.title.ifBlank { item.domain }, item.url, false)
                }
            }
            shortcuts.forEach { sc ->
                if (out.size < 5 && (sc.title.lowercase().contains(trimmed) || sc.url.lowercase().contains(trimmed))) {
                    if (seen.add(sc.url)) out += HomeSuggestion(sc.title, sc.url, true)
                }
            }
            out
        }
    }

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
            .background(backdropBrush)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .testTag("home_screen")
    ) {
        // Minimal Safari-style top bar: subtle brand pill + language glass capsule
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(top = 14.dp, bottom = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .noirGlassSurface(
                        tier = if (privateMode) NoirGlassTier.PRIVATE else NoirGlassTier.BAR,
                        shape = RoundedCornerShape(999.dp),
                        elevationOverride = 3.dp
                    )
                    .padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (privateMode) colors.privateInk else colors.accent,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (privateMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_name_display),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (privateMode) colors.privateInk else colors.textPrimary
                )
            }

            NoirGlassCapsule(
                onClick = onToggleLanguage,
                tier = if (privateMode) NoirGlassTier.PRIVATE else NoirGlassTier.BAR,
                contentPadding = PaddingValues(horizontal = 14.dp),
                testTag = "language_switch_button",
                modifier = Modifier.height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = stringResource(R.string.cd_switch_language),
                    tint = if (privateMode) colors.privateInk else colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.lang_switch_button),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary
                )
            }
        }

        // Private mode notice card (iOS Safari private banner style)
        AnimatedVisibility(
            visible = privateMode,
            enter = fadeIn(tween(180)) + expandVertically(),
            exit = fadeOut(tween(140)) + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(top = 6.dp, bottom = 10.dp)
                    .noirGlassSurface(tier = NoirGlassTier.PRIVATE, shape = RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.private_home_badge),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.privateInk
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.private_home_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Clean iOS-style editorial Start Page header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name_display),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                color = if (privateMode) colors.privateInk else colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Safari-inspired floating Liquid Glass Search Capsule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .noirGlassSurface(
                    tier = if (privateMode) NoirGlassTier.PRIVATE else NoirGlassTier.BAR,
                    shape = RoundedCornerShape(999.dp)
                )
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                        color = colors.textSecondary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                },
                trailingIcon = {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = query.isNotBlank(),
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(100))
                    ) {
                        NoirGlassPrimaryButton(
                            onClick = { submitSearch() },
                            containerColor = if (privateMode) colors.privateInk else colors.accent,
                            height = 40.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            testTag = "home_search_go",
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.search_go),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.5.sp,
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
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = if (privateMode) colors.privateInk else colors.accent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("home_search_input")
            )
        }

        // Live floating glass suggestions panel
        AnimatedVisibility(
            visible = suggestions.isNotEmpty(),
            enter = fadeIn(tween(160)) + expandVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(top = 10.dp)
                    .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(24.dp))
                    .padding(vertical = 6.dp)
                    .testTag("search_suggestions_panel")
            ) {
                Text(
                    text = stringResource(R.string.suggestions_title),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                suggestions.forEachIndexed { idx, item ->
                    if (idx > 0) NoirGlassDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .combinedClickable(
                                onClick = {
                                    query = ""
                                    onOpenBookmark(item.url, item.title)
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isBookmark) Icons.Rounded.Bookmark else Icons.Rounded.History,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = UrlUtils.displayDomain(item.url),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.NorthWest,
                            contentDescription = null,
                            tint = colors.textSecondary.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Favorites section header (iOS Safari style)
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
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary
            )
            Text(
                text = stringResource(R.string.shortcuts_hint),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Safari-inspired squircle app-icon grid (3 columns, generous spacing, zero boxy clutter)
        val gridItems = shortcuts + listOf(null)
        val rows = gridItems.chunked(3)
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
        ) {
            rows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { shortcut ->
                        if (shortcut != null) {
                            SafariFavoriteSquircle(
                                shortcut = shortcut,
                                onClick = { onOpenShortcut(shortcut) },
                                onLongClick = { onEditShortcut(shortcut) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            SafariAddFavoriteSquircle(
                                onClick = onAddShortcut,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Saved Reading / Bookmarks horizontal glass cards (only shown when user has saved pages)
        if (bookmarks.isNotEmpty() && suggestions.isEmpty()) {
            Spacer(modifier = Modifier.height(28.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.bookmarks_bar_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp)
                    .testTag("home_bookmark_bar")
            ) {
                bookmarks.take(8).forEach { bm ->
                    NoirGlassCapsule(
                        onClick = { onOpenBookmark(bm.url, bm.title) },
                        tier = NoirGlassTier.CARD,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = bm.title.ifBlank { UrlUtils.displayDomain(bm.url) },
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = UrlUtils.displayDomain(bm.url),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SafariFavoriteSquircle(
    shortcut: ShortcutEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "safari_fav_scale"
    )
    val localizedLabel = when (shortcut.id) {
        "google" -> stringResource(R.string.shortcut_google)
        "youtube" -> stringResource(R.string.shortcut_youtube)
        "facebook" -> stringResource(R.string.shortcut_facebook)
        "news" -> stringResource(R.string.shortcut_news)
        "cricket" -> stringResource(R.string.shortcut_cricket)
        else -> shortcut.title
    }
    val (icon, tint, softBg) = shortcutVisual(shortcut.iconKey, colors.isDark, colors.accent, colors.accentSoft)
    val squircleShape = RoundedCornerShape(20.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp)
            .testTag("shortcut_${shortcut.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(66.dp)
                .shadow(
                    elevation = if (colors.isDark) 8.dp else 6.dp,
                    shape = squircleShape,
                    ambientColor = tint.copy(alpha = 0.16f),
                    spotColor = tint.copy(alpha = 0.12f)
                )
                .clip(squircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (colors.isDark) softBg else Color.White,
                            softBg
                        )
                    )
                )
                .border(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.18f else 0.92f),
                            tint.copy(alpha = 0.18f)
                        )
                    ),
                    shape = squircleShape
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = localizedLabel,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SafariAddFavoriteSquircle(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "safari_add_scale"
    )
    val squircleShape = RoundedCornerShape(20.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp)
            .testTag("shortcut_add")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(66.dp)
                .noirGlassSurface(tier = NoirGlassTier.ACCENT, shape = squircleShape, elevationOverride = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.shortcut_add),
                tint = colors.accent,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.shortcut_add),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            color = colors.accent,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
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
        Color(if (isDark) 0xFF1E2A3A else 0xFFEBF2FE)
    )
    "youtube" -> ShortcutVisual(
        Icons.Rounded.PlayArrow,
        Color(if (isDark) 0xFFFF7A70 else 0xFFD93025),
        Color(if (isDark) 0xFF3A1E1C else 0xFFFDECEB)
    )
    "facebook" -> ShortcutVisual(
        Icons.Rounded.Public,
        Color(if (isDark) 0xFF7FB3FF else 0xFF1877F2),
        Color(if (isDark) 0xFF1B273A else 0xFFEAF3FF)
    )
    "news" -> ShortcutVisual(
        Icons.Rounded.Article,
        Color(if (isDark) 0xFFE8B45E else 0xFFB06000),
        Color(if (isDark) 0xFF352815 else 0xFFFEF3E2)
    )
    "cricket" -> ShortcutVisual(
        Icons.Rounded.SportsCricket,
        defaultAccent,
        defaultSoft
    )
    else -> ShortcutVisual(Icons.Rounded.Public, defaultAccent, defaultSoft)
}
