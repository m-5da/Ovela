package dev.ovela.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Stable
class OvelaCollapsibleHeaderState(
    private val scope: CoroutineScope
) {
    var headerHeightPx by mutableFloatStateOf(0f)
    var collapseOffsetPx by mutableFloatStateOf(0f)

    internal var isScrollAtTopProvider: () -> Boolean = { false }

    private var snapJob: Job? = null
    private var animatingTargetPx: Float? = null
    private var animationGeneration: Long = 0L

    val collapseFraction: Float
        get() = if (headerHeightPx > 0f) {
            (collapseOffsetPx / headerHeightPx).coerceIn(0f, 1f)
        } else {
            0f
        }

    private fun cancelAnimation() {
        animationGeneration++
        snapJob?.cancel()
        snapJob = null
        animatingTargetPx = null
    }

    fun reset() {
        cancelAnimation()
        collapseOffsetPx = 0f
    }

    fun animateExpand() {
        animateTo(0f)
    }

    fun animateSettle() {
        if (headerHeightPx <= 0f) return
        val target = if (collapseFraction < 0.5f) 0f else headerHeightPx
        animateTo(target)
    }

    private fun animateTo(targetPx: Float) {
        val maxOffset = headerHeightPx.coerceAtLeast(0f)
        val clamped = targetPx.coerceIn(0f, maxOffset)
        if (abs(collapseOffsetPx - clamped) < 0.5f) {
            cancelAnimation()
            collapseOffsetPx = clamped
            return
        }
        if (snapJob?.isActive == true && animatingTargetPx == clamped) {
            return
        }
        val gen = ++animationGeneration
        snapJob?.cancel()
        animatingTargetPx = clamped
        snapJob = scope.launch {
            try {
                animate(
                    initialValue = collapseOffsetPx,
                    targetValue = clamped,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { value, _ ->
                    if (animationGeneration == gen) {
                        collapseOffsetPx = value.coerceIn(0f, headerHeightPx.coerceAtLeast(0f))
                    }
                }
            } finally {
                if (animationGeneration == gen) {
                    snapJob = null
                    animatingTargetPx = null
                }
            }
        }
    }

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val delta = available.y
            if (source == NestedScrollSource.UserInput && delta != 0f) {
                cancelAnimation()
            }
            if (delta < 0f && headerHeightPx > 0f && collapseOffsetPx < headerHeightPx) {
                cancelAnimation()
                val prev = collapseOffsetPx
                val next = (prev - delta).coerceIn(0f, headerHeightPx)
                collapseOffsetPx = next
                return Offset(0f, prev - next)
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            val delta = available.y
            if (delta > 0f && headerHeightPx > 0f && collapseOffsetPx > 0f) {
                cancelAnimation()
                val prev = collapseOffsetPx
                val next = (prev - delta).coerceIn(0f, headerHeightPx)
                collapseOffsetPx = next
                return Offset(0f, prev - next)
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            if (headerHeightPx <= 0f) return Velocity.Zero
            val shouldExpand = isScrollAtTopProvider() || available.y > 0f
            if (shouldExpand && collapseOffsetPx > 0f) {
                animateExpand()
                return if (available.y > 0f) Velocity(0f, available.y) else Velocity.Zero
            }
            if (collapseOffsetPx > 0f && collapseOffsetPx < headerHeightPx) {
                animateSettle()
            }
            return Velocity.Zero
        }
    }
}

@Composable
fun rememberOvelaCollapsibleHeaderState(): OvelaCollapsibleHeaderState {
    val scope = rememberCoroutineScope()
    return remember(scope) { OvelaCollapsibleHeaderState(scope) }
}

@Composable
fun SyncOvelaCollapsibleHeaderWithScroll(
    headerState: OvelaCollapsibleHeaderState?,
    listState: LazyListState
) {
    if (headerState == null) return
    val isAtTop by remember(listState) {
        derivedStateOf { !listState.canScrollBackward }
    }
    val isScrollInProgress by remember(listState) {
        derivedStateOf { listState.isScrollInProgress }
    }

    DisposableEffect(headerState, listState) {
        val provider: () -> Boolean = { !listState.canScrollBackward }
        headerState.isScrollAtTopProvider = provider
        onDispose {
            if (headerState.isScrollAtTopProvider === provider) {
                headerState.isScrollAtTopProvider = { false }
            }
        }
    }

    LaunchedEffect(headerState, isAtTop, isScrollInProgress) {
        if (isAtTop && !isScrollInProgress && headerState.collapseOffsetPx > 0f) {
            headerState.animateExpand()
        }
    }
}

@Composable
fun SyncOvelaCollapsibleHeaderWithScroll(
    headerState: OvelaCollapsibleHeaderState?,
    gridState: LazyGridState
) {
    if (headerState == null) return
    val isAtTop by remember(gridState) {
        derivedStateOf { !gridState.canScrollBackward }
    }
    val isScrollInProgress by remember(gridState) {
        derivedStateOf { gridState.isScrollInProgress }
    }

    DisposableEffect(headerState, gridState) {
        val provider: () -> Boolean = { !gridState.canScrollBackward }
        headerState.isScrollAtTopProvider = provider
        onDispose {
            if (headerState.isScrollAtTopProvider === provider) {
                headerState.isScrollAtTopProvider = { false }
            }
        }
    }

    LaunchedEffect(headerState, isAtTop, isScrollInProgress) {
        if (isAtTop && !isScrollInProgress && headerState.collapseOffsetPx > 0f) {
            headerState.animateExpand()
        }
    }
}

@Composable
fun SyncOvelaCollapsibleHeaderWithScroll(
    headerState: OvelaCollapsibleHeaderState?,
    scrollState: ScrollState
) {
    if (headerState == null) return
    val isAtTop by remember(scrollState) {
        derivedStateOf { scrollState.value == 0 }
    }
    val isScrollInProgress by remember(scrollState) {
        derivedStateOf { scrollState.isScrollInProgress }
    }

    DisposableEffect(headerState, scrollState) {
        val provider: () -> Boolean = { scrollState.value == 0 }
        headerState.isScrollAtTopProvider = provider
        onDispose {
            if (headerState.isScrollAtTopProvider === provider) {
                headerState.isScrollAtTopProvider = { false }
            }
        }
    }

    LaunchedEffect(headerState, isAtTop, isScrollInProgress) {
        if (isAtTop && !isScrollInProgress && headerState.collapseOffsetPx > 0f) {
            headerState.animateExpand()
        }
    }
}

/**
 * Collapses vertically with scroll, progressively fading and blurring as the user scrolls down.
 */
@Composable
fun OvelaCollapsibleHeader(
    state: OvelaCollapsibleHeaderState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val blurCache = remember {
        object {
            var lastStep: Int = -1
            var lastDensity: Float = -1f
            var effect: BlurEffect? = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val fullHeight = placeable.height.toFloat()
                if (fullHeight > 0f && state.headerHeightPx != fullHeight) {
                    state.headerHeightPx = fullHeight
                    if (state.collapseOffsetPx > fullHeight) {
                        state.collapseOffsetPx = fullHeight
                    }
                }
                val currentHeight = (placeable.height - state.collapseOffsetPx)
                    .roundToInt()
                    .coerceAtLeast(0)
                layout(placeable.width, currentHeight) {
                    placeable.placeRelative(0, (-state.collapseOffsetPx * 0.65f).roundToInt())
                }
            }
            .graphicsLayer {
                val fraction = state.collapseFraction
                val alphaValue = (1f - fraction * 1.15f).coerceIn(0f, 1f)
                alpha = alphaValue

                if (fraction <= 0.01f || alphaValue <= 0.01f) {
                    renderEffect = null
                } else {
                    val step = (fraction * 12f * 2f).roundToInt()
                    if (step <= 0) {
                        renderEffect = null
                    } else {
                        if (blurCache.lastStep != step || blurCache.lastDensity != density) {
                            val radiusPx = (step * 0.5f).dp.toPx()
                            blurCache.lastStep = step
                            blurCache.lastDensity = density
                            blurCache.effect = if (radiusPx > 0f) {
                                BlurEffect(
                                    radiusX = radiusPx,
                                    radiusY = radiusPx,
                                    edgeTreatment = TileMode.Clamp
                                )
                            } else {
                                null
                            }
                        }
                        renderEffect = blurCache.effect
                    }
                }
            }
    ) {
        content()
    }
}
