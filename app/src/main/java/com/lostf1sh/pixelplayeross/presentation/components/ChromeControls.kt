package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import com.lostf1sh.pixelplayeross.ui.theme.ChromeHairline
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lostf1sh.pixelplayeross.presentation.components.player.MorphingPlayPauseIcon
import com.lostf1sh.pixelplayeross.ui.theme.ChromeNightColors
import com.lostf1sh.pixelplayeross.ui.theme.chromeGloss

private val GhostFill = Color.White.copy(alpha = 0.04f)
private val GhostRing = Color.White.copy(alpha = 0.12f)

/**
 * Aqua glass pill: the one primary action on a Chrome Night screen. Fill, gloss, glow and touch
 * area are all on one layer (a Material Button pads itself to 48dp, which left the gloss showing
 * as a grey ring around it).
 */
@Composable
fun ChromeAquaPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .then(if (enabled) AquaGlow else Modifier)
            .then(if (enabled) Modifier else DisabledAlpha)
            .clip(CircleShape)
            .background(AquaFill)
            .chromeGloss(CircleShape, enabled = true)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides ChromeNightColors.OnAccent) {
            content()
        }
    }
}

private val AquaFill = Brush.verticalGradient(
    0f to Color(0xFFB8E8FF),
    0.5f to ChromeNightColors.Accent,
    1f to Color(0xFF5EC2F2)
)

/** Soft aqua halo drawn behind the pill: two translucent rounded rects, no blur, no extra layer. */
private val AquaGlow = Modifier.drawBehind {
    val r = size.height / 2f
    for ((spread, alpha) in GlowRings) {
        val px = spread.toPx()
        drawRoundRect(
            color = ChromeNightColors.Accent.copy(alpha = alpha),
            topLeft = Offset(-px, -px * 0.6f),
            size = Size(size.width + px * 2, size.height + px * 1.6f),
            cornerRadius = CornerRadius(r + px)
        )
    }
}
private val GlowRings = listOf(10.dp to 0.06f, 5.dp to 0.10f)

/** Brushed-chrome round play / pause. */
@Composable
fun ChromePlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .then(if (enabled) Modifier else DisabledAlpha)
            .clip(CircleShape)
            .background(ChromeNightColors.ChromeBrush)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        MorphingPlayPauseIcon(isPlaying = isPlaying, tint = ChromeNightColors.OnChrome, size = 20.dp)
    }
}

/** Ghost control: hairline ring, faint fill; aqua ring when [active]. */
@Composable
fun ChromeGhostButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .then(if (enabled) Modifier else DisabledAlpha)
            .clip(CircleShape)
            .background(if (active) ChromeNightColors.Accent.copy(alpha = 0.12f) else GhostFill)
            .border(1.dp, if (active) ChromeNightColors.Accent else GhostRing, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** Dimming for disabled controls; only disabled ones pay for the extra layer. */
private val DisabledAlpha = Modifier.alpha(0.4f)

/**
 * iPod-style menu row: plain aqua icon, title, one-line subtitle, chevron, hairline underneath.
 * Replaces the M3 "icon in a coloured circle on a rounded card" rows under Chrome Night.
 */
@Composable
fun ChromeMenuRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .then(ChromeHairline)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides ChromeNightColors.Accent) { icon() }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = ChromeNightColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChromeNightColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = ChromeNightColors.Muted,
            modifier = Modifier.size(20.dp)
        )
    }
}
