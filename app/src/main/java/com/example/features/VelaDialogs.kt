package com.example.features

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.PermissionKind
import com.example.core.PermissionRequestUi
import com.example.core.ReaderArticle
import com.example.core.ReaderTheme
import com.example.core.TabGroupRecord
import com.example.design.GlassTone
import com.example.design.GroupedCard
import com.example.design.LiquidGlassButton
import com.example.design.LiquidGlassDialog
import com.example.design.LiquidGlassTextField
import com.example.design.SheetHandle
import com.example.design.SheetSpacer
import com.example.design.SheetSurface
import com.example.design.Vela
import com.example.design.VelaDivider
import com.example.design.VelaLogoMark
import com.example.design.liquidGlass
import com.example.design.rubberBandOverscroll
import com.example.design.velaPressScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderModeSheet(
    article: ReaderArticle,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var readerTheme by remember { mutableStateOf(ReaderTheme.LIGHT) }
    var fontSize by remember { mutableFloatStateOf(17f) }

    val (topBg, bottomBg, fg, sub) = when (readerTheme) {
        ReaderTheme.LIGHT -> ReaderColors(Color(0xF5FFFFFF), Color(0xECF4F6FA), Color(0xFF111111), Color(0xFF666666))
        ReaderTheme.SEPIA -> ReaderColors(Color(0xF6F8F1E3), Color(0xECECE0C8), Color(0xFF3E3021), Color(0xFF7B6751))
        ReaderTheme.DARK -> ReaderColors(Color(0xF21E1E22), Color(0xEC111114), Color(0xFFF2F2F7), Color(0xFF98989F))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.verticalGradient(listOf(topBg, bottomBg)))
                .border(
                    width = 1.1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (readerTheme == ReaderTheme.DARK) 0.35f else 0.9f),
                            Vela.colors.glassRimMid,
                            Vela.colors.glassRimEnd
                        )
                    ),
                    shape = RoundedCornerShape(32.dp)
                )
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .navigationBarsPadding()
                .testTag("reader_mode_sheet")
        ) {
            SheetHandle()
            SheetSpacer(12.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ReaderTheme.entries.forEach { t ->
                        val chipBg = when (t) {
                            ReaderTheme.LIGHT -> Color(0xFFF2F2F7)
                            ReaderTheme.SEPIA -> Color(0xFFE7DAC0)
                            ReaderTheme.DARK -> Color(0xFF2C2C2E)
                        }
                        val selected = readerTheme == t
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .velaPressScale(interaction, pressedScale = 0.88f)
                                .clickable(interactionSource = interaction, indication = null) { readerTheme = t }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(chipBg)
                                    .border(
                                        width = if (selected) 2.2.dp else 0.8.dp,
                                        color = if (selected) Vela.colors.accent else fg.copy(alpha = 0.22f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderFontPill("A-", fg) { fontSize = (fontSize - 2f).coerceAtLeast(14f) }
                    ReaderFontPill("A+", fg) { fontSize = (fontSize + 2f).coerceAtMost(24f) }
                }
            }
            SheetSpacer(12.dp)
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .clipToBounds()
                    .rubberBandOverscroll(maxPullPx = 110f)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = article.title,
                    fontSize = (fontSize + 7).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    lineHeight = (fontSize + 13).sp,
                    color = fg
                )
                if (article.byline.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(article.byline, fontSize = 13.sp, color = sub)
                }
                Spacer(Modifier.height(16.dp))
                article.paragraphs.forEach { para ->
                    Text(
                        text = para,
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 1.55f).sp,
                        fontFamily = FontFamily.Serif,
                        color = fg
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }
}

private data class ReaderColors(
    val topBg: Color,
    val bottomBg: Color,
    val fg: Color,
    val sub: Color
)

@Composable
private fun ReaderFontPill(label: String, fg: Color, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(40.dp)
            .minimumInteractiveComponentSize()
            .velaPressScale(interaction, pressedScale = 0.90f)
            .clip(CircleShape)
            .background(fg.copy(alpha = 0.08f))
            .border(0.75.dp, fg.copy(alpha = 0.16f), CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

@Composable
fun FavoriteEditorDialog(
    isEdit: Boolean,
    initialTitle: String,
    initialUrl: String,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    LiquidGlassDialog(
        title = stringResource(if (isEdit) R.string.favorite_edit else R.string.favorite_new),
        onDismiss = onDismiss,
        actions = {
            if (onDelete != null) {
                LiquidGlassButton(
                    text = stringResource(R.string.action_delete),
                    onClick = onDelete,
                    primary = false,
                    destructive = true
                )
            }
            LiquidGlassButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                primary = false
            )
            LiquidGlassButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(title, url) },
                enabled = url.isNotBlank(),
                primary = true
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LiquidGlassTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = stringResource(R.string.favorite_title_label)
            )
            LiquidGlassTextField(
                value = url,
                onValueChange = { url = it },
                placeholder = stringResource(R.string.favorite_url_label)
            )
        }
    }
}

@Composable
fun GroupEditorDialog(
    isRename: Boolean,
    initialName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    LiquidGlassDialog(
        title = stringResource(if (isRename) R.string.tabs_rename_group else R.string.tabs_new_group),
        onDismiss = onDismiss,
        actions = {
            LiquidGlassButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                primary = false
            )
            LiquidGlassButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(name) },
                enabled = name.isNotBlank(),
                primary = true
            )
        }
    ) {
        LiquidGlassTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = stringResource(R.string.group_name_label)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveTabSheet(
    groups: List<TabGroupRecord>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        SheetSurface {
            SheetHandle()
            SheetSpacer(10.dp)
            Text(stringResource(R.string.tabs_move_group), style = MaterialTheme.typography.titleMedium, color = Vela.colors.ink)
            SheetSpacer(10.dp)
            GroupedCard {
                groups.forEachIndexed { idx, g ->
                    val interaction = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .velaPressScale(interaction, pressedScale = 0.97f)
                            .clickable(interactionSource = interaction, indication = null) { onSelect(g.id) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(g.name, style = MaterialTheme.typography.bodyLarge, color = Vela.colors.ink)
                    }
                    if (idx != groups.lastIndex) VelaDivider()
                }
            }
        }
    }
}

@Composable
fun SimpleConfirmDialog(
    title: String,
    body: String,
    confirmText: String,
    destructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    LiquidGlassDialog(
        title = title,
        onDismiss = onDismiss,
        actions = {
            LiquidGlassButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                primary = false
            )
            LiquidGlassButton(
                text = confirmText,
                onClick = onConfirm,
                primary = !destructive,
                destructive = destructive
            )
        }
    ) {
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Vela.colors.inkSecondary)
    }
}

@Composable
fun SslWarningDialog(host: String, onDismiss: () -> Unit) {
    LiquidGlassDialog(
        title = stringResource(R.string.ssl_warning_title),
        icon = Icons.Outlined.Security,
        iconTint = Vela.colors.destructive,
        onDismiss = onDismiss,
        actions = {
            LiquidGlassButton(
                text = stringResource(R.string.action_close),
                onClick = onDismiss,
                primary = true
            )
        }
    ) {
        Text(
            text = stringResource(R.string.ssl_warning_body, host),
            style = MaterialTheme.typography.bodyMedium,
            color = Vela.colors.inkSecondary
        )
    }
}

@Composable
fun SitePermissionDialog(
    request: PermissionRequestUi,
    onAllow: () -> Unit,
    onBlock: () -> Unit
) {
    val kindLabel = stringResource(
        when (request.kind) {
            PermissionKind.CAMERA -> R.string.perm_camera
            PermissionKind.MICROPHONE -> R.string.perm_mic
            PermissionKind.LOCATION -> R.string.perm_location
        }
    )
    LiquidGlassDialog(
        title = stringResource(R.string.permission_title),
        onDismiss = onBlock,
        actions = {
            LiquidGlassButton(
                text = stringResource(R.string.action_block),
                onClick = onBlock,
                primary = false
            )
            LiquidGlassButton(
                text = stringResource(R.string.action_allow),
                onClick = onAllow,
                primary = true
            )
        }
    ) {
        Text(
            text = stringResource(R.string.permission_body, request.host, kindLabel),
            style = MaterialTheme.typography.bodyMedium,
            color = Vela.colors.inkSecondary
        )
    }
}

@Composable
fun LockOverlay(onUnlock: () -> Unit) {
    val colors = Vela.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().background(colors.canvas).padding(32.dp)
    ) {
        VelaLogoMark(size = 76.dp)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineSmall, color = colors.ink)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.lock_subtitle), style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
        Spacer(Modifier.height(22.dp))
        LiquidGlassButton(
            text = stringResource(R.string.lock_button),
            onClick = onUnlock,
            primary = true,
            modifier = Modifier.width(180.dp)
        )
    }
}
