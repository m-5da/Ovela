package dev.ovela.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ovela.ui.theme.OvelaTheme

/**
 * Glassmorphic text input field styled after CLARO's AutoEQ search field:
 * 48dp compact height, 12dp rounded corners, subtle translucent fill, hairline border
 * that brightens on focus, optional label/supporting/error text, leading icon, clear button,
 * and busy spinner.
 */
@Composable
fun OvelaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    leadingIcon: ImageVector? = null,
    isBusy: Boolean = false,
    showClearButton: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = OvelaTheme.colors
    val shape = OvelaTheme.shapes.sm
    var isFocused by remember { mutableStateOf(false) }

    val targetBorderColor = when {
        isError -> colors.danger.copy(alpha = 0.75f)
        isFocused -> colors.borderFocused
        else -> colors.borderRegular
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = OvelaTheme.motion.fastFadeMs),
        label = "ovela_textfield_border"
    )
    val borderWidth = if (isFocused || isError) {
        OvelaTheme.glass.focusedBorderWidth
    } else {
        OvelaTheme.glass.borderWidth
    }

    Column(modifier = modifier.alpha(if (enabled) 1f else 0.5f)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                color = if (isError) colors.danger else colors.textSecondary,
                style = OvelaTheme.typography.caption,
                modifier = Modifier.padding(start = OvelaTheme.spacing.xs, bottom = OvelaTheme.spacing.xs)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(shape)
                .background(if (isFocused) colors.glassElevated else colors.glassInput)
                .border(borderWidth, borderColor, shape)
                .padding(
                    horizontal = OvelaTheme.spacing.md,
                    vertical = if (singleLine) 0.dp else OvelaTheme.spacing.md
                ),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (isFocused) colors.textPrimary.copy(alpha = 0.85f) else colors.textPrimary.copy(alpha = 0.6f),
                    modifier = Modifier
                        .padding(top = if (singleLine) 0.dp else 2.dp)
                        .size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        color = colors.textPlaceholder,
                        style = OvelaTheme.typography.body,
                        maxLines = if (singleLine) 1 else maxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    readOnly = readOnly,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    textStyle = OvelaTheme.typography.body.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(if (isError) colors.danger else colors.textPrimary),
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }

            if (isBusy) {
                Spacer(modifier = Modifier.width(8.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = colors.textPrimary.copy(alpha = 0.75f)
                )
            } else if (trailingContent != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingContent()
            } else if (showClearButton && value.isNotEmpty() && enabled && !readOnly) {
                Spacer(modifier = Modifier.width(OvelaTheme.spacing.sm))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(colors.glassStrong)
                        .clickable { onValueChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = colors.textPrimary.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        if (!supportingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(OvelaTheme.spacing.xs))
            Text(
                text = supportingText,
                color = if (isError) colors.danger else colors.textMuted,
                style = OvelaTheme.typography.caption,
                modifier = Modifier.padding(start = OvelaTheme.spacing.xs)
            )
        }
    }
}
