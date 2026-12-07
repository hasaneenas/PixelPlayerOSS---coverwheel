package com.lostf1sh.pixelplayeross.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.unit.dp

/*
 * Chrome Night: black space, one aqua accent, chrome only on things you press.
 * A theme preset (Settings > Appearance > Theme preset), so it costs nothing when it's off:
 * screens read [LocalChromeNight] only where they draw something different.
 */

/** True while the Chrome Night preset is active. */
val LocalChromeNight = staticCompositionLocalOf { false }

object ChromeNightColors {
    val Void = Color(0xFF050506)
    val Panel = Color(0xFF0E0F12)
    val Text = Color(0xFFF2F4F7)
    val Muted = Color(0xFF8A9099)
    val Accent = Color(0xFF7FD4FF)
    val AccentDeep = Color(0xFF3FA9E0)
    val OnAccent = Color(0xFF06131C)
    val OnChrome = Color(0xFF1B1F24)

    /** Polished-metal fill for play/pause: bright top, a hard split at the middle, lit bottom. */
    val ChromeBrush = Brush.verticalGradient(
        0f to Color(0xFFF7F9FC),
        0.48f to Color(0xFFC9CED6),
        0.52f to Color(0xFF9AA1AB),
        1f to Color(0xFFE3E7EC)
    )
}

val ChromeNightColorScheme: ColorScheme = darkColorScheme(
    primary = ChromeNightColors.Accent,
    onPrimary = ChromeNightColors.OnAccent,
    primaryContainer = Color(0xFF123A50),
    onPrimaryContainer = Color(0xFFCDEFFF),
    inversePrimary = ChromeNightColors.AccentDeep,
    secondary = Color(0xFFC9CED6),
    onSecondary = ChromeNightColors.OnChrome,
    secondaryContainer = Color(0xFF1C1F24),
    onSecondaryContainer = Color(0xFFE3E7EC),
    tertiary = Color(0xFF9FDDFF),
    onTertiary = ChromeNightColors.OnAccent,
    tertiaryContainer = Color(0xFF15303F),
    onTertiaryContainer = Color(0xFFCDEFFF),
    // Transparent so each screen shows the glossy floor that ScreenWrapper paints behind it.
    background = Color.Transparent,
    onBackground = ChromeNightColors.Text,
    surface = ChromeNightColors.Void,
    onSurface = ChromeNightColors.Text,
    surfaceVariant = Color(0xFF16181C),
    onSurfaceVariant = ChromeNightColors.Muted,
    surfaceTint = ChromeNightColors.Accent,
    inverseSurface = ChromeNightColors.Text,
    inverseOnSurface = ChromeNightColors.Panel,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF1B0000),
    errorContainer = Color(0xFF4A1414),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF3A3F47),
    outlineVariant = Color(0xFF1F2227),
    scrim = Color.Black,
    surfaceBright = Color(0xFF24272D),
    surfaceDim = ChromeNightColors.Void,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0B0D),
    surfaceContainer = ChromeNightColors.Panel,
    surfaceContainerHigh = Color(0xFF15171B),
    surfaceContainerHighest = Color(0xFF1C1F24),
)

/** Keeps a palette's accents (album colours, genre colours) but puts it on Chrome Night's black. */
fun ColorScheme.withChromeNightSurfaces(): ColorScheme = copy(
    background = ChromeNightColors.Void,
    surface = ChromeNightColors.Void,
    surfaceDim = ChromeNightColors.Void,
    surfaceBright = ChromeNightColorScheme.surfaceBright,
    surfaceContainerLowest = ChromeNightColorScheme.surfaceContainerLowest,
    surfaceContainerLow = ChromeNightColorScheme.surfaceContainerLow,
    surfaceContainer = ChromeNightColorScheme.surfaceContainer,
    surfaceContainerHigh = ChromeNightColorScheme.surfaceContainerHigh,
    surfaceContainerHighest = ChromeNightColorScheme.surfaceContainerHighest,
    surfaceVariant = ChromeNightColorScheme.surfaceVariant,
    onBackground = ChromeNightColors.Text,
    onSurface = ChromeNightColors.Text,
)

/**
 * The Cover Flow floor, app-wide: black at the top, a dim glossy floor rising toward the bottom.
 * Painted once per screen by ScreenWrapper.
 */
val ChromeFloorBrush = Brush.verticalGradient(
    0f to ChromeNightColors.Void,
    0.45f to Color(0xFF060608),
    0.72f to Color(0xFF0D0E11),
    1f to Color(0xFF17181C)
)

/** Glass highlight over the top half and a hard mid-line, one cached brush per size. */
private val GlossBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.50f),
    0.49f to Color.White.copy(alpha = 0.10f),
    0.51f to Color.Black.copy(alpha = 0.10f),
    1f to Color.White.copy(alpha = 0.12f)
)

/**
 * Y2K glass on a filled control (the aqua pill). Drawn over the content with one cached
 * outline, so it's cheap; does nothing unless [enabled].
 */
fun Modifier.chromeGloss(shape: Shape, enabled: Boolean): Modifier =
    if (!enabled) {
        this
    } else {
        drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            onDrawWithContent {
                drawContent()
                drawOutline(outline, GlossBrush)
            }
        }
    }

/** A faint version of the gloss for big surfaces (tiles, panels): lit top, soft floor reflection. */
private val SheenBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.10f),
    0.48f to Color.White.copy(alpha = 0.025f),
    0.5f to Color.Transparent,
    0.85f to Color.Transparent,
    1f to Color.White.copy(alpha = 0.04f)
)

/** Soft sheen over a surface, the panel equivalent of [chromeGloss]. */
fun Modifier.chromeSheen(shape: Shape, enabled: Boolean): Modifier =
    if (!enabled) {
        this
    } else {
        drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            onDrawWithContent {
                drawContent()
                drawOutline(outline, SheenBrush)
            }
        }
    }

private val HairlineColor = Color.White.copy(alpha = 0.07f)

/** One-pixel divider along the bottom edge, as in the Chrome Night lists. Shared, no allocation per row. */
val ChromeHairline: Modifier = Modifier.drawBehind {
    val y = size.height - 0.5f
    drawLine(HairlineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
}

/** Near-square corners everywhere the theme's shapes are used (sheets, dialogs, menus, cards). */
val ChromeNightShapes = androidx.compose.material3.Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(2.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(3.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(6.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
)
