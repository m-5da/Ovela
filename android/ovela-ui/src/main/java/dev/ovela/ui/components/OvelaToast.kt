package dev.ovela.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.ovela.ui.theme.OvelaTheme
import kotlinx.coroutines.delay

enum class OvelaToastTone {
    Info,
    Success,
    Warning,
    Danger
}

@Immutable
data class OvelaToastMessage(
    val id: Long,
    val text: String,
    val tone: OvelaToastTone = OvelaToastTone.Info,
    val durationMs: Long = 2400L
)

class OvelaToastHostState {
    private var nextId = 1L
    var current by mutableStateOf<OvelaToastMessage?>(null)
        private set

    fun show(
        text: String,
        tone: OvelaToastTone = OvelaToastTone.Info,
        durationMs: Long = 2400L
    ) {
        current = OvelaToastMessage(
            id = nextId++,
            text = text,
            tone = tone,
            durationMs = durationMs
        )
    }

    fun dismiss() {
        current = null
    }
}

val LocalOvelaToastHost = staticCompositionLocalOf<OvelaToastHostState?> { null }

@Composable
fun OvelaToastHost(
    state: OvelaToastHostState,
    modifier: Modifier = Modifier
) {
    val toast = state.current
    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(toast.durationMs)
            if (state.current?.id == toast.id) {
                state.dismiss()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .padding(
                bottom = 80.dp,
                start = OvelaTheme.spacing.md,
                end = OvelaTheme.spacing.md
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            if (toast != null) {
                val colors = OvelaTheme.colors
                val shape = OvelaTheme.shapes.sm
                val (icon, tint) = when (toast.tone) {
                    OvelaToastTone.Info -> Icons.Rounded.Info to colors.info
                    OvelaToastTone.Success -> Icons.Rounded.CheckCircle to colors.success
                    OvelaToastTone.Warning -> Icons.Rounded.WarningAmber to colors.warning
                    OvelaToastTone.Danger -> Icons.Rounded.ErrorOutline to colors.danger
                }
                Row(
                    modifier = Modifier
                        .clip(shape)
                        .background(colors.floating.copy(alpha = 0.84f))
                        .border(OvelaTheme.glass.borderWidth, colors.borderRegular, shape)
                        .padding(horizontal = OvelaTheme.spacing.md, vertical = OvelaTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = toast.text,
                        color = colors.textPrimary,
                        style = OvelaTheme.typography.label
                    )
                }
            }
        }
    }
}
