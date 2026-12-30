package dev.ovela.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.max

private const val STABLE_FADE_LAYER_STEP_PX = 256

/** Same curve as the default `fadeIn()` / `fadeOut()` used by `sharedBounds`. */
@Composable
fun AnimatedVisibilityScope.rememberOvelaStableFadeAlpha(label: String): State<Float> =
    transition.animateFloat(
        transitionSpec = { spring(stiffness = Spring.StiffnessMediumLow) },
        label = label
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }

/**
 * Applies [alpha] through a graphics layer whose size only grows in 256px steps,
 * avoiding per-frame offscreen render target allocations during animated bounds transitions.
 */
@Composable
fun Modifier.ovelaFadeThroughStableLayer(
    startAtWindowSize: Boolean,
    alpha: () -> Float
): Modifier {
    val layer = rememberGraphicsLayer()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val minSize = if (startAtWindowSize) {
        with(density) {
            IntSize(
                configuration.screenWidthDp.dp.roundToPx(),
                configuration.screenHeightDp.dp.roundToPx()
            )
        }
    } else {
        IntSize.Zero
    }
    val layerSize = remember { IntArray(2) }
    return drawWithContent {
        val currentAlpha = alpha()
        if (currentAlpha >= 1f) {
            drawContent()
            return@drawWithContent
        }
        layerSize[0] = roundUpToStep(
            max(max(layerSize[0], minSize.width), ceil(size.width).toInt())
        )
        layerSize[1] = roundUpToStep(
            max(max(layerSize[1], minSize.height), ceil(size.height).toInt())
        )
        layer.record(size = IntSize(layerSize[0], layerSize[1])) {
            this@drawWithContent.drawContent()
        }
        layer.alpha = currentAlpha
        drawLayer(layer)
    }
}

private fun roundUpToStep(px: Int): Int =
    ((px + STABLE_FADE_LAYER_STEP_PX - 1) / STABLE_FADE_LAYER_STEP_PX) * STABLE_FADE_LAYER_STEP_PX
