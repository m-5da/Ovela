package dev.ovela.ui.theme

import android.app.Activity
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalOvelaColors = staticCompositionLocalOf { OvelaColors() }
val LocalOvelaGlass = staticCompositionLocalOf { OvelaGlassTokens() }
val LocalOvelaShapes = staticCompositionLocalOf { OvelaShapes() }
val LocalOvelaSpacing = staticCompositionLocalOf { OvelaSpacing() }
val LocalOvelaMotion = staticCompositionLocalOf { OvelaMotion() }
val LocalOvelaTypography = staticCompositionLocalOf { OvelaTypography() }

object OvelaTheme {
    val colors: OvelaColors
        @Composable
        @ReadOnlyComposable
        get() = LocalOvelaColors.current

    val glass: OvelaGlassTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalOvelaGlass.current

    val shapes: OvelaShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalOvelaShapes.current

    val spacing: OvelaSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalOvelaSpacing.current

    val motion: OvelaMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalOvelaMotion.current

    val typography: OvelaTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalOvelaTypography.current
}

@Composable
fun OvelaTheme(
    colors: OvelaColors = OvelaColors(),
    glass: OvelaGlassTokens = OvelaGlassTokens(),
    shapes: OvelaShapes = OvelaShapes(),
    spacing: OvelaSpacing = OvelaSpacing(),
    motion: OvelaMotion = OvelaMotion(),
    typography: OvelaTypography = OvelaTypography(),
    configureEdgeToEdgeSystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (configureEdgeToEdgeSystemBars && !view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            // OvelaRootContainer draws its own full-screen backdrop; clear window background to save 1x overdraw.
            window.setBackgroundDrawable(null)
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    val m3Scheme = darkColorScheme(
        primary = colors.accent,
        onPrimary = colors.onAccent,
        secondary = colors.glassStrong,
        onSecondary = colors.textPrimary,
        background = colors.base,
        onBackground = colors.textPrimary,
        surface = colors.elevated,
        onSurface = colors.textPrimary,
        error = colors.danger,
        onError = colors.base
    )

    val m3Typography = Typography(
        displaySmall = typography.display,
        headlineSmall = typography.headline,
        titleMedium = typography.title,
        titleSmall = typography.subtitle,
        bodyMedium = typography.body,
        labelMedium = typography.label,
        bodySmall = typography.caption
    )

    CompositionLocalProvider(
        LocalOvelaColors provides colors,
        LocalOvelaGlass provides glass,
        LocalOvelaShapes provides shapes,
        LocalOvelaSpacing provides spacing,
        LocalOvelaMotion provides motion,
        LocalOvelaTypography provides typography,
        LocalContentColor provides colors.textPrimary
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = m3Typography,
            content = content
        )
    }
}
