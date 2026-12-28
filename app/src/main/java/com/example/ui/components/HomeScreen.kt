package com.example.ui.components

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
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.data.BookmarkEntity
import com.example.data.ProjectSpaceEntity
import com.example.data.ShortcutEntity
import com.example.ui.theme.NoirGlassCapsule
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface
import java.io.File

/**
 * Clean NOIR Home screen:
 * - Supports optional Gallery wallpaper with readable scrim
 * - Small round liquid language switch button (top-right)
 * - Active Space chip (1-tap switcher)
 * - 3-column shortcut grid (add, edit, reorder, delete via long-press)
 * - Saved bookmarks capsule strip
 * - No duplicate top search bar (uses the single floating bottom Liquid bar Search!)
 */
@Composable
fun HomeScreen(
    shortcuts: List<ShortcutEntity>,
    bookmarks: List<BookmarkEntity>,
    currentSpace: ProjectSpaceEntity?,
    wallpaperPath: String,
    languageCode: String,
    isPrivate: Boolean,
    onToggleLanguage: () -> Unit,
    onOpenSpaces: () -> Unit,
    onShortcutClick: (ShortcutEntity) -> Unit,
    onShortcutLongPress: (ShortcutEntity) -> Unit,
    onAddShortcutClick: () -> Unit,
    onBookmarkClick: (BookmarkEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    val wallpaperBitmap by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = wallpaperPath
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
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

    val homeBgBrush = remember(colors.isDark, isPrivate, colors.bg) {
        when {
            isPrivate && colors.isDark -> Brush.verticalGradient(
                listOf(Color(0xFF1F182D), colors.bg)
            )
            isPrivate -> Brush.verticalGradient(
                listOf(Color(0xFFF3EEFA), colors.bg)
            )
            colors.isDark -> Brush.verticalGradient(
                listOf(Color(0xFF15201D), colors.bg)
            )
            else -> Brush.verticalGradient(
                listOf(Color(0xFFEAF5F0), colors.bg)
            )
        }
    }

    Box(modifier = modifier.fillMaxSize().background(homeBgBrush)) {
        val bmp = wallpaperBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = stringResource(R.string.settings_wallpaper_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Readable scrim so text & glass cards remain crisp on any gallery photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (colors.isDark) Color.Black.copy(alpha = 0.56f)
                        else Color.White.copy(alpha = 0.42f)
                    )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 108.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp)) {
                // Top bar: Space pill (left) + small round liquid language button (right)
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
                        modifier = Modifier.height(44.dp)
                    ) {
                        val dotColor = currentSpace?.let { Color(it.colorHex) } ?: colors.accent
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isPrivate) colors.privateInk else dotColor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = currentSpace?.name ?: stringResource(R.string.spaces_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Small round liquid language button (replaces old wide switch)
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
                                imageVector = Icons.Rounded.Language,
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

                Spacer(Modifier.height(22.dp))

                // Minimal brand header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .noirGlassSurface(
                                tier = if (isPrivate) NoirGlassTier.PRIVATE else NoirGlassTier.ACCENT,
                                shape = CircleShape
                            )
                    ) {
                        if (isPrivate) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = stringResource(R.string.pages_private_label),
                                tint = colors.privateInk,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.poth_icon_fg),
                                contentDescription = stringResource(R.string.app_name_display),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name_display),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = colors.textSecondary
                        )
                    }
                }

                if (isPrivate) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .noirGlassSurface(tier = NoirGlassTier.PRIVATE, shape = RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = colors.privateInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.private_home_badge),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.privateInk
                        )
                    }
                }

                // Bookmarks horizontal capsule strip
                if (bookmarks.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = stringResource(R.string.bookmarks_bar_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                    )
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(bookmarks.take(10).size) { idx ->
                            val bm = bookmarks[idx]
                            NoirGlassCapsule(
                                onClick = { onBookmarkClick(bm) },
                                tier = NoirGlassTier.CARD,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = bm.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 120.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Shortcuts header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.shortcuts_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.shortcuts_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Spacer(Modifier.height(12.dp))

                // 3-column shortcut grid + Add (+)
                val sorted = remember(shortcuts) { shortcuts.sortedBy { it.sortOrder } }
                val totalSlots = sorted.size + 1
                val rows = (totalSlots + 2) / 3

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (c in 0 until 3) {
                                val index = r * 3 + c
                                if (index < sorted.size) {
                                    val sc = sorted[index]
                                    ShortcutTile(
                                        shortcut = sc,
                                        onClick = { onShortcutClick(sc) },
                                        onLongClick = { onShortcutLongPress(sc) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else if (index == sorted.size) {
                                    AddShortcutTile(
                                        onClick = onAddShortcutClick,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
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
    val iconAndTint = shortcutVisual(shortcut.iconKey, colors.accent)
    val label = localizedShortcutLabel(shortcut)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .aspectRatio(1f)
            .noirGlassSurface(tier = NoirGlassTier.CARD, shape = RoundedCornerShape(22.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(10.dp)
            .testTag("shortcut_tile_${shortcut.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconAndTint.second.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
        ) {
            Icon(
                imageVector = iconAndTint.first,
                contentDescription = label,
                tint = iconAndTint.second,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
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
private fun AddShortcutTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PothTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .aspectRatio(1f)
            .noirGlassSurface(tier = NoirGlassTier.ACCENT, shape = RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("shortcut_add_tile")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(1.5.dp, colors.accent.copy(alpha = 0.50f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.shortcut_add),
                tint = colors.accent,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.shortcut_add),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            ),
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
    "google" -> Icons.Outlined.Language to Color(0xFF1A73E8)
    "youtube" -> Icons.Outlined.PlayCircle to Color(0xFFD93025)
    "facebook" -> Icons.Rounded.Groups to Color(0xFF1877F2)
    "news" -> Icons.Outlined.Newspaper to accent
    "cricket" -> Icons.Outlined.SportsCricket to Color(0xFF2E7D32)
    else -> Icons.Outlined.Public to accent
}
