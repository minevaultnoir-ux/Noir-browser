package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.state.DomainPillState
import com.example.ui.theme.NocturneTheme

@Composable
fun FloatingDomainPill(
    pill: DomainPillState?,
    visible: Boolean,
    onToggleSiteAdBlock: (host: String, newEnabled: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NocturneTheme.palette

    AnimatedVisibility(
        visible = visible && pill != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier.statusBarsPadding()
    ) {
        if (pill == null) return@AnimatedVisibility
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.deepPanel.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 1.dp,
                color = if (pill.isSecure) palette.borderGlow else palette.danger.copy(alpha = 0.65f)
            ),
            shadowElevation = 10.dp,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clickable {
                    onToggleSiteAdBlock(pill.domain, !pill.isAdBlockActive)
                }
                .testTag("domain_pill")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = if (pill.isSecure) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = stringResource(
                        if (pill.isSecure) R.string.cd_lock_secure else R.string.cd_lock_insecure
                    ),
                    tint = if (pill.isSecure) palette.secondary else palette.danger,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = pill.domain.ifBlank { "Nocturne" },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = if (pill.isAdBlockActive) "Ad block on" else "Ad block off",
                    tint = if (pill.isAdBlockActive) palette.accent else palette.inkSubtle,
                    modifier = Modifier.size(13.dp)
                )
                if (pill.adBlockedCount > 0 && pill.isAdBlockActive) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = pill.adBlockedCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
            }
        }
    }
}
