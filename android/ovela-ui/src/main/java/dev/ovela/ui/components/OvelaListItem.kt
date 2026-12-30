package dev.ovela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ovela.ui.theme.OvelaTheme

@Composable
fun OvelaSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = OvelaTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = OvelaTheme.colors.textMuted,
            style = OvelaTheme.typography.caption
        )
        action?.invoke()
    }
}

/**
 * CLARO-style inner glass row (e.g. AutoEQ toggle row / settings sub-row).
 * Set [glassContainer] = true for the boxed 6% white + 10% border row style.
 */
@Composable
fun OvelaListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color = OvelaTheme.colors.textPrimary.copy(alpha = 0.8f),
    glassContainer: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = OvelaTheme.colors
    val shape = OvelaTheme.shapes.sm
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (glassContainer) {
                    Modifier
                        .background(colors.glassSubtle)
                        .border(OvelaTheme.glass.borderWidth, colors.borderCard, shape)
                } else {
                    Modifier
                }
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(
                horizontal = OvelaTheme.spacing.md,
                vertical = OvelaTheme.spacing.sm
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(OvelaTheme.shapes.xs)
                    .background(colors.glassRegular)
                    .border(OvelaTheme.glass.borderWidth, colors.borderCard, OvelaTheme.shapes.xs),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = leadingIconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(OvelaTheme.spacing.sm))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                style = OvelaTheme.typography.subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.xs))
                Text(
                    text = subtitle,
                    color = colors.textMuted,
                    style = OvelaTheme.typography.caption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailing != null) {
            Spacer(modifier = Modifier.width(OvelaTheme.spacing.sm))
            trailing()
        }
    }
}

@Composable
fun OvelaEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    val colors = OvelaTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = OvelaTheme.spacing.lg, vertical = OvelaTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(colors.glassRegular)
                .border(OvelaTheme.glass.borderWidth, colors.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
        Text(
            text = title,
            color = colors.textPrimary,
            style = OvelaTheme.typography.title,
            textAlign = TextAlign.Center
        )
        if (!description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
            Text(
                text = description,
                color = colors.textMuted,
                style = OvelaTheme.typography.body,
                textAlign = TextAlign.Center
            )
        }
        if (action != null) {
            Spacer(modifier = Modifier.height(OvelaTheme.spacing.lg))
            action()
        }
    }
}
