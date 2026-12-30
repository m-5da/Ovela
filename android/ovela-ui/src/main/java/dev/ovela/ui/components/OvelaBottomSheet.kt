package dev.ovela.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.ovela.ui.backdrop.LocalOvelaBackdropAnchor
import dev.ovela.ui.backdrop.LocalOvelaBackdropSource
import dev.ovela.ui.backdrop.OvelaBackdropSource
import dev.ovela.ui.backdrop.OvelaGlassBackground
import dev.ovela.ui.backdrop.extendBottom
import dev.ovela.ui.theme.OvelaTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class OvelaSheetEntry(
    val id: Long,
    initialContent: @Composable () -> Unit
) {
    var content by mutableStateOf(initialContent)
}

class OvelaSheetHostState {
    private var nextId = 1L
    internal val entries = mutableStateListOf<OvelaSheetEntry>()

    fun createEntry(content: @Composable () -> Unit): OvelaSheetEntry =
        OvelaSheetEntry(id = nextId++, initialContent = content)

    fun addEntry(entry: OvelaSheetEntry) {
        if (!entries.contains(entry)) {
            entries.add(entry)
        }
    }

    fun removeEntry(entry: OvelaSheetEntry) {
        entries.remove(entry)
    }
}

val LocalOvelaSheetHost = staticCompositionLocalOf<OvelaSheetHostState?> { null }
val LocalOvelaSheetHideTitle = staticCompositionLocalOf { false }

@Composable
fun OvelaSheetHost(
    state: OvelaSheetHostState,
    modifier: Modifier = Modifier
) {
    if (state.entries.isEmpty()) return
    Box(modifier = modifier.fillMaxSize()) {
        state.entries.forEach { entry ->
            key(entry.id) {
                entry.content()
            }
        }
    }
}

/**
 * Hides the sheet title immediately when [LocalOvelaSheetHideTitle] becomes true
 * (e.g. IME opens in landscape), and reveals it smoothly with parallax, alpha,
 * and blur-clearing motion when vertical space returns.
 */
@Composable
fun OvelaSheetTitleVisibility(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val hideTitle = LocalOvelaSheetHideTitle.current
    val collapseFraction = remember { Animatable(if (hideTitle) 1f else 0f) }

    LaunchedEffect(hideTitle) {
        if (hideTitle) {
            collapseFraction.snapTo(1f)
        } else {
            collapseFraction.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )
        }
    }

    val effectiveFraction = if (hideTitle) 1f else collapseFraction.value
    if (effectiveFraction >= 0.999f) return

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
                val fraction = if (hideTitle) 1f else collapseFraction.value
                val collapsePx = placeable.height * fraction
                val currentHeight = (placeable.height - collapsePx)
                    .roundToInt()
                    .coerceAtLeast(0)
                layout(placeable.width, currentHeight) {
                    placeable.placeRelative(0, (-collapsePx * 0.65f).roundToInt())
                }
            }
            .graphicsLayer {
                val fraction = if (hideTitle) 1f else collapseFraction.value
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

@Composable
fun OvelaBottomSheet(
    onDismissRequest: () -> Unit,
    backdropSource: OvelaBackdropSource = LocalOvelaBackdropSource.current,
    fillHeightFraction: Float? = null,
    minHeight: Dp = Dp.Unspecified,
    maxHeightFraction: Float = 0.82f,
    contentHorizontalPadding: Dp = 24.dp,
    onEntered: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val host = LocalOvelaSheetHost.current
    val currentBackdrop by rememberUpdatedState(backdropSource)
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val currentOnEntered by rememberUpdatedState(onEntered)
    val currentContent by rememberUpdatedState(content)

    val overlayContent: @Composable () -> Unit = {
        OvelaBottomSheetOverlay(
            backdropSource = currentBackdrop,
            onDismissRequest = { currentOnDismiss() },
            fillHeightFraction = fillHeightFraction,
            minHeight = minHeight,
            maxHeightFraction = maxHeightFraction,
            contentHorizontalPadding = contentHorizontalPadding,
            onEntered = { currentOnEntered?.invoke() },
            content = { currentContent() }
        )
    }

    if (host != null) {
        val entry = remember(host) { host.createEntry(overlayContent) }
        SideEffect {
            entry.content = overlayContent
        }
        DisposableEffect(host, entry) {
            host.addEntry(entry)
            onDispose {
                host.removeEntry(entry)
            }
        }
    } else {
        overlayContent()
    }
}

@Composable
private fun OvelaBottomSheetOverlay(
    backdropSource: OvelaBackdropSource,
    onDismissRequest: () -> Unit,
    fillHeightFraction: Float?,
    minHeight: Dp,
    maxHeightFraction: Float,
    contentHorizontalPadding: Dp,
    onEntered: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = OvelaTheme.colors
    val motion = OvelaTheme.motion
    val sheetShape = OvelaTheme.shapes.sheet
    val bottomExtend = 56.dp
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp &&
        configuration.screenWidthDp >= 560

    val safeTopDp = with(density) { WindowInsets.safeDrawing.getTop(density).toDp() }
    val topSafePadding = maxOf(safeTopDp, if (isLandscape) 12.dp else 0.dp) + 8.dp
    val fullWindowHeightDp = LocalOvelaBackdropAnchor.current?.sizePx?.height
        ?.takeIf { it > 0 }
        ?.let { with(density) { it.toDp() } }
        ?: configuration.screenHeightDp.dp
    val safeAvailableHeight = (fullWindowHeightDp - topSafePadding).coerceAtLeast(240.dp)
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }

    val sheetHeightModifier = if (fillHeightFraction != null) {
        val baseTargetHeight = (fullWindowHeightDp * fillHeightFraction).coerceAtMost(safeAvailableHeight)
        val targetHeight = if (imeBottomDp > 0.dp) {
            (baseTargetHeight + imeBottomDp).coerceAtMost(safeAvailableHeight)
        } else {
            baseTargetHeight
        }
        Modifier.height(targetHeight)
    } else {
        val baseMaxHeight = (fullWindowHeightDp * maxHeightFraction).coerceAtMost(safeAvailableHeight)
        val maxHeight = if (imeBottomDp > 0.dp) {
            (baseMaxHeight + imeBottomDp).coerceAtMost(safeAvailableHeight)
        } else {
            baseMaxHeight
        }
        val effectiveMinHeight = if (minHeight != Dp.Unspecified) {
            minHeight.coerceAtMost(maxHeight)
        } else {
            Dp.Unspecified
        }
        Modifier
            .wrapContentHeight()
            .heightIn(min = effectiveMinHeight, max = maxHeight)
    }

    val revealProgress = remember { Animatable(0f) }
    val handleDragY = remember { Animatable(0f) }
    val sheetHeightHolder = remember { intArrayOf(0) }
    var isDismissing by remember { mutableStateOf(false) }
    var hasNotifiedEntered by remember { mutableStateOf(false) }
    val bottomExtendPx = with(density) { bottomExtend.toPx() }
    val minDismissPx = with(density) { 56.dp.toPx() }
    val maxDismissPx = with(density) { 110.dp.toPx() }

    LaunchedEffect(Unit) {
        try {
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = motion.sheetSpring(visibilityThreshold = 0.0005f)
            )
            if (!isDismissing && !hasNotifiedEntered) {
                hasNotifiedEntered = true
                onEntered()
            }
        } finally {
            if (!isDismissing && !hasNotifiedEntered && revealProgress.value >= 0.999f) {
                hasNotifiedEntered = true
                onEntered()
            }
        }
    }

    val requestAnimatedDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                try {
                    val totalTravel = (sheetHeightHolder[0].toFloat() + bottomExtendPx).coerceAtLeast(1f)
                    val currentDrag = handleDragY.value.coerceAtLeast(0f)
                    if (currentDrag > 0f) {
                        val remainingFraction = (1f - currentDrag / totalTravel).coerceIn(0f, 1f)
                        revealProgress.snapTo(remainingFraction)
                        handleDragY.snapTo(0f)
                    }
                    revealProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = motion.dismissDurationMs, easing = FastOutSlowInEasing)
                    )
                } finally {
                    onDismissRequest()
                }
            }
        }
    }

    BackHandler(enabled = !isDismissing) {
        requestAnimatedDismiss()
    }

    val visibleBodyHeightDp = (safeAvailableHeight - imeBottomDp - 40.dp).coerceAtLeast(0.dp)
    val hideSheetTitle = isLandscape && (imeBottomDp > 0.dp || visibleBodyHeightDp < 300.dp)

    Box(modifier = Modifier.fillMaxSize()) {
        // Dimmed scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val totalTravel = (sheetHeightHolder[0].toFloat() + bottomExtendPx).coerceAtLeast(1f)
                    val dragFraction = (1f - handleDragY.value.coerceAtLeast(0f) / totalTravel).coerceIn(0f, 1f)
                    alpha = (revealProgress.value.coerceIn(0f, 1f) * dragFraction)
                }
                .background(colors.scrim)
                .pointerInput(Unit) {
                    detectTapGestures { requestAnimatedDismiss() }
                }
                .draggable(
                    state = rememberDraggableState {},
                    orientation = Orientation.Vertical
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(top = topSafePadding),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val h = placeable.height
                        if (h > 0) {
                            sheetHeightHolder[0] = h
                        }
                        val totalTravel = h + bottomExtendPx
                        val slideY = ((1f - revealProgress.value) * totalTravel).roundToInt()
                        val dragY = handleDragY.value.roundToInt().coerceAtLeast(0)
                        layout(placeable.width, h) {
                            placeable.place(0, (slideY + dragY).coerceAtLeast(0))
                        }
                    }
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .then(sheetHeightModifier)
                    .extendBottom(bottomExtend)
                    .clip(sheetShape)
                    .border(OvelaTheme.glass.borderWidth, colors.borderSubtle, sheetShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                val sheetOverlay = remember {
                    Color.White.copy(alpha = 0.04f).compositeOver(Color.Black.copy(alpha = 0.70f))
                }
                OvelaGlassBackground(
                    source = backdropSource,
                    overlayColor = sheetOverlay,
                    modifier = Modifier.matchParentSize()
                )

                val rootColumnModifier = if (fillHeightFraction != null) {
                    Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomExtend)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(bottom = bottomExtend)
                }

                Column(modifier = rootColumnModifier) {
                    // Exclusive vertical drag handle zone
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .pointerInput(isDismissing) {
                                if (isDismissing) return@pointerInput
                                val velocityTracker = VelocityTracker()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    velocityTracker.resetTracking()
                                    var dragAccumY = handleDragY.value.coerceAtLeast(0f)
                                    var velocityBaseY = dragAccumY
                                    velocityTracker.addPosition(down.uptimeMillis, Offset(0f, velocityBaseY))

                                    val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                                        change.consume()
                                        val isEntering = revealProgress.isRunning || revealProgress.value < 0.999f
                                        if (isEntering) {
                                            val totalTravel = sheetHeightHolder[0].toFloat() + bottomExtendPx
                                            val currentSlideY = ((1f - revealProgress.value) * totalTravel).coerceAtLeast(0f)
                                            velocityBaseY = (dragAccumY + currentSlideY).coerceAtLeast(0f)
                                            velocityTracker.resetTracking()
                                            velocityTracker.addPosition(down.uptimeMillis, Offset(0f, velocityBaseY))
                                            dragAccumY = (velocityBaseY + overSlop).coerceAtLeast(0f)
                                        } else {
                                            dragAccumY = (dragAccumY + overSlop).coerceAtLeast(0f)
                                        }
                                        velocityTracker.addPosition(change.uptimeMillis, Offset(0f, dragAccumY))
                                        val targetY = dragAccumY
                                        coroutineScope.launch {
                                            if (isEntering) {
                                                revealProgress.snapTo(1f)
                                                if (!isDismissing && !hasNotifiedEntered) {
                                                    hasNotifiedEntered = true
                                                    onEntered()
                                                }
                                            }
                                            handleDragY.snapTo(targetY)
                                        }
                                    }

                                    if (drag != null) {
                                        val completed = verticalDrag(drag.id) { change ->
                                            val dragAmount = change.positionChange().y
                                            change.consume()
                                            dragAccumY = (dragAccumY + dragAmount).coerceAtLeast(0f)
                                            velocityTracker.addPosition(change.uptimeMillis, Offset(0f, dragAccumY))
                                            val targetY = dragAccumY
                                            coroutineScope.launch {
                                                handleDragY.snapTo(targetY)
                                            }
                                        }

                                        if (completed) {
                                            val velocityY = velocityTracker.calculateVelocity().y
                                            val currentHeight = sheetHeightHolder[0]
                                            val thresholdPx = if (currentHeight > 0) {
                                                (currentHeight * 0.25f).coerceIn(minDismissPx, maxDismissPx)
                                            } else {
                                                maxDismissPx
                                            }
                                            if (dragAccumY > thresholdPx || velocityY > 750f) {
                                                requestAnimatedDismiss()
                                            } else {
                                                coroutineScope.launch {
                                                    handleDragY.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = motion.sheetSpring()
                                                    )
                                                }
                                            }
                                        } else {
                                            coroutineScope.launch {
                                                handleDragY.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = motion.sheetSpring()
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.textPrimary.copy(alpha = 0.4f))
                        )
                    }

                    val bodyModifier = (if (fillHeightFraction != null) {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    })
                        .windowInsetsPadding(
                            WindowInsets.navigationBars
                                .union(WindowInsets.ime)
                                .only(WindowInsetsSides.Bottom)
                        )
                        .padding(horizontal = contentHorizontalPadding)

                    CompositionLocalProvider(LocalOvelaSheetHideTitle provides hideSheetTitle) {
                        Column(
                            modifier = bodyModifier,
                            content = content
                        )
                    }
                }
            }
        }
    }
}
