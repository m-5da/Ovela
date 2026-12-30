package dev.ovela.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.ovela.ui.backdrop.LocalOvelaBackdropAnchor
import dev.ovela.ui.backdrop.LocalOvelaBackdropSource
import dev.ovela.ui.backdrop.OvelaBackdropAnchor
import dev.ovela.ui.backdrop.OvelaBackdropSource
import dev.ovela.ui.backdrop.OvelaGlassBackground
import dev.ovela.ui.theme.OvelaTheme

/**
 * Root container that wires up:
 * 1. Screen-locked [OvelaBackdropAnchor] & [OvelaGlassBackground]
 * 2. [OvelaSheetHost] for modal bottom sheets
 * 3. [OvelaToastHost] for floating glass toasts
 */
@Composable
fun OvelaRootContainer(
    backdropSource: OvelaBackdropSource = OvelaBackdropSource.None,
    modifier: Modifier = Modifier,
    blurRadius: Dp = OvelaTheme.glass.backdropBlurRadius,
    overlayColor: Color = OvelaTheme.colors.backdropOverlay,
    content: @Composable BoxScope.() -> Unit
) {
    val anchor = remember { OvelaBackdropAnchor() }
    val sheetHostState = remember { OvelaSheetHostState() }
    val toastHostState = remember { OvelaToastHostState() }

    CompositionLocalProvider(
        LocalOvelaBackdropAnchor provides anchor,
        LocalOvelaBackdropSource provides backdropSource,
        LocalOvelaSheetHost provides sheetHostState,
        LocalOvelaToastHost provides toastHostState
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val pos = coords.positionOnScreen()
                    if (anchor.originOnScreen != pos) {
                        anchor.originOnScreen = pos
                    }
                    if (anchor.sizePx != coords.size) {
                        anchor.sizePx = coords.size
                    }
                }
        ) {
            OvelaGlassBackground(
                source = backdropSource,
                anchorToScreen = false,
                blurRadius = blurRadius,
                overlayColor = overlayColor,
                modifier = Modifier.matchParentSize()
            )
            content()
            OvelaSheetHost(state = sheetHostState)
            OvelaToastHost(state = toastHostState)
        }
    }
}

enum class OvelaSurfaceTone {
    /** 5% translucent glass fill — CLARO's primary card surface. */
    Card,
    /** 6% translucent glass fill — inner nested rows & segmented tracks. */
    Subtle,
    /** 8% translucent glass fill — interactive panels & secondary buttons. */
    Regular,
    /** 12% translucent glass fill — elevated glass tiles. */
    Elevated
}

@Composable
fun OvelaSurface(
    modifier: Modifier = Modifier,
    tone: OvelaSurfaceTone = OvelaSurfaceTone.Card,
    shape: Shape = OvelaTheme.shapes.md,
    borderColor: Color = if (tone == OvelaSurfaceTone.Card || tone == OvelaSurfaceTone.Subtle) {
        OvelaTheme.colors.borderCard
    } else {
        OvelaTheme.colors.borderRegular
    },
    borderWidth: Dp = OvelaTheme.glass.borderWidth,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = OvelaTheme.colors
    val bgColor = when (tone) {
        OvelaSurfaceTone.Card -> colors.glassCard
        OvelaSurfaceTone.Subtle -> colors.glassSubtle
        OvelaSurfaceTone.Regular -> colors.glassRegular
        OvelaSurfaceTone.Elevated -> colors.glassElevated
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(borderWidth, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

/**
 * CLARO-style ultra-light glass card: 5% white fill, 0.5dp 10% white hairline border,
 * 16dp corners, 20dp interior padding.
 */
@Composable
fun OvelaCard(
    modifier: Modifier = Modifier,
    tone: OvelaSurfaceTone = OvelaSurfaceTone.Card,
    shape: Shape = OvelaTheme.shapes.md,
    contentPadding: PaddingValues = PaddingValues(OvelaTheme.spacing.md),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    OvelaSurface(
        modifier = modifier,
        tone = tone,
        shape = shape,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

enum class OvelaStatusTone {
    Active,
    Standby,
    Warning,
    Danger
}

/**
 * Small 8dp semantic status indicator dot (with optional inline label) matching CLARO's
 * AutoEQ / Audio Engine active & standby status badges.
 */
@Composable
fun OvelaStatusBadge(
    tone: OvelaStatusTone,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = OvelaTheme.colors
    val dotColor = when (tone) {
        OvelaStatusTone.Active -> colors.success
        OvelaStatusTone.Standby -> colors.standby
        OvelaStatusTone.Warning -> colors.warning
        OvelaStatusTone.Danger -> colors.danger
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.xs)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                color = dotColor,
                style = OvelaTheme.typography.caption
            )
        }
    }
}

/**
 * CLARO-style collapsible glass settings card with 20dp header padding, optional status badge,
 * subtle chevron, and smooth vertical expansion.
 */
@Composable
fun OvelaCollapsibleCard(
    title: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier,
    badge: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = OvelaTheme.colors
    val shape = OvelaTheme.shapes.md
    val headerBottomRadius by animateDpAsState(
        targetValue = if (expanded) 0.dp else 16.dp,
        animationSpec = tween(durationMillis = 220),
        label = "ovela_collapsible_card_header_corner"
    )
    val headerShape = remember(headerBottomRadius) {
        RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomStart = headerBottomRadius,
            bottomEnd = headerBottomRadius
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.glassCard)
            .border(OvelaTheme.glass.borderWidth, colors.borderCard, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .clickable(onClick = onToggleExpanded)
                .padding(OvelaTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    style = OvelaTheme.typography.title
                )
                badge?.invoke()
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.textPrimary.copy(alpha = 0.5f)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = OvelaTheme.spacing.md,
                        end = OvelaTheme.spacing.md,
                        bottom = OvelaTheme.spacing.md
                    ),
                verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.md),
                content = content
            )
        }
    }
}

@Composable
fun OvelaDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 0.5.dp,
    color: Color = OvelaTheme.colors.borderCard
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color)
    )
}
