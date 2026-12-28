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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.velaGlassSurface(
    fill: Color,
    border: Color,
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 6.dp
): Modifier = this
    .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = Color(0x1F000000), spotColor = Color(0x1A000000))
    .clip(shape)
    .background(fill)
    .border(width = 0.75.dp, color = border, shape = shape)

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
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.72f),
        label = "glassBtnScale"
    )
    val fill = if (isPrivate) colors.privateGlass else colors.glassFill
    val accent = if (isPrivate) colors.privateAccent else colors.accent

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .velaGlassSurface(fill = fill, border = colors.glassBorder, shape = CircleShape, elevation = 3.dp)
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
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun SheetSurface(
    testTag: String = "",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = Vela.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .velaGlassSurface(
                fill = if (colors.isDark) Color(0xF21C1C1E) else Color(0xF5F2F2F7),
                border = colors.glassBorder,
                shape = RoundedCornerShape(28.dp),
                elevation = 16.dp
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
                .width(38.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.inkSecondary.copy(alpha = 0.35f))
        )
    }
}

@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = Vela.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(0.5.dp, colors.hairline, RoundedCornerShape(18.dp)),
        content = content
    )
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    val colors = Vela.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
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
