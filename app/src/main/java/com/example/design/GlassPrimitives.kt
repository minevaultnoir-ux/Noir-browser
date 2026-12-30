package com.example.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R

enum class GlassTone {
    CHROME,
    CARD,
    SHEET,
    ACCENT,
    PRIVATE
}

/**
 * Classic iOS 27 Liquid Glass surface:
 * - Soft directional shadow
 * - Multi-stop vertical optical refraction gradient
 * - Whisper-thin inner top specular highlight
 * - Diagonal jewel-like rim bevel stroke
 *
 * Uses pure Compose Canvas/Brush rendering (zero RenderEffect stalls) for locked 120Hz fluidity.
 */
@Composable
fun Modifier.liquidGlass(
    tone: GlassTone = GlassTone.CHROME,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 10.dp,
    borderWidth: Dp = 1.dp,
    accentRim: Color? = null
): Modifier {
    val c = Vela.colors
    val (topColor, bottomColor, rimStart, rimMid, rimEnd, specColor) = when (tone) {
        GlassTone.CHROME -> GlassSpec(c.glassTop, c.glassBottom, c.glassRimStart, c.glassRimMid, c.glassRimEnd, c.glassInnerSpec)
        GlassTone.CARD -> GlassSpec(c.cardGlassTop, c.cardGlassBottom, c.glassRimStart, c.glassRimMid, c.glassRimEnd, c.glassInnerSpec.copy(alpha = c.glassInnerSpec.alpha * 0.7f))
        GlassTone.SHEET -> GlassSpec(c.sheetGlassTop, c.sheetGlassBottom, c.glassRimStart, c.glassRimMid, c.glassRimEnd, c.glassInnerSpec)
        GlassTone.ACCENT -> GlassSpec(c.accentTop, c.accentBottom, Color(0xCCFFFFFF), Color(0x44FFFFFF), Color(0x22003080), Color(0x70FFFFFF))
        GlassTone.PRIVATE -> GlassSpec(c.privateGlassTop, c.privateGlassBottom, c.privateRimStart, c.glassRimMid, c.glassRimEnd, c.glassInnerSpec)
    }

    val effectiveRim = if (accentRim != null) {
        Brush.linearGradient(
            colors = listOf(accentRim.copy(alpha = 0.85f), rimStart.copy(alpha = 0.65f), accentRim.copy(alpha = 0.45f)),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(rimStart, rimMid, rimEnd),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    val ambient = if (c.isDark) Color(0x66000000) else Color(0x220A2044)
    val spot = if (tone == GlassTone.ACCENT) c.accent.copy(alpha = 0.35f) else if (c.isDark) Color(0x88000000) else Color(0x1F0A2044)

    return this
        .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = ambient, spotColor = spot)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
        .drawWithContent {
            drawContent()
            // Subtle inner top specular reflection sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(specColor.copy(alpha = specColor.alpha * 0.42f), Color.Transparent),
                    startY = 0f,
                    endY = (size.height * 0.36f).coerceAtMost(28.dp.toPx())
                )
            )
        }
        .border(width = borderWidth, brush = effectiveRim, shape = shape)
}

private data class GlassSpec(
    val top: Color,
    val bottom: Color,
    val rimStart: Color,
    val rimMid: Color,
    val rimEnd: Color,
    val innerSpec: Color
)

/**
 * Compatibility helper routed to the upgraded iOS 27 Liquid Glass renderer.
 */
@Composable
fun Modifier.velaGlassSurface(
    fill: Color,
    border: Color,
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 6.dp
): Modifier {
    val c = Vela.colors
    val tone = when {
        fill == c.accent || fill == c.privateAccent -> GlassTone.ACCENT
        fill == c.privateGlass -> GlassTone.PRIVATE
        fill == c.card -> GlassTone.CARD
        else -> GlassTone.CHROME
    }
    return this.liquidGlass(tone = tone, shape = shape, elevation = elevation)
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrivate: Boolean = false,
    tint: Color? = null,
    testTag: String = ""
) {
    val colors = Vela.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.68f),
        label = "glassBtnScale"
    )
    val accent = if (isPrivate) colors.privateAccent else colors.accent

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                tone = if (isPrivate) GlassTone.PRIVATE else GlassTone.CHROME,
                shape = CircleShape,
                elevation = 8.dp
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: accent,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun SheetSurface(
    testTag: String = "",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .liquidGlass(
                tone = GlassTone.SHEET,
                shape = RoundedCornerShape(32.dp),
                elevation = 22.dp,
                borderWidth = 1.1.dp
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .navigationBarsPadding()
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        content = content
    )
}

@Composable
fun SheetHandle() {
    val colors = Vela.colors
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.5.dp)
                .clip(CircleShape)
                .background(colors.inkSecondary.copy(alpha = if (colors.isDark) 0.48f else 0.30f))
        )
    }
}

@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    elevation: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(
                tone = GlassTone.CARD,
                shape = RoundedCornerShape(22.dp),
                elevation = elevation,
                borderWidth = 0.85.dp
            ),
        content = content
    )
}

@Composable
fun GlassSegmentedTrack(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val colors = Vela.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(if (colors.isDark) Color(0x55FFFFFF).copy(alpha = 0.10f) else Color(0x16000000))
            .border(0.6.dp, colors.glassRimStart.copy(alpha = if (colors.isDark) 0.25f else 0.65f), CircleShape)
            .padding(4.dp),
        content = content
    )
}

@Composable
fun RowScope.GlassSegmentItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String = ""
) {
    val colors = Vela.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .weight(1f)
            .height(40.dp)
            .then(
                if (selected) {
                    Modifier.liquidGlass(
                        tone = GlassTone.ACCENT,
                        shape = CircleShape,
                        elevation = 4.dp,
                        borderWidth = 0.75.dp
                    )
                } else {
                    Modifier.clip(CircleShape)
                }
            )
            .clickable { onClick() }
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) Color.White else colors.ink,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    val colors = Vela.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun VelaDivider(startPadding: Dp = 16.dp) {
    HorizontalDivider(
        color = Vela.colors.hairline,
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = startPadding)
    )
}

@Composable
fun SheetSpacer(height: Dp = 12.dp) = Spacer(Modifier.height(height))

@Composable
fun VelaLogoMark(
    size: Dp = 44.dp,
    cornerRadius: Dp = size * 0.25f,
    modifier: Modifier = Modifier
) {
    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.vela_logo) else null
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color(0x33007AFF),
                spotColor = Color(0x335856D6)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White)
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White, Color(0x66007AFF), Color(0x558A5CFF))
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
    ) {
        AsyncImage(
            model = R.drawable.vela_logo,
            contentDescription = stringResource(R.string.app_name),
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }
}
