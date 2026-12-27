package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NocturneTheme

@Composable
fun GestureGuideOverlay(
    onGotIt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(palette.voidBg.copy(alpha = 0.90f))
            .padding(22.dp)
            .testTag("gesture_guide_overlay")
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.deepPanel,
            border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.5f)),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = "Welcome to Nocturne",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "No address bar, no tab clutter. Just your thumb and a quiet canvas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted
                )

                Spacer(modifier = Modifier.height(18.dp))

                GuideRow(
                    icon = Icons.Rounded.RadioButtonChecked,
                    title = "One floating orb",
                    detail = "Tap or hold & drag to spin the radial wheel. Quick-drag to snap it to either edge."
                )
                GuideRow(
                    icon = Icons.Rounded.Swipe,
                    title = "Swipe cards in stack view",
                    detail = "Swipe right to keep on your canvas, left to discard with Undo. Never interrupts page scrolling."
                )
                GuideRow(
                    icon = Icons.Rounded.Timer,
                    title = "30-minute focus ring",
                    detail = "Unkept cards count down in the background and expire cleanly after 30 minutes."
                )
                GuideRow(
                    icon = Icons.Rounded.CallSplit,
                    title = "Drag to split or group",
                    detail = "Hold & drag a card onto another in the stack for Split Screen, or onto kept cards on the canvas to group."
                )
                GuideRow(
                    icon = Icons.Rounded.StickyNote2,
                    title = "Selection → canvas note",
                    detail = "Select text on any page and tap “Save as Note” to pin a linked quote onto your canvas."
                )
                GuideRow(
                    icon = Icons.Rounded.NightsStay,
                    title = "Night mode & shields",
                    detail = "Warm dim overlay, local ad & popup blocker with per-site switch, and Safe Browsing built in."
                )

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onGotIt() }
                        .testTag("guide_got_it_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 14.dp)) {
                        Text(
                            text = "Start browsing",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.voidBg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideRow(
    icon: ImageVector,
    title: String,
    detail: String
) {
    val palette = NocturneTheme.palette
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .background(palette.cardElevated, CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted
            )
        }
    }
}
