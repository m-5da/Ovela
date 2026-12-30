package dev.ovela.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.ovela.ui.theme.OvelaTheme

/**
 * Monochrome glass switch matching CLARO's Settings / AutoEQ toggles:
 * pure white thumb + 40% white track when checked; 50% white thumb + transparent track when unchecked.
 */
@Composable
fun OvelaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = OvelaTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.textPrimary,
            checkedTrackColor = colors.trackActive,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = colors.textPrimary.copy(alpha = 0.50f),
            uncheckedTrackColor = Color.Transparent,
            uncheckedBorderColor = colors.borderStrong,
            disabledCheckedThumbColor = colors.textDisabled,
            disabledCheckedTrackColor = colors.glassRegular,
            disabledUncheckedThumbColor = colors.textDisabled,
            disabledUncheckedTrackColor = Color.Transparent
        )
    )
}

/**
 * CLARO-style monochrome segmented control (matching AutoEQ target selector):
 * 6% white outer container (12dp radius, 4dp padding) + 22% white active pill (9dp radius).
 */
@Composable
fun <T> OvelaSegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier
) {
    val colors = OvelaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(OvelaTheme.shapes.sm)
            .background(colors.glassSubtle)
            .padding(OvelaTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val interactionSource = remember(option) { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (isPressed) 0.97f else 1f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
                label = "ovela_segment_press_scale"
            )
            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.glassStrong else Color.Transparent,
                animationSpec = tween(durationMillis = OvelaTheme.motion.fastFadeMs),
                label = "ovela_segment_bg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(OvelaTheme.shapes.xs)
                    .background(bg)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = { onSelect(option) }
                    )
                    .heightIn(min = 40.dp)
                    .padding(horizontal = OvelaTheme.spacing.md, vertical = OvelaTheme.spacing.sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(option),
                    color = if (isSelected) colors.textPrimary else colors.textMuted,
                    style = OvelaTheme.typography.label.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Monochrome frosted glass chip: 22% white when selected, 6% white + hairline border when unselected.
 */
@Composable
fun OvelaChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = OvelaTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.glassStrong else colors.glassSubtle,
        animationSpec = tween(durationMillis = OvelaTheme.motion.fastFadeMs),
        label = "ovela_chip_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) colors.borderStrong else colors.borderCard,
        animationSpec = tween(durationMillis = OvelaTheme.motion.fastFadeMs),
        label = "ovela_chip_border"
    )
    val fg = if (selected) colors.textPrimary else colors.textMuted
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
        label = "ovela_chip_press_scale"
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .alpha(if (enabled) 1f else 0.42f)
            .clip(OvelaTheme.shapes.xs)
            .background(bg)
            .border(OvelaTheme.glass.borderWidth, border, OvelaTheme.shapes.xs)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = OvelaTheme.spacing.md, vertical = OvelaTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(OvelaTheme.spacing.sm))
        }
        Text(
            text = label,
            color = fg,
            style = OvelaTheme.typography.label.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

/**
 * CLARO-style tactile slider (matching PlaybackSeekBar & AutoEQ Intensity):
 * ultra-thin 2dp monochrome white track at rest that smoothly expands to 8dp when pressed/dragged,
 * revealing a crisp 16dp white thumb only during active interaction.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OvelaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    val colors = OvelaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDragged by interactionSource.collectIsDraggedAsState()
    val isInteracting = isPressed || isDragged

    val trackHeight by animateDpAsState(
        targetValue = if (isInteracting) 8.dp else 2.dp,
        animationSpec = tween(durationMillis = 200),
        label = "ovela_slider_track_height"
    )

    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp),
        colors = SliderDefaults.colors(
            thumbColor = colors.textPrimary,
            activeTrackColor = colors.textPrimary,
            inactiveTrackColor = colors.trackInactive
        ),
        track = { sliderState ->
            SliderDefaults.Track(
                sliderState = sliderState,
                modifier = Modifier.height(trackHeight),
                colors = SliderDefaults.colors(
                    activeTrackColor = colors.textPrimary,
                    inactiveTrackColor = colors.trackInactive
                ),
                drawStopIndicator = null,
                thumbTrackGapSize = 0.dp
            )
        },
        thumb = {
            if (isInteracting) {
                SliderDefaults.Thumb(
                    interactionSource = interactionSource,
                    colors = SliderDefaults.colors(thumbColor = colors.textPrimary),
                    thumbSize = DpSize(16.dp, 16.dp)
                )
            }
        }
    )
}

/**
 * CLARO-style slender 3dp rounded progress bar (80% white active / 15% white track).
 */
@Composable
fun OvelaProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = OvelaTheme.colors.textPrimary.copy(alpha = 0.8f)
) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp),
        color = color,
        trackColor = OvelaTheme.colors.trackInactive,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {}
    )
}
