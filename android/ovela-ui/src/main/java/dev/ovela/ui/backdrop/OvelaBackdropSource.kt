package dev.ovela.ui.backdrop

import android.graphics.Bitmap as AndroidBitmap
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Source rendered by [OvelaGlassBackground].
 * Supports pure solid colors, ambient multi-stop gradients, Coil-loaded image data
 * (URL, Uri, File, resource id), or pre-decoded Android Bitmaps.
 */
@Immutable
sealed interface OvelaBackdropSource {
    /** Pure dark base without any overlay artwork or tint. */
    data object None : OvelaBackdropSource

    /**
     * Solid color backdrop. When [ambientGlow] is true, renders a subtle radial highlight
     * so glassmorphic surfaces still exhibit depth and tonal variation.
     */
    data class SolidColor(
        val color: Color,
        val ambientGlow: Boolean = true
    ) : OvelaBackdropSource

    /** Multi-stop gradient backdrop rendered smoothly across the anchored screen area. */
    data class Gradient(
        val colors: List<Color>,
        val angleDegrees: Float = 135f
    ) : OvelaBackdropSource

    /**
     * Generic image source loaded with Coil 3 and GPU pre-blurred + cached in a 24 MiB budget.
     * [data] can be a String URL/URI, android.net.Uri, File, drawable resource ID, etc.
     */
    data class Image(
        val data: Any,
        val cacheKey: String = data.toString()
    ) : OvelaBackdropSource

    /**
     * In-memory Android [AndroidBitmap] source, GPU pre-blurred and cached under [cacheKey].
     */
    data class Bitmap(
        val bitmap: AndroidBitmap,
        val cacheKey: String
    ) : OvelaBackdropSource
}
