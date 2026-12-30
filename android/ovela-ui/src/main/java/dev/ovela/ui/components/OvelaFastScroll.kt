package dev.ovela.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.ovela.ui.theme.OvelaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class OvelaFastScrollSide { LEFT, RIGHT }

object OvelaFastScrollHelper {
    private val CHOSEONG = charArrayOf(
        'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ',
        'ㅅ', 'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    )

    fun sectionLabelFor(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return "#"
        val first = trimmed[0]
        return when {
            first in '\uAC00'..'\uD7A3' -> {
                val idx = (first.code - 0xAC00) / (21 * 28)
                val ch = CHOSEONG.getOrElse(idx) { 'ㄱ' }
                when (ch) {
                    'ㄲ' -> "ㄱ"
                    'ㄸ' -> "ㄷ"
                    'ㅃ' -> "ㅂ"
                    'ㅆ' -> "ㅅ"
                    'ㅉ' -> "ㅈ"
                    else -> ch.toString()
                }
            }
            first in 'a'..'z' || first in 'A'..'Z' -> first.uppercaseChar().toString()
            first.isDigit() -> "#"
            else -> first.toString()
        }
    }
}

@Composable
fun OvelaFastScrollOverlay(
    listState: LazyListState,
    itemCount: Int,
    sectionLabelProvider: (Int) -> String,
    bottomPadding: Dp = 96.dp,
    enableLeftEdge: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (itemCount < 15) return

    val colors = OvelaTheme.colors
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val currentItemCount by rememberUpdatedState(itemCount)
    val currentSectionLabelProvider by rememberUpdatedState(sectionLabelProvider)

    var isDragging by remember { mutableStateOf(false) }
    var activeSide by remember { mutableStateOf(OvelaFastScrollSide.RIGHT) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var lastSectionLabel by remember { mutableStateOf<String?>(null) }

    var showScrollThumb by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            showScrollThumb = true
        } else {
            delay(800L)
            showScrollThumb = false
        }
    }

    val scrollFraction by remember(listState, itemCount) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            val maxFirstIndex = (itemCount - visibleItems.size).coerceAtLeast(1)
            val firstVisible = visibleItems.firstOrNull()
            val itemProgress = if (firstVisible != null && firstVisible.size > 0) {
                listState.firstVisibleItemScrollOffset.toFloat() / firstVisible.size.toFloat()
            } else {
                0f
            }
            ((listState.firstVisibleItemIndex + itemProgress) / maxFirstIndex.toFloat())
                .coerceIn(0f, 1f)
        }
    }

    val thumbAlpha by animateFloatAsState(
        targetValue = when {
            isDragging -> 1f
            showScrollThumb -> 0.55f
            else -> 0f
        },
        animationSpec = tween(durationMillis = if (isDragging || showScrollThumb) 120 else 280),
        label = "ovela_fast_scroll_thumb_alpha"
    )

    val bubbleAlpha by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = tween(durationMillis = if (isDragging) 120 else 280),
        label = "ovela_fast_scroll_bubble_alpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 8.dp, bottom = bottomPadding)
    ) {
        val trackHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val currentTrackHeightPx by rememberUpdatedState(trackHeightPx)
        val thumbHeightPx = with(density) { 44.dp.toPx() }
        val bubbleSizePx = with(density) { 54.dp.toPx() }

        fun handleDragAtY(yPx: Float, side: OvelaFastScrollSide, isDragStart: Boolean = false) {
            val count = currentItemCount
            if (count <= 0) return
            activeSide = side
            val frac = (yPx / currentTrackHeightPx).coerceIn(0f, 1f)
            dragFraction = frac
            val target = (frac * (count - 1)).roundToInt().coerceIn(0, count - 1)
            if (target != activeIndex || isDragStart) {
                activeIndex = target
                val newLabel = currentSectionLabelProvider(target)
                if (isDragStart) {
                    lastSectionLabel = newLabel
                } else if (lastSectionLabel != null && newLabel != lastSectionLabel) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    lastSectionLabel = newLabel
                }
                coroutineScope.launch {
                    listState.scrollToItem(target)
                }
            }
        }

        if (enableLeftEdge) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(26.dp)
                    .pointerInput(listState) {
                        try {
                            detectVerticalDragGestures(
                                onDragStart = { offset ->
                                    isDragging = true
                                    handleDragAtY(offset.y, OvelaFastScrollSide.LEFT, isDragStart = true)
                                },
                                onDragEnd = {
                                    isDragging = false
                                    lastSectionLabel = null
                                },
                                onDragCancel = {
                                    isDragging = false
                                    lastSectionLabel = null
                                },
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    handleDragAtY(change.position.y, OvelaFastScrollSide.LEFT)
                                }
                            )
                        } finally {
                            isDragging = false
                            lastSectionLabel = null
                        }
                    }
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(26.dp)
                .pointerInput(listState) {
                    try {
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                handleDragAtY(offset.y, OvelaFastScrollSide.RIGHT, isDragStart = true)
                            },
                            onDragEnd = {
                                isDragging = false
                                lastSectionLabel = null
                            },
                            onDragCancel = {
                                isDragging = false
                                lastSectionLabel = null
                            },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                handleDragAtY(change.position.y, OvelaFastScrollSide.RIGHT)
                            }
                        )
                    } finally {
                        isDragging = false
                        lastSectionLabel = null
                    }
                }
        )

        val effectiveSide = if (isDragging || bubbleAlpha > 0.01f) activeSide else OvelaFastScrollSide.RIGHT
        val effectiveFraction = if (isDragging || bubbleAlpha > 0.01f) dragFraction else scrollFraction

        if (thumbAlpha > 0.01f) {
            val thumbY = (effectiveFraction * (trackHeightPx - thumbHeightPx))
                .roundToInt()
                .coerceAtLeast(0)

            Box(
                modifier = Modifier
                    .align(if (effectiveSide == OvelaFastScrollSide.RIGHT) Alignment.TopEnd else Alignment.TopStart)
                    .padding(horizontal = 6.dp)
                    .offset { IntOffset(0, thumbY) }
                    .width(if (isDragging) 4.dp else 3.dp)
                    .height(44.dp)
                    .graphicsLayer { alpha = thumbAlpha }
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.textPrimary.copy(alpha = 0.85f))
            )
        }

        if (bubbleAlpha > 0.01f) {
            val bubbleY = (dragFraction * (trackHeightPx - bubbleSizePx))
                .roundToInt()
                .coerceAtLeast(0)
            val label = sectionLabelProvider(activeIndex.coerceIn(0, itemCount - 1))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(if (activeSide == OvelaFastScrollSide.RIGHT) Alignment.TopEnd else Alignment.TopStart)
                    .padding(horizontal = 24.dp)
                    .offset { IntOffset(0, bubbleY) }
                    .size(54.dp)
                    .graphicsLayer { alpha = bubbleAlpha }
                    .clip(CircleShape)
                    .background(colors.elevated.copy(alpha = 0.86f))
                    .border(0.8.dp, colors.borderRegular, CircleShape)
            ) {
                Text(
                    text = label,
                    color = colors.textPrimary,
                    fontSize = if (label.length <= 2) 20.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
