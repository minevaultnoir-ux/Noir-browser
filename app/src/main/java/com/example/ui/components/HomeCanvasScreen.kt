package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.CardEntity
import com.example.data.GroupEntity
import com.example.data.NoteEntity
import com.example.data.UrlUtils
import com.example.ui.state.CanvasDropPrompt
import com.example.ui.theme.NocturneTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dark spatial empty canvas holding kept cards (draggable & groupable)
 * and notes saved from selected web text (linked back to source pages).
 */
@Composable
fun HomeCanvasScreen(
    keptCards: List<CardEntity>,
    groups: List<GroupEntity>,
    notes: List<NoteEntity>,
    dropPrompt: CanvasDropPrompt?,
    onOpenCard: (String) -> Unit,
    onMoveCard: (String, Float, Float) -> Unit,
    onCardDroppedOnCard: (String, String) -> Unit,
    onGroupDroppedCards: (String, String) -> Unit,
    onSplitDroppedCards: (String, String) -> Unit,
    onDismissDropPrompt: () -> Unit,
    onEditGroup: (String) -> Unit,
    onOpenNote: (NoteEntity) -> Unit,
    onMoveNote: (String, Float, Float) -> Unit,
    onOpenNoteSource: (NoteEntity) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCardStack: (Int) -> Unit,
    unkeptCount: Int,
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette
    val density = LocalDensity.current

    var draggedCardId by remember { mutableStateOf<String?>(null) }
    var dragTempPos by remember { mutableStateOf<Map<String, Offset>>(emptyMap()) }
    var noteTempPos by remember { mutableStateOf<Map<String, Offset>>(emptyMap()) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_canvas")
    ) {
        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val cardWPx = with(density) { 154.dp.toPx() }
        val cardHPx = with(density) { 112.dp.toPx() }
        val noteWPx = with(density) { 166.dp.toPx() }
        val noteHPx = with(density) { 118.dp.toPx() }

        // Draw delicate dashed cluster enclosures behind grouped cards
        Canvas(modifier = Modifier.fillMaxSize()) {
            val grouped = keptCards.filter { it.groupId != null }.groupBy { it.groupId!! }
            grouped.forEach { (gId, members) ->
                if (members.isEmpty()) return@forEach
                val group = groups.firstOrNull { it.id == gId }
                val gColor = palette.groupColors[(group?.colorIndex ?: 0).mod(palette.groupColors.size)]
                var minX = Float.MAX_VALUE
                var minY = Float.MAX_VALUE
                var maxX = Float.MIN_VALUE
                var maxY = Float.MIN_VALUE
                members.forEach { c ->
                    val override = dragTempPos[c.id]
                    val x = override?.x ?: (c.canvasX * wPx)
                    val y = override?.y ?: (c.canvasY * hPx)
                    minX = minOf(minX, x)
                    minY = minOf(minY, y)
                    maxX = maxOf(maxX, x + cardWPx)
                    maxY = maxOf(maxY, y + cardHPx)
                }
                val padX = 12.dp.toPx()
                val padTop = 32.dp.toPx()
                val padBot = 12.dp.toPx()
                drawRoundRect(
                    color = gColor.copy(alpha = 0.08f),
                    topLeft = Offset(minX - padX, minY - padTop),
                    size = Size((maxX - minX) + padX * 2, (maxY - minY) + padTop + padBot),
                    cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                )
                drawRoundRect(
                    color = gColor.copy(alpha = 0.45f),
                    topLeft = Offset(minX - padX, minY - padTop),
                    size = Size((maxX - minX) + padX * 2, (maxY - minY) + padTop + padBot),
                    cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                )
            }
        }

        // Group labels above enclosures (tappable to rename / manage group)
        val groupedById = keptCards.filter { it.groupId != null }.groupBy { it.groupId!! }
        groupedById.forEach { (gId, members) ->
            val group = groups.firstOrNull { it.id == gId } ?: return@forEach
            val gColor = palette.groupColors[group.colorIndex.mod(palette.groupColors.size)]
            val minX = members.minOf { c -> dragTempPos[c.id]?.x ?: (c.canvasX * wPx) }
            val minY = members.minOf { c -> dragTempPos[c.id]?.y ?: (c.canvasY * hPx) }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.deepPanel.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, gColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (minX - with(density) { 4.dp.toPx() }).roundToInt(),
                            (minY - with(density) { 26.dp.toPx() }).roundToInt()
                        )
                    }
                    .clickable { onEditGroup(group.id) }
                    .testTag("canvas_group_${group.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = gColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.ink
                    )
                }
            }
        }

        // Quiet empty-canvas invitation when no kept cards or notes exist yet
        if (keptCards.isEmpty() && notes.isEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 36.dp)
                    .widthIn(max = 360.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .background(palette.cardSurface.copy(alpha = 0.85f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "NOCTURNE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "An empty dark canvas. Hold or tap the floating orb to search. Swipe right on any card to keep it here, drag to arrange, or save selected text as a note.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted
                )
                Spacer(modifier = Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent,
                        modifier = Modifier
                            .clickable { onOpenSearch() }
                            .testTag("empty_search_cta")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = palette.voidBg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Open a page",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.voidBg
                            )
                        }
                    }
                    if (unkeptCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.borderGlow),
                            modifier = Modifier
                                .clickable { onOpenCardStack(unkeptCount) }
                                .testTag("empty_stack_cta")
                        ) {
                            Text(
                                text = "$unkeptCount active",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Kept Cards — freely draggable on canvas, drop onto another to Group or Split Screen
        keptCards.forEach { card ->
            val currentPos = dragTempPos[card.id] ?: Offset(card.canvasX * wPx, card.canvasY * hPx)
            val isDragging = draggedCardId == card.id
            val groupColor = card.groupId?.let { gId ->
                val g = groups.firstOrNull { it.id == gId }
                palette.groupColors[(g?.colorIndex ?: 0).mod(palette.groupColors.size)]
            }
            var liveX by remember(card.id) { mutableFloatStateOf(currentPos.x) }
            var liveY by remember(card.id) { mutableFloatStateOf(currentPos.y) }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface.copy(alpha = if (isDragging) 0.96f else 0.90f),
                border = BorderStroke(
                    width = if (isDragging) 1.6.dp else 1.dp,
                    color = when {
                        isDragging -> palette.accent
                        groupColor != null -> groupColor.copy(alpha = 0.55f)
                        else -> palette.borderGlow.copy(alpha = 0.72f)
                    }
                ),
                shadowElevation = if (isDragging) 16.dp else 6.dp,
                modifier = Modifier
                    .zIndex(if (isDragging) 10f else 1f)
                    .offset {
                        val pos = dragTempPos[card.id] ?: Offset(card.canvasX * wPx, card.canvasY * hPx)
                        IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                    }
                    .size(width = 154.dp, height = 112.dp)
                    .pointerInput(card.id, keptCards) {
                        detectDragGestures(
                            onDragStart = {
                                draggedCardId = card.id
                                liveX = card.canvasX * wPx
                                liveY = card.canvasY * hPx
                                dragTempPos = dragTempPos + (card.id to Offset(liveX, liveY))
                            },
                            onDragEnd = {
                                val dropX = liveX
                                val dropY = liveY
                                // Check overlap with any other kept card to offer Group or Split Screen
                                val target = keptCards.firstOrNull { other ->
                                    other.id != card.id &&
                                        abs((other.canvasX * wPx) - dropX) < cardWPx * 0.62f &&
                                        abs((other.canvasY * hPx) - dropY) < cardHPx * 0.62f
                                }
                                draggedCardId = null
                                dragTempPos = dragTempPos - card.id
                                if (target != null) {
                                    onCardDroppedOnCard(card.id, target.id)
                                } else {
                                    onMoveCard(card.id, dropX / wPx, dropY / hPx)
                                }
                            },
                            onDragCancel = {
                                draggedCardId = null
                                dragTempPos = dragTempPos - card.id
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                liveX = (liveX + amount.x).coerceIn(8f, (wPx - cardWPx - 8f).coerceAtLeast(8f))
                                liveY = (liveY + amount.y).coerceIn(with(density) { 44.dp.toPx() }, (hPx - cardHPx - 24f).coerceAtLeast(44f))
                                dragTempPos = dragTempPos + (card.id to Offset(liveX, liveY))
                            }
                        )
                    }
                    .clickable { onOpenCard(card.id) }
                    .testTag("kept_card_${card.id}")
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (UrlUtils.isSecureUrl(card.url)) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (UrlUtils.isSecureUrl(card.url)) palette.secondary else palette.danger,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = UrlUtils.displayDomain(card.url),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = card.title.ifBlank { UrlUtils.displayDomain(card.url) },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (card.purpose.isNotBlank()) {
                        Text(
                            text = card.purpose,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "kept · drag to group",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSubtle,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Saved text notes on the Home Canvas, linked to source pages
        notes.forEach { note ->
            val currentPos = noteTempPos[note.id] ?: Offset(note.canvasX * wPx, note.canvasY * hPx)
            val tint = palette.noteTints[note.tintIndex.mod(palette.noteTints.size)]
            var liveX by remember(note.id) { mutableFloatStateOf(currentPos.x) }
            var liveY by remember(note.id) { mutableFloatStateOf(currentPos.y) }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tint.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.36f)),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .zIndex(2f)
                    .offset {
                        val pos = noteTempPos[note.id] ?: Offset(note.canvasX * wPx, note.canvasY * hPx)
                        IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                    }
                    .size(width = 166.dp, height = 118.dp)
                    .pointerInput(note.id) {
                        detectDragGestures(
                            onDragStart = {
                                liveX = note.canvasX * wPx
                                liveY = note.canvasY * hPx
                                noteTempPos = noteTempPos + (note.id to Offset(liveX, liveY))
                            },
                            onDragEnd = {
                                noteTempPos = noteTempPos - note.id
                                onMoveNote(note.id, liveX / wPx, liveY / hPx)
                            },
                            onDragCancel = {
                                noteTempPos = noteTempPos - note.id
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                liveX = (liveX + amount.x).coerceIn(8f, (wPx - noteWPx - 8f).coerceAtLeast(8f))
                                liveY = (liveY + amount.y).coerceIn(with(density) { 44.dp.toPx() }, (hPx - noteHPx - 24f).coerceAtLeast(44f))
                                noteTempPos = noteTempPos + (note.id to Offset(liveX, liveY))
                            }
                        )
                    }
                    .clickable { onOpenNote(note) }
                    .testTag("canvas_note_${note.id}")
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(11.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.StickyNote2,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "NOTE",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }
                    Text(
                        text = note.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.ink,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (note.sourceUrl.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { onOpenNoteSource(note) }
                                .padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = "Open source page",
                                tint = palette.secondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = UrlUtils.displayDomain(note.sourceUrl),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Subtle minimal status indicator top-left only when canvas has items
        if (keptCards.isNotEmpty() || notes.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "CANVAS",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkSubtle
                )
                if (unkeptCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.cardSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.clickable { onOpenCardStack(unkeptCount) }
                    ) {
                        Text(
                            text = "$unkeptCount expiring",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Drop choice pill when dragging one kept card onto another on the Home Canvas
        if (dropPrompt != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.deepPanel,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 110.dp)
                    .testTag("canvas_drop_prompt")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accentDim,
                        modifier = Modifier.clickable {
                            onGroupDroppedCards(dropPrompt.draggedCardId, dropPrompt.targetCardId)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Group",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.secondaryDim,
                        modifier = Modifier.clickable {
                            onSplitDroppedCards(dropPrompt.draggedCardId, dropPrompt.targetCardId)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallSplit,
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Split",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                        modifier = Modifier
                            .clickable { onDismissDropPrompt() }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}
