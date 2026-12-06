package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lostf1sh.pixelplayeross.presentation.components.player.MorphingPlayPauseIcon
import com.lostf1sh.pixelplayeross.ui.theme.ChromeNightColors
import com.lostf1sh.pixelplayeross.ui.theme.chromeGloss

private val GhostFill = Color.White.copy(alpha = 0.04f)
private val GhostRing = Color.White.copy(alpha = 0.12f)

/** Aqua glass pill: the one primary action on a Chrome Night screen. */
@Composable
fun ChromeAquaPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = ChromeNightColors.Accent,
            contentColor = ChromeNightColors.OnAccent,
            disabledContainerColor = ChromeNightColors.Accent.copy(alpha = 0.3f),
            disabledContentColor = ChromeNightColors.OnAccent.copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(horizontal = 22.dp),
        modifier = modifier
            .height(44.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = CircleShape,
                ambientColor = ChromeNightColors.Accent,
                spotColor = ChromeNightColors.Accent
            )
            .chromeGloss(CircleShape, enabled = true),
        content = content
    )
}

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
            .alpha(if (enabled) 1f else 0.4f)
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
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(if (active) ChromeNightColors.Accent.copy(alpha = 0.12f) else GhostFill)
            .border(1.dp, if (active) ChromeNightColors.Accent else GhostRing, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}
