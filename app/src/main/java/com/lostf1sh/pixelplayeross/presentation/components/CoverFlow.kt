package com.lostf1sh.pixelplayeross.presentation.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.zIndex
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * iTunes-style Cover Flow for Jetpack Compose.
 *
 * The layout maths (centre gap, stacked side items, 50° tilt, depth push-back and
 * drag-to-scroll with fling projection) is adapted from ashishgogula/coverflow,
 * a React component that is MIT licensed, Copyright (c) 2026 Ashish Gogula.
 * https://github.com/ashishgogula/coverflow
 */

/** Scroll position of a [CoverFlow], measured in items. 2.0 means item 2 is centred. */
@Stable
class CoverFlowState(initialIndex: Int) {
    internal val position = Animatable(initialIndex.toFloat())
    // State-backed so currentIndex updates when the list first arrives.
    internal var itemCount: Int by mutableIntStateOf(0)

    /** Clamp to the list, or leave the index alone while the list isn't known yet. */
    private fun clamp(index: Int): Int =
        if (itemCount > 0) index.coerceIn(0, itemCount - 1) else index.coerceAtLeast(0)

    /** Index of the item nearest the centre. */
    val currentIndex: Int by derivedStateOf {
        position.value.roundToInt().coerceIn(0, (itemCount - 1).coerceAtLeast(0))
    }

    /** True while a drag or a settle animation is moving the flow. */
    val isMoving: Boolean get() = position.isRunning

    suspend fun animateToIndex(index: Int, animationSpec: AnimationSpec<Float> = SettleSpring) {
        position.animateTo(
            targetValue = clamp(index).toFloat(),
            animationSpec = animationSpec
        )
    }

    suspend fun snapToIndex(index: Int) {
        position.snapTo(clamp(index).toFloat())
    }

    internal companion object {
        val SettleSpring = spring<Float>(dampingRatio = 1f, stiffness = 170f)
    }
}

@Composable
fun rememberCoverFlowState(initialIndex: Int = 0): CoverFlowState =
    remember { CoverFlowState(initialIndex) }

/**
 * @param itemKey stable key for each item.
 * @param maxItemSize upper bound for the centred item; it shrinks to fit the space it gets.
 * @param rotationDegrees tilt of the side items.
 * @param renderWindow how many items either side of the centre are composed. Items further
 * out are hidden behind the stacks anyway, so this keeps big libraries smooth.
 * @param reflectionColor colour the reflection fades into; pass the background colour, or
 * null to turn reflections off.
 * @param onActiveItemClick tap on the centred item. Tapping any other item scrolls to it.
 */
@Composable
fun <T> CoverFlow(
    items: List<T>,
    itemKey: (T) -> Any,
    modifier: Modifier = Modifier,
    state: CoverFlowState = rememberCoverFlowState(),
    maxItemSize: Dp = 300.dp,
    rotationDegrees: Float = 50f,
    renderWindow: Int = 9,
    reflectionColor: Color? = Color.Black,
    hapticTicks: Boolean = true,
    onActiveItemClick: (index: Int) -> Unit = {},
    itemContent: @Composable (item: T, index: Int) -> Unit,
) {
    if (state.itemCount != items.size) state.itemCount = items.size
    if (items.isEmpty()) return

    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val density = LocalDensity.current
    val currentOnActiveClick by rememberUpdatedState(onActiveItemClick)

    // Keep the position valid when the list shrinks (rescan, deleted files…).
    LaunchedEffect(items.size) {
        if (state.position.value > items.lastIndex) state.position.snapTo(items.lastIndex.toFloat())
    }

    // A light detent tick each time a new item reaches the centre.
    if (hapticTicks) {
        LaunchedEffect(state, view) {
            snapshotFlow { state.currentIndex }
                .distinctUntilChanged()
                .drop(1)
                .collect { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val reflectionFraction = if (reflectionColor != null) 0.38f else 0f
        // Fit the item to the width (78%, as in the original) and leave room for its reflection.
        val itemSize = min(
            min(maxItemSize, maxWidth * 0.62f),
            maxHeight / (1f + reflectionFraction) * 0.92f
        )
        val itemPx = with(density) { itemSize.toPx() }
        val centerGapPx = itemPx * 0.625f   // 250 / 400 in the original
        val stackSpacingPx = itemPx * 0.25f // 100 / 400 in the original

        val draggableState = rememberDraggableState { delta ->
            scope.launch {
                val next = state.position.value - delta / (centerGapPx * 0.8f)
                state.position.snapTo(next.coerceIn(-0.45f, items.lastIndex + 0.45f))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        // Project the fling a little way ahead, then settle on the nearest item.
                        val projected = state.position.value - velocity / centerGapPx * 0.3f
                        val target = projected.roundToInt().coerceIn(0, items.lastIndex)
                        scope.launch {
                            state.position.animateTo(target.toFloat(), CoverFlowState.SettleSpring)
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            val centre by remember(state) { derivedStateOf { state.position.value.roundToInt() } }
            val first = (centre - renderWindow).coerceAtLeast(0)
            val last = (centre + renderWindow).coerceAtMost(items.lastIndex)

            for (index in first..last) {
                val item = items[index]
                key(itemKey(item)) {
                    CoverFlowCard(
                        index = index,
                        state = state,
                        itemSize = itemSize,
                        centerGapPx = centerGapPx,
                        stackSpacingPx = stackSpacingPx,
                        rotationDegrees = rotationDegrees,
                        reflectionColor = reflectionColor,
                        reflectionFraction = reflectionFraction,
                        onClick = {
                            if (index == state.currentIndex && !state.isMoving) {
                                currentOnActiveClick(index)
                            } else {
                                scope.launch { state.animateToIndex(index) }
                            }
                        },
                        content = { itemContent(item, index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverFlowCard(
    index: Int,
    state: CoverFlowState,
    itemSize: Dp,
    centerGapPx: Float,
    stackSpacingPx: Float,
    rotationDegrees: Float,
    reflectionColor: Color?,
    reflectionFraction: Float,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    // Z-order only needs to change a few times per item, so it is quantised; everything else
    // reads the position inside graphicsLayer, so scrolling redraws instead of recomposing.
    val zStep by remember(state, index) {
        derivedStateOf { (abs(index - state.position.value) * 4f).roundToInt() }
    }
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .zIndex(1000f - zStep)
            .width(itemSize)
            .graphicsLayer {
                val pos = index - state.position.value
                val absPos = abs(pos)

                translationX = if (absPos < 1f) {
                    pos * centerGapPx
                } else if (pos < 0f) {
                    -centerGapPx - (absPos - 1f) * stackSpacingPx
                } else {
                    centerGapPx + (absPos - 1f) * stackSpacingPx
                }

                rotationY = when {
                    absPos < 0.5f -> -pos * (rotationDegrees * 2f)
                    pos < 0f -> rotationDegrees
                    else -> -rotationDegrees
                }

                // CSS translateZ under perspective(1000px), done as a scale.
                val z = if (absPos > 0.5f) -200f else absPos * -400f
                val depthScale = 1000f / (1000f - z)
                scaleX = depthScale
                scaleY = depthScale
                cameraDistance = 14f * density // GraphicsLayerScope.density
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .size(itemSize)
                .clip(RectangleShape)
        ) {
            content()
            // Dim items as they leave the centre (the original steps brightness 1 → 0.5).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (abs(index - state.position.value) * 1.2f).coerceIn(0f, 0.55f)
                    }
                    .background(Color.Black)
            )
        }

        if (reflectionColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemSize * reflectionFraction)
                    .clip(RectangleShape)
            ) {
                // Mirror of the top of the cover, pinned to the bottom edge of the card.
                Box(
                    modifier = Modifier
                        .wrapContentSize(Alignment.TopCenter, unbounded = true)
                        .size(itemSize)
                        .graphicsLayer {
                            scaleY = -1f
                            alpha = 0.32f
                        }
                ) { content() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to reflectionColor.copy(alpha = 0.35f),
                                0.65f to reflectionColor,
                                1f to reflectionColor
                            )
                        )
                )
            }
        }
    }
}

/**
 * Keeps the flow on the playing item: snaps to it the first time it's found, then glides
 * whenever it changes. [targetIndex] is -1 when nothing in this flow is playing. A drag
 * simply takes over; the next song change brings the flow back.
 */
@Composable
fun FollowPlayingEffect(state: CoverFlowState, targetIndex: Int, enabled: Boolean = true) {
    var placed by remember(state) { mutableStateOf(false) }
    LaunchedEffect(state, targetIndex, enabled) {
        if (!enabled || targetIndex < 0) return@LaunchedEffect
        if (!placed) {
            state.snapToIndex(targetIndex)
            placed = true
        } else if (targetIndex != state.currentIndex) {
            state.animateToIndex(targetIndex)
        }
    }
}
