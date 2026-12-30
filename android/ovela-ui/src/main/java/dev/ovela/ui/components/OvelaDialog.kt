package dev.ovela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.ovela.ui.theme.OvelaTheme

/**
 * CLARO-style dark elevated dialog (#1C1C1E) with hairline border and clean text actions.
 */
@Composable
fun OvelaDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit
) {
    val colors = OvelaTheme.colors
    val shape = OvelaTheme.shapes.lg

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = modifier
                .padding(horizontal = OvelaTheme.spacing.lg)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(colors.elevated)
                .border(OvelaTheme.glass.borderWidth, colors.borderSubtle, shape)
                .padding(OvelaTheme.spacing.lg)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    style = OvelaTheme.typography.title
                )
                if (!description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
                    Text(
                        text = description,
                        color = colors.textSecondary,
                        style = OvelaTheme.typography.body
                    )
                }
                if (content != null) {
                    Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                    content()
                }
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.lg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    content = actions
                )
            }
        }
    }
}

@Composable
fun OvelaDialogAction(
    text: String,
    onClick: () -> Unit,
    color: Color = OvelaTheme.colors.textPrimary,
    emphasized: Boolean = true
) {
    Text(
        text = text,
        color = color,
        style = OvelaTheme.typography.label.copy(
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium
        ),
        modifier = Modifier
            .clip(OvelaTheme.shapes.xs)
            .clickable(onClick = onClick)
            .padding(horizontal = OvelaTheme.spacing.md, vertical = OvelaTheme.spacing.sm)
    )
}
