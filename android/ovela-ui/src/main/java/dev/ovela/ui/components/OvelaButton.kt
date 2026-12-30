package dev.ovela.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.ovela.ui.theme.OvelaTheme

enum class OvelaButtonVariant {
    /** High-contrast solid white (or custom accent) fill with dark text. */
    Primary,
    /** Frosted highlight glass (22% white) with crisp white text — CLARO signature action. */
    Tonal,
    /** Subtle translucent glass (8% white) with hairline border. */
    Secondary,
    /** Borderless text action. */
    Ghost,
    /** Muted red glass for destructive actions. */
    Danger
}

@Composable
fun OvelaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: OvelaButtonVariant = OvelaButtonVariant.Tonal,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    shape: Shape = OvelaTheme.shapes.sm,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = OvelaTheme.spacing.md,
        vertical = OvelaTheme.spacing.sm
    )
) {
    val colors = OvelaTheme.colors
    val (bg, fg, border) = when (variant) {
        OvelaButtonVariant.Primary -> Triple(colors.accent, colors.onAccent, Color.Transparent)
        OvelaButtonVariant.Tonal -> Triple(colors.glassStrong, colors.textPrimary, colors.borderSubtle)
        OvelaButtonVariant.Secondary -> Triple(colors.glassRegular, colors.textPrimary, colors.borderRegular)
        OvelaButtonVariant.Ghost -> Triple(Color.Transparent, colors.textSecondary, Color.Transparent)
        OvelaButtonVariant.Danger -> Triple(colors.danger.copy(alpha = 0.16f), colors.danger, colors.danger.copy(alpha = 0.32f))
    }

    val isClickable = enabled && !loading
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && isClickable) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
        label = "ovela_button_press_scale"
    )
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .alpha(if (enabled) 1f else 0.42f)
            .clip(shape)
            .background(bg)
            .then(
                if (border != Color.Transparent) {
                    Modifier.border(OvelaTheme.glass.borderWidth, border, shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                enabled = isClickable,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = fg
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = fg,
            style = OvelaTheme.typography.label
        )
    }
}

/**
 * Icon button supporting both CLARO's rounded-square glass tile (default, 46dp / 12dp radius,
 * matching AutoEQ's folder action tile) and circular icon buttons.
 */
@Composable
fun OvelaIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = OvelaTheme.shapes.sm,
    containerColor: Color = OvelaTheme.colors.glassElevated,
    contentColor: Color = OvelaTheme.colors.textPrimary,
    borderColor: Color = OvelaTheme.colors.borderRegular,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
        label = "ovela_icon_button_press_scale"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .alpha(if (enabled) 1f else 0.42f)
            .clip(shape)
            .background(containerColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(OvelaTheme.glass.borderWidth, borderColor, shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun OvelaCircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true
) {
    OvelaIconButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        size = size,
        iconSize = iconSize,
        shape = CircleShape,
        containerColor = OvelaTheme.colors.glassRegular,
        borderColor = OvelaTheme.colors.borderSubtle,
        enabled = enabled
    )
}
