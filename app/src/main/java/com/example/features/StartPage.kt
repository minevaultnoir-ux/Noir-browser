package com.example.features

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.FavoriteRecord
import com.example.core.HistoryRecord
import com.example.core.ReadingRecord
import com.example.core.UrlResolver
import com.example.design.GlassIconButton
import com.example.design.GlassTone
import com.example.design.GroupedCard
import com.example.design.SectionHeader
import com.example.design.Vela
import com.example.design.VelaDivider
import com.example.design.VelaLogoMark
import com.example.design.VelaSharedKeys
import com.example.design.liquidGlass
import com.example.design.rubberBandOverscroll
import com.example.design.velaPressScale
import com.example.design.velaPressTilt
import com.example.design.velaSharedBounds
import java.io.File

/**
 * Modern iOS Safari Start Page:
 * - Subtle generated frosted backdrop (or Photo Picker wallpaper)
 * - Compact header: Group chip, Vela wordmark, one-tap Light/Dark toggle
 * - 4-column Favorites grid with add, tap, and long-press edit
 * - Privacy Report summary card showing live blocked tracker count
 * - Reading List & Recently Visited cards
 */
@Composable
fun StartPage(
    favorites: List<FavoriteRecord>,
    readingList: List<ReadingRecord>,
    recentHistory: List<HistoryRecord>,
    activeGroupName: String,
    activeTabId: String? = null,
    trackersBlocked: Long,
    wallpaperPath: String,
    isPrivate: Boolean,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onOpenTabGrid: () -> Unit,
    onOpenUrl: (String, String) -> Unit,
    onEditFavorite: (FavoriteRecord?) -> Unit,
    onOpenReadingList: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Vela.colors
    val accent = if (isPrivate) colors.privateAccent else colors.accent
    val fallbackRes = if (isDarkMode) R.drawable.img_start_backdrop_dark else R.drawable.img_start_backdrop_light
    val customFile = wallpaperPath.takeIf { it.isNotBlank() && File(it).exists() }?.let { File(it) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null

    val scrollState = rememberScrollState()
    val reduceMotion = Vela.capabilities.reduceMotion
    val lowEnd = Vela.capabilities.lowEndDevice
    var overscrollPx by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (activeTabId != null) Modifier.velaSharedBounds(VelaSharedKeys.tabCard(activeTabId), cornerRadiusDp = 0f)
                else Modifier
            )
            .background(if (isPrivate) colors.privateCanvas else colors.canvas)
    ) {
        if (!isPrivate) {
            AsyncImage(
                model = customFile ?: fallbackRes,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (!reduceMotion && !lowEnd) {
                            val scrollParallax = -scrollState.value * 0.22f
                            translationY = scrollParallax + overscrollPx * 0.25f
                            val pullZoom = 1.04f + (overscrollPx.coerceAtLeast(0f) / 1400f)
                            scaleX = pullZoom
                            scaleY = pullZoom
                        }
                    }
            )
            if (customFile != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isDarkMode) Color.Black.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.25f))
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .rubberBandOverscroll(onOffsetChanged = { overscrollPx = it })
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 152.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                // Header row: Tab Group capsule + Theme button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val groupChipInteraction = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(48.dp)
                            .velaSharedBounds(VelaSharedKeys.GROUP_CHIP, cornerRadiusDp = 24f)
                            .velaPressScale(groupChipInteraction, pressedScale = 0.93f)
                            .liquidGlass(
                                tone = if (isPrivate) GlassTone.PRIVATE else GlassTone.CHROME,
                                shape = CircleShape,
                                elevation = 8.dp
                            )
                            .clickable(interactionSource = groupChipInteraction, indication = null) { onOpenTabGrid() }
                            .padding(horizontal = 14.dp)
                            .testTag("start_group_chip")
                    ) {
                        Icon(
                            imageVector = if (isPrivate) Icons.Outlined.VisibilityOff else Icons.Outlined.FolderOpen,
                            contentDescription = stringResource(R.string.switch_group_cd),
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (isPrivate) stringResource(R.string.tabs_private) else activeGroupName,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    GlassIconButton(
                        icon = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = stringResource(R.string.switch_theme_cd),
                        isPrivate = isPrivate,
                        onClick = onToggleTheme,
                        testTag = "start_theme_toggle"
                    )
                }

                Spacer(Modifier.height(22.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .graphicsLayer {
                            if (!reduceMotion && !lowEnd) {
                                val y = scrollState.value.toFloat()
                                translationY = -y * 0.12f
                                alpha = (1f - (y / 480f)).coerceIn(0.35f, 1f)
                            }
                        }
                ) {
                    if (!isPrivate) {
                        VelaLogoMark(size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(
                        text = if (isPrivate) stringResource(R.string.private_browsing_title) else stringResource(R.string.start_greeting_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.ink
                    )
                }

                if (isPrivate) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.private_browsing_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Spacer(Modifier.height(22.dp))

                // Favorites 4-column grid
                SectionHeader(title = stringResource(R.string.section_favorites))
                val slots = favorites.size + 1
                val rows = (slots + 3) / 4
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (c in 0 until 4) {
                                val idx = r * 4 + c
                                when {
                                    idx < favorites.size -> {
                                        val fav = favorites[idx]
                                        FavoriteTile(
                                            favorite = fav,
                                            onClick = { onOpenUrl(fav.url, fav.title) },
                                            onLongClick = { onEditFavorite(fav) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    idx == favorites.size -> {
                                        AddFavoriteTile(
                                            accent = accent,
                                            onClick = { onEditFavorite(null) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    else -> Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Privacy Report card
                Spacer(Modifier.height(24.dp))
                SectionHeader(title = stringResource(R.string.section_privacy_report))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(
                            tone = if (isPrivate) GlassTone.PRIVATE else GlassTone.CARD,
                            shape = RoundedCornerShape(22.dp),
                            elevation = 8.dp,
                            sheenShift = if (reduceMotion || lowEnd) 0f else ((scrollState.value % 700) / 350f - 1f)
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("privacy_report_card")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.privacy_report_summary, trackersBlocked.toInt()),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink
                        )
                        Text(
                            text = stringResource(R.string.privacy_report_clean),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                }

                // Reading List preview
                if (!isPrivate && readingList.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    SectionHeader(
                        title = stringResource(R.string.section_reading_list),
                        trailing = {
                            Text(
                                text = stringResource(R.string.nav_bookmarks),
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onOpenReadingList() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    )
                    GroupedCard {
                        readingList.take(3).forEachIndexed { idx, item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUrl(item.url, item.title) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Outlined.Book, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(UrlResolver.displayHost(item.url), style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary, maxLines = 1)
                                }
                            }
                            if (idx != minOf(2, readingList.lastIndex)) VelaDivider(startPadding = 46.dp)
                        }
                    }
                }

                // Recently Visited
                val recents = if (isPrivate) emptyList() else recentHistory.distinctBy { it.url }.take(4)
                if (recents.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    SectionHeader(title = stringResource(R.string.section_recent))
                    GroupedCard {
                        recents.forEachIndexed { idx, item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUrl(item.url, item.title) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(UrlResolver.displayHost(item.url), style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary, maxLines = 1)
                                }
                            }
                            if (idx != recents.lastIndex) VelaDivider(startPadding = 46.dp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteTile(
    favorite: FavoriteRecord,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Vela.colors
    val monogram = favorite.title.trim().take(1).uppercase().ifBlank { "•" }

    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .velaPressTilt(interaction, tiltDegrees = 6f)
            .velaPressScale(interaction, pressedScale = 0.92f)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 2.dp)
            .testTag("favorite_tile_${favorite.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .liquidGlass(
                    tone = GlassTone.CARD,
                    shape = RoundedCornerShape(20.dp),
                    elevation = 8.dp
                )
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(favorite.accentColor).copy(alpha = 0.14f))
            ) {
                Text(
                    text = monogram,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(favorite.accentColor)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = favorite.title,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AddFavoriteTile(
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Vela.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .velaPressTilt(interaction, tiltDegrees = 6f)
            .velaPressScale(interaction, pressedScale = 0.92f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(vertical = 2.dp)
            .testTag("favorite_add_tile")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .liquidGlass(
                    tone = GlassTone.CHROME,
                    shape = RoundedCornerShape(20.dp),
                    elevation = 5.dp,
                    accentRim = accent.copy(alpha = 0.5f)
                )
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.favorite_add),
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.favorite_add),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = accent,
            maxLines = 1
        )
    }
}
