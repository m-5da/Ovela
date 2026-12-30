package dev.ovela.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.ovela.ui.theme.OvelaTheme
import kotlin.math.roundToInt

/**
 * Pass 1 (Horizontal): 11-tap 1D variable-radius Gaussian blur along X.
 * Paired with Pass 2 via RenderEffect.createChainEffect, this delivers a smooth
 * 121-tap 2D optical Gaussian blur at nearly half the GPU texture cost.
 */
private const val HORIZONTAL_PROGRESSIVE_BLUR_AGSL = """
uniform shader content;
uniform float fadeHeight;
uniform float maxBlurPx;
uniform float intensity;

half4 main(float2 coord) {
    float band = fadeHeight + maxBlurPx;
    if (intensity <= 0.001 || fadeHeight <= 1.0 || coord.y >= band) {
        return content.eval(coord);
    }

    float t = clamp(coord.y / fadeHeight, 0.0, 1.0);
    float r = maxBlurPx * pow(1.0 - t, 1.35) * intensity;
    if (r <= 0.3) {
        return content.eval(coord);
    }

    float stepPx = r / 5.0;
    half4 acc = content.eval(coord) * 0.21;
    float wSum = 0.21;

    for (int i = 1; i <= 5; i++) {
        float fi = float(i);
        float w = exp(-(fi * fi) / 9.5) * 0.21;
        float dx = fi * stepPx;
        acc += (content.eval(coord + float2(dx, 0.0)) + content.eval(coord - float2(dx, 0.0))) * w;
        wSum += 2.0 * w;
    }
    return acc / wSum;
}
"""

/**
 * Pass 2 (Vertical + Alpha Dissolve): 11-tap 1D variable-radius Gaussian blur along Y
 * followed by a smooth cubic alpha fade to 0 right before the top safe-area boundary.
 */
private const val VERTICAL_PROGRESSIVE_BLUR_FADE_AGSL = """
uniform shader content;
uniform float fadeHeight;
uniform float maxBlurPx;
uniform float intensity;

half4 main(float2 coord) {
    if (intensity <= 0.001 || fadeHeight <= 1.0 || coord.y >= fadeHeight) {
        return content.eval(coord);
    }

    float t = clamp(coord.y / fadeHeight, 0.0, 1.0);
    float r = maxBlurPx * pow(1.0 - t, 1.35) * intensity;

    half4 blurred;
    if (r <= 0.3) {
        blurred = content.eval(coord);
    } else {
        float stepPx = r / 5.0;
        half4 acc = content.eval(coord) * 0.21;
        float wSum = 0.21;

        for (int i = 1; i <= 5; i++) {
            float fi = float(i);
            float w = exp(-(fi * fi) / 9.5) * 0.21;
            float dy = fi * stepPx;
            acc += (content.eval(coord + float2(0.0, dy)) + content.eval(coord - float2(0.0, dy))) * w;
            wSum += 2.0 * w;
        }
        blurred = acc / wSum;
    }

    float smoothAlpha = t * t * (3.0 - 2.0 * t);
    float finalAlpha = mix(1.0, smoothAlpha, intensity);
    return blurred * finalAlpha;
}
"""

private class CachedBlurChain {
    var lastFadePx: Int = -1
    var lastBlurPx: Int = -1
    var lastIntensityStep: Int = -1
    var effect: ComposeRenderEffect? = null
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.ovelaTopEdgeBlurFadeApi33(
    intensityProvider: () -> Float,
    fadeHeight: Dp,
    maxBlurRadius: Dp
): Modifier {
    val hShader = remember { RuntimeShader(HORIZONTAL_PROGRESSIVE_BLUR_AGSL) }
    val vShader = remember { RuntimeShader(VERTICAL_PROGRESSIVE_BLUR_FADE_AGSL) }
    val cache = remember { CachedBlurChain() }

    return this.graphicsLayer {
        val intensity = intensityProvider()
        if (intensity <= 0.01f) {
            renderEffect = null
            return@graphicsLayer
        }
        val fadePx = fadeHeight.toPx().coerceAtMost(size.height * 0.45f)
        val blurPx = maxBlurRadius.toPx()
        val fadeKey = fadePx.roundToInt()
        val blurKey = blurPx.roundToInt()
        // Quantize intensity into 32 steps so steady scrolling allocates 0 RenderEffects.
        val intensityStep = (intensity * 32f).roundToInt().coerceIn(1, 32)
        if (cache.effect == null ||
            cache.lastFadePx != fadeKey ||
            cache.lastBlurPx != blurKey ||
            cache.lastIntensityStep != intensityStep
        ) {
            val quantizedIntensity = intensityStep / 32f
            hShader.setFloatUniform("fadeHeight", fadePx)
            hShader.setFloatUniform("maxBlurPx", blurPx)
            hShader.setFloatUniform("intensity", quantizedIntensity)

            vShader.setFloatUniform("fadeHeight", fadePx)
            vShader.setFloatUniform("maxBlurPx", blurPx)
            vShader.setFloatUniform("intensity", quantizedIntensity)

            val hEffect = AndroidRenderEffect.createRuntimeShaderEffect(hShader, "content")
            val vEffect = AndroidRenderEffect.createRuntimeShaderEffect(vShader, "content")
            cache.lastFadePx = fadeKey
            cache.lastBlurPx = blurKey
            cache.lastIntensityStep = intensityStep
            cache.effect = AndroidRenderEffect
                .createChainEffect(vEffect, hEffect)
                .asComposeRenderEffect()
        }
        renderEffect = cache.effect
    }
}

@Composable
private fun Modifier.ovelaTopEdgeFadeFallback(
    intensityProvider: () -> Float,
    fadeHeight: Dp
): Modifier {
    val layerPaint = remember { Paint() }
    return this.drawWithContent {
        val intensity = intensityProvider()
        if (intensity <= 0.01f || size.width <= 0f || size.height <= 0f) {
            drawContent()
            return@drawWithContent
        }
        val fadePx = fadeHeight.toPx().coerceAtMost(size.height * 0.45f)
        val topEdgeAlpha = (1f - intensity).coerceIn(0f, 1f)
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(Offset.Zero, size), layerPaint)
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = topEdgeAlpha),
                        1.0f to Color.White
                    ),
                    startY = 0f,
                    endY = fadePx
                ),
                topLeft = Offset.Zero,
                size = size.copy(height = fadePx),
                blendMode = BlendMode.DstIn
            )
            canvas.restore()
        }
    }
}

/**
 * Progressively blurs and fades out content right before the top safe-area boundary,
 * driven directly by a continuous [intensityProvider] in `0f..1f`.
 * Reuses cached native GPU [AndroidRenderEffect] instances during steady scrolling (zero per-frame allocations).
 */
@Composable
fun Modifier.ovelaTopEdgeBlurFadeProgress(
    intensityProvider: () -> Float,
    fadeHeight: Dp = 56.dp,
    maxBlurRadius: Dp = 14.dp
): Modifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ovelaTopEdgeBlurFadeApi33(
            intensityProvider = intensityProvider,
            fadeHeight = fadeHeight,
            maxBlurRadius = maxBlurRadius
        )
    } else {
        ovelaTopEdgeFadeFallback(
            intensityProvider = intensityProvider,
            fadeHeight = fadeHeight
        )
    }
}

/**
 * Convenience overload that smoothly animates intensity from a boolean [active] provider.
 */
@Composable
fun Modifier.ovelaTopEdgeBlurFade(
    active: () -> Boolean,
    fadeHeight: Dp = 56.dp,
    maxBlurRadius: Dp = 14.dp
): Modifier {
    val isActive by remember(active) { derivedStateOf { active() } }
    val intensityState = animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "ovela_top_edge_blur_intensity"
    )
    return ovelaTopEdgeBlurFadeProgress(
        intensityProvider = { intensityState.value },
        fadeHeight = fadeHeight,
        maxBlurRadius = maxBlurRadius
    )
}

enum class OvelaTopScrollBehavior {
    /** Header blurs & collapses on scroll via [OvelaCollapsibleHeader]. */
    CollapsibleHeader,

    /** Header scrolls inline with content without collapsing separately. */
    InlineHeader
}

/**
 * Standard Ovela scrollable page scaffold:
 * - **Landscape (`width > height && width >= 560dp`)**: CLARO-style 2-column split with a
 *   `230dp` left header rail and a right scrollable content pane with top-edge blur-fade.
 * - **Portrait**: Single column supporting [OvelaTopScrollBehavior.CollapsibleHeader] and
 *   [OvelaTopScrollBehavior.InlineHeader]. In CollapsibleHeader mode, the top-edge blur-fade
 *   intensity continuously tracks `headerState.collapseFraction` (0.25..1.0) so it fades out
 *   smoothly in lockstep with the returning header instead of snapping off abruptly.
 */
@Composable
fun OvelaScrollPage(
    headerState: OvelaCollapsibleHeaderState,
    isContentScrolled: () -> Boolean,
    modifier: Modifier = Modifier,
    topScrollBehavior: OvelaTopScrollBehavior = OvelaTopScrollBehavior.CollapsibleHeader,
    enableLandscapeRail: Boolean = true,
    maxContentWidth: Dp = 880.dp,
    topBlurFadeHeight: Dp = 56.dp,
    railContent: (@Composable ColumnScope.() -> Unit)? = null,
    header: @Composable () -> Unit,
    content: @Composable BoxScope.(inlineHeader: (@Composable () -> Unit)?) -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = enableLandscapeRail &&
        configuration.screenWidthDp > configuration.screenHeightDp &&
        configuration.screenWidthDp >= 560
    val isCollapsible = topScrollBehavior == OvelaTopScrollBehavior.CollapsibleHeader

    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
        ) {
            Column(
                modifier = Modifier
                    .width(248.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(top = OvelaTheme.spacing.sm, bottom = 112.dp)
            ) {
                header()
                if (railContent != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OvelaTheme.spacing.lg),
                        content = railContent
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .ovelaTopEdgeBlurFade(
                        active = isContentScrolled,
                        fadeHeight = topBlurFadeHeight
                    ),
                content = { content(null) }
            )
        }
        return
    }

    val inlineActive by remember(isContentScrolled) { derivedStateOf { isContentScrolled() } }
    val inlineIntensity = animateFloatAsState(
        targetValue = if (inlineActive) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "ovela_inline_top_blur_intensity"
    )
    val portraitIntensityProvider = remember(isCollapsible, headerState, inlineIntensity) {
        {
            if (isCollapsible) {
                // Continuous ramp tied directly to header collapse (0.25 -> 1.0): zero sudden jump.
                ((headerState.collapseFraction - 0.25f) / 0.75f).coerceIn(0f, 1f)
            } else {
                inlineIntensity.value
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
            .ovelaTopEdgeBlurFadeProgress(
                intensityProvider = portraitIntensityProvider,
                fadeHeight = topBlurFadeHeight
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxSize()
                .then(
                    if (isCollapsible) {
                        Modifier.nestedScroll(headerState.nestedScrollConnection)
                    } else {
                        Modifier
                    }
                )
        ) {
            if (isCollapsible) {
                OvelaCollapsibleHeader(state = headerState) {
                    header()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    content = { content(null) }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    content = { content(header) }
                )
            }
        }
    }
}
