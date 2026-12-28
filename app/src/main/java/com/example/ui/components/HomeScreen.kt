package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClosedTabEntity
import com.example.data.ProjectSpaceEntity
import com.example.data.ShortcutEntity
import com.example.data.UrlUtils
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassDivider
import com.example.ui.theme.NoirGlassGroupCard
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Safari-inspired Home Screen:
 * - Active Space chip (top-left) + small round liquid BN/EN language button (top-right)
 * - 4-column Favourites grid (add, edit, delete, reorder)
 * - Recently closed (5)
 * - Optional custom wallpaper from Photo Picker
 */
@Composable
fun HomeScreen(
    shortcuts: List<ShortcutEntity>,
    closedTabs: List<ClosedTabEntity>,
    currentSpace: ProjectSpaceEntity?,
    wallpaperPath: String,
    languageCode: String,
    isDarkMode: Boolean,
    isPrivate: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSpaces: () -> Unit,
    onShortcutClick: (ShortcutEntity) -> Unit,
    onShortcutLongPress: (ShortcutEntity) -> Unit,
    onAddShortcutClick: () -> Unit,
    onReopenClosedTab: (ClosedTabEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val wallpaperBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = wallpaperPath) {
        value = withContext(Dispatchers.IO) {
            if (wallpaperPath.isNotBlank() && File(wallpaperPath).exists()) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(wallpaperPath, bounds)
                    var sample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / sample > 1600) sample *= 2
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeFile(wallpaperPath, opts)?.asImageBitmap()
                }.getOrNull()
            } else null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isPrivate) colors.privateBg else colors.bg)
    ) {
        val bmp = wallpaperBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = stringResource(R.string.settings_wallpaper_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (colors.isDark) Color.Black.copy(alpha = 0.50f)
                        else Color.White.copy(alpha = 0.36f)
                    )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 108.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                // Top row: Space pill (left) + small round liquid BN/EN button (right)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NoirGlassCapsule(
                        onClick = onOpenSpaces,
                        tier = if (isPrivate) NoirGlassTier.PRIVATE else NoirGlassTier.CARD,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        testTag = "home_space_chip",
                        modifier = Modifier.height(48.dp)
                    ) {
                        val dotColor = currentSpace?.let { Color(it.colorHex) } ?: colors.accent
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (isPrivate) colors.privateInk else dotColor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = currentSpace?.name ?: stringResource(R.string.spaces_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoirGlassCapsule(
                            onClick = onToggleTheme,
                            tier = NoirGlassTier.BAR,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            testTag = "theme_switch_button",
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = stringResource(R.string.cd_switch_theme),
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        NoirGlassCapsule(
                            onClick = onToggleLanguage,
                            tier = NoirGlassTier.BAR,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            testTag = "language_switch_button",
                            modifier = Modifier.size(48.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = stringResource(R.string.cd_switch_language),
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (languageCode == "bn") "EN" else "বাং",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = stringResource(R.string.app_name_display),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                if (isPrivate) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .noirGlassSurface(tier = NoirGlassTier.PRIVATE, shape = RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VisibilityOff,
                            contentDescription = null,
                            tint = colors.privateInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.private_home_badge),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.privateInk
                            )
                            Text(
                                text = stringResource(R.string.private_home_desc),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Favourites section header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.favourites_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.shortcuts_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }

                Spacer(Modifier.height(12.dp))

                // 4-column Favourites grid + Add (+)
                val sorted = remember(shortcuts) { shortcuts.sortedBy { it.sortOrder } }
                val totalSlots = sorted.size + 1
                val rows = (totalSlots + 3) / 4

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (c in 0 until 4) {
                                val index = r * 4 + c
                                when {
                                    index < sorted.size -> {
                                        val sc = sorted[index]
                                        FavouriteTile(
                                            shortcut = sc,
                                            onClick = { onShortcutClick(sc) },
                                            onLongClick = { onShortcutLongPress(sc) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    index == sorted.size -> {
                                        AddFavouriteTile(
                                            onClick = onAddShortcutClick,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    else -> Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Recently Closed (5)
                val recentFive = remember(closedTabs, isPrivate) {
                    if (isPrivate) emptyList() else closedTabs.take(5)
                }
                if (recentFive.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.closed_tabs_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                    NoirGlassGroupCard {
                        recentFive.forEachIndexed { idx, item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onReopenClosedTab(item) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                                    .testTag("home_closed_tab_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title.ifBlank { UrlUtils.displayDomain(item.url) },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = UrlUtils.displayDomain(item.url),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (idx != recentFive.lastIndex) NoirGlassDivider()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavouriteTile(
    shortcut: ShortcutEntity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val (icon, tint) = shortcutVisual(shortcut.iconKey, colors.accent)
    val label = localizedShortcutLabel(shortcut)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp)
            .testTag("shortcut_tile_${shortcut.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .noirGlassSurface(tier = NoirGlassTier.CARD, shape = RoundedCornerShape(16.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AddFavouriteTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("shortcut_add_tile")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .noirGlassSurface(tier = NoirGlassTier.ACCENT, shape = RoundedCornerShape(16.dp))
                .border(1.dp, colors.accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.shortcut_add),
                tint = colors.accent,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.shortcut_add),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.accent,
            maxLines = 1
        )
    }
}

@Composable
private fun localizedShortcutLabel(sc: ShortcutEntity): String = when (sc.id) {
    "google" -> stringResource(R.string.shortcut_google)
    "youtube" -> stringResource(R.string.shortcut_youtube)
    "facebook" -> stringResource(R.string.shortcut_facebook)
    "news" -> stringResource(R.string.shortcut_news)
    "cricket" -> stringResource(R.string.shortcut_cricket)
    else -> sc.title
}

private fun shortcutVisual(iconKey: String, accent: Color): Pair<ImageVector, Color> = when (iconKey) {
    "google" -> Icons.Outlined.Language to Color(0xFF007AFF)
    "youtube" -> Icons.Outlined.PlayCircle to Color(0xFFFF3B30)
    "facebook" -> Icons.Outlined.Public to Color(0xFF0A84FF)
    "news" -> Icons.Outlined.Newspaper to accent
    "cricket" -> Icons.Outlined.SportsCricket to Color(0xFF34C759)
    else -> Icons.Outlined.Public to accent
}
