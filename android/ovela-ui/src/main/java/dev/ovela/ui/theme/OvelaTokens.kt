package dev.ovela.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Monochrome white-on-glass color palette aligned with CLARO's restrained visual hierarchy.
 * Color is reserved for semantic status indicators (active, standby, warning, danger)
 * and optional app-level accent overrides.
 */
@Immutable
data class OvelaColors(
    val base: Color = Color(0xFF000000),
    val elevated: Color = Color(0xFF1C1C1E),
    val floating: Color = Color(0xFF141418),
    val scrim: Color = Color(0x52000000),
    val backdropOverlay: Color = Color(0x99000000),
    val glassCard: Color = Color(0x0DFFFFFF),       // 5% white
    val glassSubtle: Color = Color(0x0FFFFFFF),     // 6% white
    val glassRegular: Color = Color(0x14FFFFFF),    // 8% white
    val glassInput: Color = Color(0x17FFFFFF),      // 9% white
    val glassElevated: Color = Color(0x1FFFFFFF),   // 12% white
    val glassStrong: Color = Color(0x38FFFFFF),     // 22% white (selected pill / frosted highlight)
    val trackActive: Color = Color(0x66FFFFFF),     // 40% white (switch checked track)
    val trackInactive: Color = Color(0x26FFFFFF),   // 15% white (slider / progress inactive track)
    val borderCard: Color = Color(0x1AFFFFFF),      // 10% white
    val borderSubtle: Color = Color(0x1FFFFFFF),    // 12% white
    val borderRegular: Color = Color(0x29FFFFFF),   // 16% white
    val borderStrong: Color = Color(0x40FFFFFF),    // 25% white
    val borderFocused: Color = Color(0x57FFFFFF),   // 34% white
    val textPrimary: Color = Color(0xFFFFFFFF),
    val textSecondary: Color = Color(0xB8FFFFFF),   // 72% white
    val textMuted: Color = Color(0x8CFFFFFF),       // 55% white
    val textInactive: Color = Color(0x73FFFFFF),    // 45% white
    val textPlaceholder: Color = Color(0x6BFFFFFF), // 42% white
    val textDisabled: Color = Color(0x4DFFFFFF),    // 30% white
    val accent: Color = Color(0xFFFFFFFF),          // Pure monochrome white by default
    val onAccent: Color = Color(0xFF0E0E10),
    val success: Color = Color(0xFF4ADE80),         // Active green dot/label
    val standby: Color = Color(0xFFFB923C),         // Standby orange dot
    val warning: Color = Color(0xFFFBBF24),         // Warning amber
    val danger: Color = Color(0xFFFF6B6B),          // Destructive red
    val info: Color = Color(0xFFFFFFFF)
)

object OvelaAccents {
    val PureWhite = Color(0xFFFFFFFF)
    val IceSilver = Color(0xFFDCE6F5)
    val SoftViolet = Color(0xFFD8CCFF)
    val Mint = Color(0xFF86EFAC)
    val WarmSand = Color(0xFFFDE68A)
}

@Immutable
data class OvelaGlassTokens(
    val backdropBlurRadius: Dp = 40.dp,
    val borderWidth: Dp = 0.5.dp,
    val focusedBorderWidth: Dp = 1.dp,
    val sheetOverlayAlpha: Float = 0.60f,
    val barOverlayAlpha: Float = 0.52f,
    val scrimAlpha: Float = 0.32f
)

@Immutable
data class OvelaShapes(
    val xs: Shape = RoundedCornerShape(9.dp),
    val sm: Shape = RoundedCornerShape(12.dp),
    val md: Shape = RoundedCornerShape(16.dp),
    val lg: Shape = RoundedCornerShape(24.dp),
    // Uniform 28dp RRect keeps sheets GPU-clipped; bottom corners lie inside extendBottom(56.dp).
    val sheet: Shape = RoundedCornerShape(28.dp),
    val pill: Shape = CircleShape
)

@Immutable
data class OvelaSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp
)

@Immutable
data class OvelaMotion(
    val expandDampingRatio: Float = 0.72f,
    val expandStiffness: Float = 400f,
    val sheetDampingRatio: Float = 0.85f,
    val sheetStiffness: Float = 420f,
    val dismissDurationMs: Int = 220,
    val backdropCrossfadeMs: Int = 800,
    val fastFadeMs: Int = 140
) {
    fun <T> expandSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = expandDampingRatio,
        stiffness = expandStiffness,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> sheetSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = sheetDampingRatio,
        stiffness = sheetStiffness,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> settleSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = visibilityThreshold
    )
}

@Immutable
data class OvelaTypography(
    val display: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    val headline: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    val title: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    val subtitle: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    val body: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    val label: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    val caption: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    val micro: TextStyle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
