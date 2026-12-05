package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.size.Size
import kotlin.math.min

/** One turn at 33⅓ rpm. */
private const val MS_PER_REVOLUTION = 1800

/**
 * An album sleeve with its record. [recordOut] slides the record half out of the right edge;
 * [spinning] turns it at 33⅓ rpm, spinning up and down smoothly instead of snapping.
 *
 * The composable is 1.5× as wide as it is tall, so the record has room to come out.
 */
@Composable
fun VinylSleeve(
    artModel: Any?,
    contentDescription: String?,
    recordOut: Boolean,
    spinning: Boolean,
    modifier: Modifier = Modifier,
) {
    val slide by animateFloatAsState(
        targetValue = if (recordOut) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 120f),
        label = "recordSlide"
    )

    val angle = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        if (spinning) {
            // Spin up over a quarter turn, then run at constant speed.
            angle.animateTo(
                angle.value + 90f,
                tween(durationMillis = MS_PER_REVOLUTION / 2, easing = FastOutSlowInEasing)
            )
            while (true) {
                angle.snapTo(angle.value % 360f)
                angle.animateTo(
                    angle.value + 360f,
                    tween(durationMillis = MS_PER_REVOLUTION, easing = LinearEasing)
                )
            }
        } else if (angle.value != 0f) {
            // Coast to a stop.
            angle.animateTo(
                angle.value + 50f,
                tween(durationMillis = 700, easing = FastOutSlowInEasing)
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier.aspectRatio(1.5f),
        contentAlignment = Alignment.CenterStart
    ) {
        val sleeveSize = maxHeight
        val recordSize = sleeveSize * 0.94f
        val travel = sleeveSize * 0.5f

        // The record sits behind the sleeve and slides out to the right.
        Box(
            modifier = Modifier
                .size(recordSize)
                .offset(x = (sleeveSize - recordSize) / 2 + travel * slide)
                .zIndex(0f)
        ) {
            VinylRecord(
                labelModel = artModel,
                angleDegrees = { angle.value },
                modifier = Modifier.fillMaxSize()
            )
        }

        // The sleeve.
        Box(
            modifier = Modifier
                .size(sleeveSize)
                .zIndex(1f)
                .shadow(elevation = 18.dp, shape = RoundedCornerShape(3.dp))
                .background(Color(0xFF111111), RoundedCornerShape(3.dp))
        ) {
            SmartImage(
                model = artModel,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(3.dp),
                targetSize = Size(900, 900)
            )
            // Card-stock feel: soft light from the top left and a shaded opening edge.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            0f to Color.White.copy(alpha = 0.10f),
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.18f)
                        ),
                        RoundedCornerShape(3.dp)
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.93f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.35f)
                        ),
                        RoundedCornerShape(3.dp)
                    )
                    .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(3.dp))
            )
        }
    }
}

/**
 * A black vinyl record with grooves, the album art as its centre label, and a fixed sheen
 * that stays still while the disc turns underneath it, like light on a real record.
 */
@Composable
fun VinylRecord(
    labelModel: Any?,
    angleDegrees: () -> Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Rotating part: disc, grooves and label.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = angleDegrees() },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = min(size.width, size.height) / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to Color(0xFF1C1C1C),
                        0.7f to Color(0xFF0E0E0E),
                        1f to Color(0xFF050505),
                        center = center,
                        radius = r
                    ),
                    radius = r
                )
                // Grooves between the run-out and the lead-in.
                val grooveStart = r * 0.40f
                val grooveEnd = r * 0.96f
                val grooveCount = 46
                for (i in 0..grooveCount) {
                    val gr = grooveStart + (grooveEnd - grooveStart) * i / grooveCount
                    drawCircle(
                        color = Color.White.copy(alpha = if (i % 7 == 0) 0.07f else 0.035f),
                        radius = gr,
                        style = Stroke(width = 0.8f)
                    )
                }
                // Gaps between tracks.
                listOf(0.55f, 0.68f, 0.81f).forEach { f ->
                    drawCircle(
                        color = Color.Black,
                        radius = r * f,
                        style = Stroke(width = r * 0.012f)
                    )
                }
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = r * 0.995f,
                    style = Stroke(width = 1.5f)
                )
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val labelSize = maxWidth * 0.36f
                Box(
                    modifier = Modifier
                        .size(labelSize)
                        .background(Color(0xFF2A2A2A), CircleShape)
                ) {
                    SmartImage(
                        model = labelModel,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape,
                        targetSize = Size(400, 400)
                    )
                }
                // Spindle hole.
                Box(
                    modifier = Modifier
                        .size(maxWidth * 0.028f)
                        .background(Color(0xFF0A0A0A), CircleShape)
                        .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                )
            }
        }

        // Still sheen on top, as a ring over the grooves so the label art stays clean.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = min(size.width, size.height) / 2f
            val inner = r * 0.38f
            drawCircle(
                brush = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.10f to Color.White.copy(alpha = 0.10f),
                    0.18f to Color.Transparent,
                    0.50f to Color.Transparent,
                    0.60f to Color.White.copy(alpha = 0.08f),
                    0.68f to Color.Transparent,
                    1.00f to Color.Transparent,
                    center = center
                ),
                radius = (r + inner) / 2f,
                style = Stroke(width = r - inner)
            )
        }
    }
}
