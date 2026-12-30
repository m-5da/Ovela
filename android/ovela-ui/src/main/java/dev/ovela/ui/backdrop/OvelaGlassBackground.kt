package dev.ovela.ui.backdrop

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.HardwareRenderer
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.ImageReader
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import dev.ovela.ui.theme.OvelaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private const val PRE_BLUR_CACHE_MAX_BYTES = 24 * 1024 * 1024
private const val PRE_BLUR_STORED_RADIUS_PX = 32f

private object OvelaPreBlurredBgCache : ComponentCallbacks2 {
    private val cache = object : LruCache<String, ImageBitmap>(PRE_BLUR_CACHE_MAX_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    private val generationLock = Mutex()

    @Volatile
    private var callbacksRegistered = false

    @Synchronized
    fun get(key: String): ImageBitmap? = cache.get(key)

    @Synchronized
    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    suspend fun getOrGenerate(
        context: Context,
        key: String,
        generate: suspend () -> ImageBitmap?
    ): ImageBitmap? {
        get(key)?.let { return it }
        registerCallbacks(context)
        return generationLock.withLock {
            get(key) ?: generate()?.also { put(key, it) }
        }
    }

    private fun registerCallbacks(context: Context) {
        if (callbacksRegistered) return
        synchronized(this) {
            if (callbacksRegistered) return
            context.applicationContext.registerComponentCallbacks(this)
            callbacksRegistered = true
        }
    }

    @Synchronized
    override fun onTrimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            cache.evictAll()
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            cache.trimToSize(PRE_BLUR_CACHE_MAX_BYTES / 4)
        }
    }

    @Synchronized
    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        cache.evictAll()
    }

    override fun onConfigurationChanged(newConfig: Configuration) = Unit
}

private suspend fun preBlurBitmapOnGpu(
    srcBitmap: Bitmap,
    screenWidthPx: Float,
    screenHeightPx: Float,
    blurRadiusScreenPx: Float
): ImageBitmap? = withContext(Dispatchers.Default) {
    val w = srcBitmap.width
    val h = srcBitmap.height
    if (w <= 0 || h <= 0) return@withContext null

    val cropScale = max(screenWidthPx / w.toFloat(), screenHeightPx / h.toFloat()).coerceAtLeast(0.1f)
    val radiusInBmpPx = (blurRadiusScreenPx / cropScale).coerceIn(1f, 250f)
    val storeScale = (PRE_BLUR_STORED_RADIUS_PX / radiusInBmpPx).coerceAtMost(1f)
    val outW = (w * storeScale).roundToInt().coerceAtLeast(1)
    val outH = (h * storeScale).roundToInt().coerceAtLeast(1)

    val imageReader = ImageReader.newInstance(
        outW,
        outH,
        PixelFormat.RGBA_8888,
        1,
        HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT
    )
    val renderer = HardwareRenderer()
    val blurNode = RenderNode("OvelaPreBlurBg")
    val outputNode = RenderNode("OvelaPreBlurBgOutput")
    try {
        blurNode.setPosition(0, 0, w, h)
        blurNode.setRenderEffect(
            RenderEffect.createBlurEffect(
                radiusInBmpPx,
                radiusInBmpPx,
                Shader.TileMode.CLAMP
            )
        )
        val blurCanvas = blurNode.beginRecording()
        blurCanvas.drawBitmap(srcBitmap, 0f, 0f, null)
        blurNode.endRecording()

        outputNode.setPosition(0, 0, outW, outH)
        val outputCanvas = outputNode.beginRecording()
        outputCanvas.scale(outW / w.toFloat(), outH / h.toFloat())
        outputCanvas.drawRenderNode(blurNode)
        outputNode.endRecording()

        renderer.setSurface(imageReader.surface)
        renderer.setContentRoot(outputNode)
        renderer.createRenderRequest()
            .setWaitForPresent(true)
            .syncAndDraw()

        val image = imageReader.acquireNextImage() ?: return@withContext null
        try {
            val hardwareBuffer = image.hardwareBuffer ?: return@withContext null
            try {
                val wrapped = Bitmap.wrapHardwareBuffer(
                    hardwareBuffer,
                    ColorSpace.get(ColorSpace.Named.SRGB)
                ) ?: return@withContext null
                val copied = wrapped.copy(Bitmap.Config.HARDWARE, false)
                wrapped.recycle()
                copied?.asImageBitmap()
            } finally {
                hardwareBuffer.close()
            }
        } finally {
            image.close()
        }
    } catch (_: Throwable) {
        srcBitmap.asImageBitmap()
    } finally {
        renderer.destroy()
        outputNode.discardDisplayList()
        blurNode.discardDisplayList()
        imageReader.close()
    }
}

private suspend fun loadAndPreBlurImageData(
    context: Context,
    data: Any,
    screenWidthPx: Float,
    screenHeightPx: Float,
    blurRadiusScreenPx: Float
): ImageBitmap? = withContext(Dispatchers.Default) {
    val request = ImageRequest.Builder(context.applicationContext)
        .data(data)
        .size(
            screenWidthPx.roundToInt().coerceAtLeast(1),
            screenHeightPx.roundToInt().coerceAtLeast(1)
        )
        .scale(Scale.FILL)
        .precision(Precision.INEXACT)
        .memoryCachePolicy(CachePolicy.DISABLED)
        .allowHardware(false)
        .build()
    val result = context.imageLoader.execute(request) as? SuccessResult ?: return@withContext null
    val srcBitmap = result.image.toBitmap()
    preBlurBitmapOnGpu(
        srcBitmap = srcBitmap,
        screenWidthPx = screenWidthPx,
        screenHeightPx = screenHeightPx,
        blurRadiusScreenPx = blurRadiusScreenPx
    )
}

/**
 * Anchors all nested [OvelaGlassBackground] instances (e.g. inside sheets or floating panels)
 * to the root window coordinate space so moving or resizing containers stay pixel-locked
 * to the screen background without recomposition or 1-frame lag.
 */
class OvelaBackdropAnchor {
    var originOnScreen by mutableStateOf(Offset.Zero)
    var sizePx by mutableStateOf(IntSize.Zero)
}

val LocalOvelaBackdropAnchor = staticCompositionLocalOf<OvelaBackdropAnchor?> { null }
val LocalOvelaBackdropSource = staticCompositionLocalOf<OvelaBackdropSource> { OvelaBackdropSource.None }

/**
 * Measures and renders the child [extend] taller at the bottom while reporting only the visible
 * height to its parent, hiding bottom borders off-screen and preventing spring overshoot gaps.
 */
fun Modifier.extendBottom(extend: Dp): Modifier = this.layout { measurable, constraints ->
    val extendPx = extend.roundToPx()
    val childConstraints = if (constraints.hasBoundedHeight) {
        val maxH = constraints.maxHeight + extendPx
        val minH = if (constraints.minHeight > 0) {
            (constraints.minHeight + extendPx).coerceAtMost(maxH)
        } else {
            0
        }
        constraints.copy(minHeight = minH, maxHeight = maxH)
    } else {
        constraints
    }
    val placeable = measurable.measure(childConstraints)
    val width = if (constraints.hasFixedWidth) constraints.maxWidth else placeable.width
    val reportedHeight = if (constraints.hasFixedHeight) {
        constraints.maxHeight
    } else {
        (placeable.height - extendPx).coerceIn(constraints.minHeight, constraints.maxHeight)
    }
    layout(width, reportedHeight) {
        placeable.place(0, 0)
    }
}

private sealed interface ResolvedBackdrop {
    data object None : ResolvedBackdrop
    data class SolidColor(val color: Color, val ambientGlow: Boolean) : ResolvedBackdrop
    data class Gradient(val colors: List<Color>, val angleDegrees: Float) : ResolvedBackdrop
    data class BlurredImage(val bitmap: ImageBitmap) : ResolvedBackdrop
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun OvelaGlassBackground(
    source: OvelaBackdropSource = LocalOvelaBackdropSource.current,
    modifier: Modifier = Modifier,
    anchorToScreen: Boolean = true,
    blurRadius: Dp = OvelaTheme.glass.backdropBlurRadius,
    overlayColor: Color = OvelaTheme.colors.backdropOverlay,
    crossfadeDurationMs: Int = OvelaTheme.motion.backdropCrossfadeMs
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val blurRadiusPx = with(density) { blurRadius.toPx() }
    val baseColor = OvelaTheme.colors.base

    val imageCacheKey = when (source) {
        is OvelaBackdropSource.Image ->
            "img_${source.cacheKey}_${screenWidthPx.toInt()}x${screenHeightPx.toInt()}_${blurRadiusPx.toInt()}"
        is OvelaBackdropSource.Bitmap ->
            "bmp_${source.cacheKey}_${screenWidthPx.toInt()}x${screenHeightPx.toInt()}_${blurRadiusPx.toInt()}"
        else -> null
    }

    var resolved by remember {
        mutableStateOf<ResolvedBackdrop>(
            when (source) {
                is OvelaBackdropSource.None -> ResolvedBackdrop.None
                is OvelaBackdropSource.SolidColor -> ResolvedBackdrop.SolidColor(source.color, source.ambientGlow)
                is OvelaBackdropSource.Gradient -> ResolvedBackdrop.Gradient(source.colors, source.angleDegrees)
                is OvelaBackdropSource.Image, is OvelaBackdropSource.Bitmap ->
                    imageCacheKey?.let { OvelaPreBlurredBgCache.get(it) }
                        ?.let { ResolvedBackdrop.BlurredImage(it) }
                        ?: ResolvedBackdrop.None
            }
        )
    }

    LaunchedEffect(source, imageCacheKey) {
        when (source) {
            is OvelaBackdropSource.None -> {
                resolved = ResolvedBackdrop.None
            }
            is OvelaBackdropSource.SolidColor -> {
                resolved = ResolvedBackdrop.SolidColor(source.color, source.ambientGlow)
            }
            is OvelaBackdropSource.Gradient -> {
                resolved = ResolvedBackdrop.Gradient(source.colors, source.angleDegrees)
            }
            is OvelaBackdropSource.Image -> {
                val key = imageCacheKey ?: return@LaunchedEffect
                val cached = OvelaPreBlurredBgCache.get(key)
                if (cached != null) {
                    resolved = ResolvedBackdrop.BlurredImage(cached)
                    return@LaunchedEffect
                }
                val generated = OvelaPreBlurredBgCache.getOrGenerate(context, key) {
                    loadAndPreBlurImageData(
                        context = context,
                        data = source.data,
                        screenWidthPx = screenWidthPx,
                        screenHeightPx = screenHeightPx,
                        blurRadiusScreenPx = blurRadiusPx
                    )
                }
                resolved = generated?.let { ResolvedBackdrop.BlurredImage(it) } ?: ResolvedBackdrop.None
            }
            is OvelaBackdropSource.Bitmap -> {
                val key = imageCacheKey ?: return@LaunchedEffect
                val cached = OvelaPreBlurredBgCache.get(key)
                if (cached != null) {
                    resolved = ResolvedBackdrop.BlurredImage(cached)
                    return@LaunchedEffect
                }
                val generated = OvelaPreBlurredBgCache.getOrGenerate(context, key) {
                    preBlurBitmapOnGpu(
                        srcBitmap = source.bitmap,
                        screenWidthPx = screenWidthPx,
                        screenHeightPx = screenHeightPx,
                        blurRadiusScreenPx = blurRadiusPx
                    )
                }
                resolved = generated?.let { ResolvedBackdrop.BlurredImage(it) } ?: ResolvedBackdrop.None
            }
        }
    }

    val anchor = if (anchorToScreen) LocalOvelaBackdropAnchor.current else null
    val selfOriginState = remember { mutableStateOf(Offset.Zero) }
    val hasSelfOrigin = remember { mutableStateOf(false) }

    val overlayColorFilter = remember(overlayColor) {
        if (overlayColor.alpha <= 0.001f) {
            null
        } else {
            val inv = 1f - overlayColor.alpha
            val addR = overlayColor.red * overlayColor.alpha * 255f
            val addG = overlayColor.green * overlayColor.alpha * 255f
            val addB = overlayColor.blue * overlayColor.alpha * 255f
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        inv, 0f, 0f, 0f, addR,
                        0f, inv, 0f, 0f, addG,
                        0f, 0f, inv, 0f, addB,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    val fade = updateTransition(resolved, label = "OvelaBackdropCrossfade")
    val isPureBlackIdle = fade.currentState == ResolvedBackdrop.None &&
        fade.targetState == ResolvedBackdrop.None &&
        !fade.isRunning

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .then(
                if (anchor != null) {
                    Modifier.onGloballyPositioned { coords ->
                        val pos = coords.positionOnScreen()
                        if (selfOriginState.value != pos) {
                            selfOriginState.value = pos
                        }
                        if (!hasSelfOrigin.value) {
                            hasSelfOrigin.value = true
                        }
                    }
                } else {
                    Modifier
                }
            )
            // Only draw baseColor when no opaque backdrop covers the box (saves 1x full-screen overdraw).
            .then(if (isPureBlackIdle) Modifier.background(baseColor) else Modifier)
    ) {
        if (isPureBlackIdle) return@Box

        val contentModifier = if (anchor != null) {
            Modifier.layout { measurable, constraints ->
                val anchorSize = anchor.sizePx
                val targetW = anchorSize.width.takeIf { it > 0 } ?: constraints.maxWidth
                val targetH = anchorSize.height.takeIf { it > 0 } ?: constraints.maxHeight
                val placeable = measurable.measure(Constraints.fixed(targetW, targetH))
                val layoutW = if (constraints.hasBoundedWidth) constraints.maxWidth else placeable.width
                val layoutH = if (constraints.hasBoundedHeight) constraints.maxHeight else placeable.height
                layout(layoutW, layoutH) {
                    placeable.placeWithLayer(0, 0) {
                        if (hasSelfOrigin.value && anchorSize.width > 0 && anchorSize.height > 0) {
                            val anchorOrigin = anchor.originOnScreen
                            val selfOrigin = selfOriginState.value
                            translationX = anchorOrigin.x - selfOrigin.x
                            translationY = anchorOrigin.y - selfOrigin.y
                        }
                    }
                }
            }
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = contentModifier) {
            fade.Crossfade(
                animationSpec = tween(durationMillis = crossfadeDurationMs)
            ) { state ->
                when (state) {
                    is ResolvedBackdrop.None -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(baseColor)
                        )
                    }
                    is ResolvedBackdrop.SolidColor -> {
                        val tintedBase = overlayColor.compositeOver(state.color)
                        if (state.ambientGlow) {
                            val glowPeak = overlayColor.compositeOver(
                                Color.White.copy(alpha = 0.22f).compositeOver(state.color)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawBehind {
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                colors = listOf(glowPeak, tintedBase),
                                                center = Offset(size.width * 0.25f, size.height * 0.2f),
                                                radius = max(size.width, size.height) * 0.85f
                                            )
                                        )
                                    }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tintedBase)
                            )
                        }
                    }
                    is ResolvedBackdrop.Gradient -> {
                        val tintedColors = remember(state.colors, overlayColor, baseColor) {
                            val src = if (state.colors.size >= 2) {
                                state.colors
                            } else {
                                listOf(state.colors.firstOrNull() ?: baseColor, baseColor)
                            }
                            src.map { overlayColor.compositeOver(it) }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    val rad = state.angleDegrees * (PI.toFloat() / 180f)
                                    val dx = cos(rad) * size.width * 0.5f
                                    val dy = sin(rad) * size.height * 0.5f
                                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = tintedColors,
                                            start = Offset(center.x - dx, center.y - dy),
                                            end = Offset(center.x + dx, center.y + dy)
                                        )
                                    )
                                }
                        )
                    }
                    is ResolvedBackdrop.BlurredImage -> {
                        Image(
                            bitmap = state.bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            colorFilter = overlayColorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}
