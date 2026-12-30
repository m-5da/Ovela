package dev.ovela.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ovela.ui.backdrop.LocalOvelaBackdropSource
import dev.ovela.ui.backdrop.OvelaBackdropSource
import dev.ovela.ui.backdrop.OvelaGlassBackground
import dev.ovela.ui.backdrop.extendBottom
import dev.ovela.ui.theme.OvelaTheme

@Immutable
data class OvelaNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@Immutable
data class OvelaRailItem(
    val id: String,
    val label: String
)

/**
 * CLARO-style landscape left-rail sub-section navigation.
 * Switches sub-sections inside the active top-level view (never duplicates [OvelaBottomBar]).
 */
@Composable
fun OvelaRailNav(
    items: List<OvelaRailItem>,
    selectedId: String,
    onSelect: (OvelaRailItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = OvelaTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.xs)
    ) {
        items.forEach { item ->
            val selected = item.id == selectedId
            val interactionSource = remember(item.id) { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (isPressed) 0.98f else 1f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
                label = "ovela_rail_nav_press_scale"
            )
            val bg by animateColorAsState(
                targetValue = if (selected) colors.glassStrong else Color.Transparent,
                animationSpec = tween(durationMillis = OvelaTheme.motion.fastFadeMs),
                label = "ovela_rail_nav_bg"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(OvelaTheme.shapes.sm)
                    .background(bg)
                    .selectable(
                        selected = selected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(item) }
                    )
                    .padding(horizontal = OvelaTheme.spacing.md, vertical = OvelaTheme.spacing.sm),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = item.label,
                    color = if (selected) colors.textPrimary else colors.textMuted,
                    style = OvelaTheme.typography.body.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OvelaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    applyStatusBarPadding: Boolean = true
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (applyStatusBarPadding) {
                    Modifier.windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                } else {
                    Modifier
                }
            )
            .padding(vertical = OvelaTheme.spacing.md)
    ) {
        if (maxWidth < 300.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OvelaTheme.spacing.lg)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (navigationIcon != null) {
                        navigationIcon()
                        Spacer(modifier = Modifier.size(OvelaTheme.spacing.sm))
                    }
                    Text(
                        text = title,
                        color = OvelaTheme.colors.textPrimary,
                        style = OvelaTheme.typography.display,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(OvelaTheme.spacing.xs))
                    Text(
                        text = subtitle,
                        color = OvelaTheme.colors.textMuted,
                        style = OvelaTheme.typography.caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (actions != null) {
                    Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OvelaTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (navigationIcon != null) {
                    navigationIcon()
                    Spacer(modifier = Modifier.size(OvelaTheme.spacing.sm))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = OvelaTheme.colors.textPrimary,
                        style = OvelaTheme.typography.display,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(OvelaTheme.spacing.xs))
                        Text(
                            text = subtitle,
                            color = OvelaTheme.colors.textMuted,
                            style = OvelaTheme.typography.caption,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (actions != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions
                    )
                }
            }
        }
    }
}

/**
 * CLARO-style docked glass bottom navigation bar:
 * full-width in portrait (max 820dp in landscape), uniform rounded top corners (32dp / 24dp)
 * with [extendBottom] hiding the bottom border off-screen, screen-locked [OvelaGlassBackground],
 * and pure monochrome white (100% selected / 45% unselected) tab icons.
 */
@Composable
fun OvelaBottomBar(
    items: List<OvelaNavItem>,
    selectedId: String,
    onSelect: (OvelaNavItem) -> Unit,
    modifier: Modifier = Modifier,
    backdropSource: OvelaBackdropSource = LocalOvelaBackdropSource.current,
    showLabels: Boolean = false
) {
    val colors = OvelaTheme.colors
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp &&
        configuration.screenWidthDp >= 560
    val topCorner = if (isLandscape) 24.dp else 32.dp
    val bottomExtend = 56.dp
    // Uniform corner radius keeps this a simple GPU RRect; bottom corners lie inside bottomExtend.
    val barShape = remember(topCorner) { RoundedCornerShape(topCorner) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (isLandscape) {
                        Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
                .wrapContentHeight()
                .extendBottom(bottomExtend)
                .clip(barShape)
                .border(OvelaTheme.glass.borderWidth, colors.borderSubtle, barShape)
        ) {
            val barOverlay = remember {
                Color.White.copy(alpha = 0.09f).compositeOver(Color(0xFF121212).copy(alpha = 0.50f))
            }
            OvelaGlassBackground(
                source = backdropSource,
                overlayColor = barOverlay,
                modifier = Modifier.matchParentSize()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomExtend)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .height(if (isLandscape) 62.dp else 64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = item.id == selectedId
                    val interactionSource = remember(item.id) { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.96f else 1f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
                        label = "ovela_bottom_bar_press_scale"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) colors.textPrimary else colors.textInactive,
                        animationSpec = tween(durationMillis = OvelaTheme.motion.fastFadeMs),
                        label = "ovela_bottom_bar_tint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelect(item) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(24.dp)
                        )
                        if (showLabels) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                color = tint,
                                style = OvelaTheme.typography.micro,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
