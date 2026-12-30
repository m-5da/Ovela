package dev.ovela.showcase

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import dev.ovela.ui.backdrop.OvelaBackdropSource
import dev.ovela.ui.components.LocalOvelaToastHost
import dev.ovela.ui.components.OvelaBottomBar
import dev.ovela.ui.components.OvelaBottomSheet
import dev.ovela.ui.components.OvelaButton
import dev.ovela.ui.components.OvelaButtonVariant
import dev.ovela.ui.components.OvelaCard
import dev.ovela.ui.components.OvelaChip
import dev.ovela.ui.components.OvelaCollapsibleCard
import dev.ovela.ui.components.OvelaDialog
import dev.ovela.ui.components.OvelaDialogAction
import dev.ovela.ui.components.OvelaDivider
import dev.ovela.ui.components.OvelaEmptyState
import dev.ovela.ui.components.OvelaFastScrollHelper
import dev.ovela.ui.components.OvelaFastScrollOverlay
import dev.ovela.ui.components.OvelaIconButton
import dev.ovela.ui.components.OvelaListItem
import dev.ovela.ui.components.OvelaNavItem
import dev.ovela.ui.components.OvelaProgressBar
import dev.ovela.ui.components.OvelaRailItem
import dev.ovela.ui.components.OvelaRailNav
import dev.ovela.ui.components.OvelaRootContainer
import dev.ovela.ui.components.OvelaScrollPage
import dev.ovela.ui.components.OvelaSectionHeader
import dev.ovela.ui.components.OvelaSegmentedControl
import dev.ovela.ui.components.OvelaSheetTitleVisibility
import dev.ovela.ui.components.OvelaSlider
import dev.ovela.ui.components.OvelaStatusBadge
import dev.ovela.ui.components.OvelaStatusTone
import dev.ovela.ui.components.OvelaSurfaceTone
import dev.ovela.ui.components.OvelaSwitch
import dev.ovela.ui.components.OvelaTextField
import dev.ovela.ui.components.OvelaToastTone
import dev.ovela.ui.components.OvelaTopBar
import dev.ovela.ui.components.OvelaTopScrollBehavior
import dev.ovela.ui.components.SyncOvelaCollapsibleHeaderWithScroll
import dev.ovela.ui.components.rememberOvelaCollapsibleHeaderState
import dev.ovela.ui.theme.OvelaTheme
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OvelaShowcaseApp()
        }
    }
}

private enum class BackdropPreset(val label: String) {
    ImageArtwork("Pre-Blur Art"),
    GradientMidnight("Midnight"),
    GradientSunset("Sunset"),
    ColorIndigo("Indigo"),
    ColorTeal("Teal"),
    ColorBurgundy("Burgundy"),
    PureBlack("Black")
}

private fun createSampleArtworkBitmap(): Bitmap {
    val size = 256
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color(0xFF4B474A).toArgb())

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = RadialGradient(
        size * 0.25f, size * 0.25f, size * 0.72f,
        intArrayOf(Color(0xFF7B86A8).toArgb(), Color.Transparent.toArgb()),
        null, Shader.TileMode.CLAMP
    )
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

    paint.shader = RadialGradient(
        size * 0.8f, size * 0.35f, size * 0.68f,
        intArrayOf(Color(0xFFC49E8E).toArgb(), Color.Transparent.toArgb()),
        null, Shader.TileMode.CLAMP
    )
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

    paint.shader = RadialGradient(
        size * 0.5f, size * 0.85f, size * 0.68f,
        intArrayOf(Color(0xFF6B8A88).toArgb(), Color.Transparent.toArgb()),
        null, Shader.TileMode.CLAMP
    )
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
    return bmp
}

@Composable
private fun OvelaShowcaseApp() {
    var selectedTab by remember { mutableStateOf("theme") }
    var backdropPreset by remember { mutableStateOf(BackdropPreset.ImageArtwork) }
    var solidAmbientGlow by remember { mutableStateOf(true) }
    var showBottomBarLabels by remember { mutableStateOf(false) }
    var collapsibleHeaderEnabled by remember { mutableStateOf(true) }
    val topScrollBehavior = if (collapsibleHeaderEnabled) {
        OvelaTopScrollBehavior.CollapsibleHeader
    } else {
        OvelaTopScrollBehavior.InlineHeader
    }
    val sampleArtwork = remember { createSampleArtworkBitmap() }

    val backdropSource: OvelaBackdropSource = remember(backdropPreset, solidAmbientGlow) {
        when (backdropPreset) {
            BackdropPreset.ImageArtwork -> OvelaBackdropSource.Bitmap(
                bitmap = sampleArtwork,
                cacheKey = "showcase_sample_art_v2"
            )
            BackdropPreset.GradientMidnight -> OvelaBackdropSource.Gradient(
                colors = listOf(Color(0xFF172554), Color(0xFF1E1B4B), Color(0xFF0F172A)),
                angleDegrees = 135f
            )
            BackdropPreset.GradientSunset -> OvelaBackdropSource.Gradient(
                colors = listOf(Color(0xFF7C2D12), Color(0xFF701A3E), Color(0xFF18181B)),
                angleDegrees = 150f
            )
            BackdropPreset.ColorIndigo -> OvelaBackdropSource.SolidColor(
                color = Color(0xFF283593),
                ambientGlow = solidAmbientGlow
            )
            BackdropPreset.ColorTeal -> OvelaBackdropSource.SolidColor(
                color = Color(0xFF0F4C5C),
                ambientGlow = solidAmbientGlow
            )
            BackdropPreset.ColorBurgundy -> OvelaBackdropSource.SolidColor(
                color = Color(0xFF6A1B4D),
                ambientGlow = solidAmbientGlow
            )
            BackdropPreset.PureBlack -> OvelaBackdropSource.None
        }
    }

    val navItems = remember {
        listOf(
            OvelaNavItem("theme", "Theme", Icons.Rounded.Palette),
            OvelaNavItem("forms", "Forms", Icons.Rounded.Tune),
            OvelaNavItem("overlays", "Overlays", Icons.Rounded.Layers),
            OvelaNavItem("scroll", "Scroll", Icons.Rounded.ViewAgenda)
        )
    }

    OvelaTheme {
        OvelaRootContainer(backdropSource = backdropSource) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    "theme" -> ThemeAndBackdropTab(
                        selectedPreset = backdropPreset,
                        onSelectPreset = { backdropPreset = it },
                        solidAmbientGlow = solidAmbientGlow,
                        onToggleAmbientGlow = { solidAmbientGlow = it },
                        showBottomBarLabels = showBottomBarLabels,
                        onToggleBottomBarLabels = { showBottomBarLabels = it },
                        collapsibleHeaderEnabled = collapsibleHeaderEnabled,
                        onToggleCollapsibleHeader = { collapsibleHeaderEnabled = it },
                        topScrollBehavior = topScrollBehavior
                    )
                    "forms" -> FormsAndControlsTab(
                        collapsibleHeaderEnabled = collapsibleHeaderEnabled,
                        topScrollBehavior = topScrollBehavior
                    )
                    "overlays" -> SurfacesAndOverlaysTab(
                        collapsibleHeaderEnabled = collapsibleHeaderEnabled,
                        topScrollBehavior = topScrollBehavior
                    )
                    "scroll" -> ScrollAndMotionTab(
                        collapsibleHeaderEnabled = collapsibleHeaderEnabled,
                        topScrollBehavior = topScrollBehavior
                    )
                }

                OvelaBottomBar(
                    items = navItems,
                    selectedId = selectedTab,
                    onSelect = { selectedTab = it.id },
                    showLabels = showBottomBarLabels,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeAndBackdropTab(
    selectedPreset: BackdropPreset,
    onSelectPreset: (BackdropPreset) -> Unit,
    solidAmbientGlow: Boolean,
    onToggleAmbientGlow: (Boolean) -> Unit,
    showBottomBarLabels: Boolean,
    onToggleBottomBarLabels: (Boolean) -> Unit,
    collapsibleHeaderEnabled: Boolean,
    onToggleCollapsibleHeader: (Boolean) -> Unit,
    topScrollBehavior: OvelaTopScrollBehavior
) {
    val toast = LocalOvelaToastHost.current
    val headerState = rememberOvelaCollapsibleHeaderState()
    val scrollState = rememberScrollState()
    SyncOvelaCollapsibleHeaderWithScroll(
        headerState = if (collapsibleHeaderEnabled) headerState else null,
        scrollState = scrollState
    )
    var engineCardExpanded by remember { mutableStateOf(true) }
    var engineEnabled by remember { mutableStateOf(true) }
    var selectedMode by remember { mutableStateOf("Standard") }
    var intensity by remember { mutableFloatStateOf(0.85f) }
    var selectedSection by remember { mutableStateOf("all") }
    val railItems = remember {
        listOf(
            OvelaRailItem("all", "All"),
            OvelaRailItem("backdrop", "Backdrop"),
            OvelaRailItem("collapsible", "Collapsible Card"),
            OvelaRailItem("typography", "Typography")
        )
    }
    LaunchedEffect(selectedSection) {
        scrollState.scrollTo(0)
    }

    OvelaScrollPage(
        headerState = headerState,
        isContentScrolled = { scrollState.value > 0 },
        topScrollBehavior = topScrollBehavior,
        railContent = {
            OvelaRailNav(
                items = railItems,
                selectedId = selectedSection,
                onSelect = { selectedSection = it.id }
            )
        },
        header = {
            OvelaTopBar(
                title = "Ovela",
                subtitle = "Monochrome Glass UI · Android",
                applyStatusBarPadding = false
            )
        }
    ) { inlineHeader ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 112.dp)
        ) {
            inlineHeader?.invoke()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OvelaTheme.spacing.md)
                    .padding(top = OvelaTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.md)
            ) {
            if (selectedSection == "all" || selectedSection == "backdrop") {
            OvelaCard {
                OvelaSectionHeader(title = "Backdrop Source (Image / Gradient / Solid Color)")
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)
                ) {
                    BackdropPreset.entries.forEach { preset ->
                        OvelaChip(
                            label = preset.label,
                            selected = selectedPreset == preset,
                            onClick = { onSelectPreset(preset) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                OvelaListItem(
                    title = "Solid Color Ambient Glow",
                    subtitle = "Subtle radial depth on solid color backdrops",
                    glassContainer = true,
                    trailing = {
                        OvelaSwitch(
                            checked = solidAmbientGlow,
                            onCheckedChange = onToggleAmbientGlow
                        )
                    }
                )
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
                OvelaListItem(
                    title = "Bottom Bar Labels",
                    subtitle = "Toggle icon-only (CLARO) vs icon + label",
                    glassContainer = true,
                    trailing = {
                        OvelaSwitch(
                            checked = showBottomBarLabels,
                            onCheckedChange = onToggleBottomBarLabels
                        )
                    }
                )
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
                OvelaListItem(
                    title = "Collapsible Header",
                    subtitle = "ON: Header blur-collapses · OFF: Content blurs before safe area",
                    glassContainer = true,
                    trailing = {
                        OvelaSwitch(
                            checked = collapsibleHeaderEnabled,
                            onCheckedChange = onToggleCollapsibleHeader
                        )
                    }
                )
            }
            }

            if (selectedSection == "all" || selectedSection == "collapsible") {
            OvelaCollapsibleCard(
                title = "Collapsible Glass Card",
                expanded = engineCardExpanded,
                onToggleExpanded = { engineCardExpanded = !engineCardExpanded },
                badge = {
                    OvelaStatusBadge(
                        tone = if (engineEnabled) OvelaStatusTone.Active else OvelaStatusTone.Standby,
                        label = if (engineEnabled) "${(intensity * 100).roundToInt()}%" else null
                    )
                }
            ) {
                OvelaListItem(
                    title = "Enable Module",
                    glassContainer = true,
                    trailing = {
                        OvelaSwitch(
                            checked = engineEnabled,
                            onCheckedChange = { engineEnabled = it }
                        )
                    },
                    onClick = { engineEnabled = !engineEnabled }
                )

                OvelaSegmentedControl(
                    options = listOf("Standard", "Custom", "Direct"),
                    selected = selectedMode,
                    onSelect = { selectedMode = it },
                    labelProvider = { it }
                )

                Column(verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Intensity (touch to expand)", style = OvelaTheme.typography.caption, color = OvelaTheme.colors.textMuted)
                        Text("${(intensity * 100).roundToInt()}%", style = OvelaTheme.typography.label)
                    }
                    OvelaSlider(value = intensity, onValueChange = { intensity = it })
                }
            }
            }

            if (selectedSection == "all" || selectedSection == "typography") {
            OvelaCard {
                OvelaSectionHeader(title = "Typography Scale")
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                Column(verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.md)) {
                    Text("Display 34sp", style = OvelaTheme.typography.display)
                    Text("Headline 20sp", style = OvelaTheme.typography.headline)
                    Text("Title 18sp", style = OvelaTheme.typography.title)
                    Text("Subtitle 15sp", style = OvelaTheme.typography.subtitle)
                    Text(
                        "Body 14sp — Crisp monochrome readability on glass",
                        style = OvelaTheme.typography.body,
                        color = OvelaTheme.colors.textSecondary
                    )
                    Text(
                        "Caption 12sp — Secondary metadata and descriptions",
                        style = OvelaTheme.typography.caption,
                        color = OvelaTheme.colors.textMuted
                    )
                }
            }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormsAndControlsTab(
    collapsibleHeaderEnabled: Boolean,
    topScrollBehavior: OvelaTopScrollBehavior
) {
    val toast = LocalOvelaToastHost.current
    val headerState = rememberOvelaCollapsibleHeaderState()
    val scrollState = rememberScrollState()
    SyncOvelaCollapsibleHeaderWithScroll(
        headerState = if (collapsibleHeaderEnabled) headerState else null,
        scrollState = scrollState
    )
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var profileName by remember { mutableStateOf("Ovela Workspace") }
    var errorField by remember { mutableStateOf("invalid@") }
    var notes by remember { mutableStateOf("") }

    var switchA by remember { mutableStateOf(true) }
    var switchB by remember { mutableStateOf(false) }
    var sliderVal by remember { mutableFloatStateOf(0.65f) }
    var selectedSegment by remember { mutableStateOf("Android") }
    var selectedSection by remember { mutableStateOf("all") }
    val railItems = remember {
        listOf(
            OvelaRailItem("all", "All"),
            OvelaRailItem("inputs", "Text Fields"),
            OvelaRailItem("buttons", "Buttons"),
            OvelaRailItem("controls", "Controls")
        )
    }
    LaunchedEffect(selectedSection) {
        scrollState.scrollTo(0)
    }

    OvelaScrollPage(
        headerState = headerState,
        isContentScrolled = { scrollState.value > 0 },
        topScrollBehavior = topScrollBehavior,
        railContent = {
            OvelaRailNav(
                items = railItems,
                selectedId = selectedSection,
                onSelect = { selectedSection = it.id }
            )
        },
        header = {
            OvelaTopBar(
                title = "Forms",
                subtitle = "AutoEQ-style inputs & controls",
                applyStatusBarPadding = false
            )
        }
    ) { inlineHeader ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 112.dp)
        ) {
            inlineHeader?.invoke()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OvelaTheme.spacing.md)
                    .padding(top = OvelaTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.md)
            ) {
            if (selectedSection == "all" || selectedSection == "inputs") {
            OvelaCard {
                OvelaSectionHeader(title = "Text Fields (AutoEQ Style)")
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OvelaTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search presets or models...",
                        leadingIcon = Icons.Rounded.Search,
                        isBusy = isSearching,
                        modifier = Modifier.weight(1f)
                    )
                    OvelaIconButton(
                        icon = Icons.Rounded.Folder,
                        contentDescription = "Browse local files",
                        onClick = { toast?.show("Local file picker tapped", OvelaToastTone.Info) }
                    )
                }

                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                OvelaListItem(
                    title = "Simulate busy spinner",
                    glassContainer = true,
                    trailing = { OvelaSwitch(checked = isSearching, onCheckedChange = { isSearching = it }) }
                )

                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                OvelaTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    label = "Display Name",
                    placeholder = "Enter a name",
                    supportingText = "Shared across Android, Gio desktop, and Web."
                )

                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                OvelaTextField(
                    value = errorField,
                    onValueChange = { errorField = it },
                    label = "Validation Error State",
                    isError = !errorField.contains("."),
                    supportingText = if (!errorField.contains(".")) "Please enter a valid domain." else "Valid!"
                )

                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                OvelaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Multiline Note",
                    placeholder = "Write multi-line text here...",
                    singleLine = false,
                    maxLines = 4
                )
            }
            }

            if (selectedSection == "all" || selectedSection == "buttons") {
            OvelaCard {
                OvelaSectionHeader(title = "Buttons")
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)
                ) {
                    OvelaButton(
                        text = "Primary",
                        variant = OvelaButtonVariant.Primary,
                        onClick = { toast?.show("Primary tapped", OvelaToastTone.Success) }
                    )
                    OvelaButton(
                        text = "Tonal Glass",
                        variant = OvelaButtonVariant.Tonal,
                        onClick = { toast?.show("Tonal tapped", OvelaToastTone.Info) }
                    )
                    OvelaButton(
                        text = "Secondary",
                        variant = OvelaButtonVariant.Secondary,
                        onClick = { toast?.show("Secondary tapped", OvelaToastTone.Info) }
                    )
                    OvelaButton(
                        text = "Ghost",
                        variant = OvelaButtonVariant.Ghost,
                        onClick = { toast?.show("Ghost tapped", OvelaToastTone.Info) }
                    )
                    OvelaButton(
                        text = "Delete",
                        variant = OvelaButtonVariant.Danger,
                        onClick = { toast?.show("Danger action", OvelaToastTone.Danger) }
                    )
                    OvelaButton(
                        text = "Loading",
                        variant = OvelaButtonVariant.Tonal,
                        loading = true,
                        onClick = {}
                    )
                }
            }
            }

            if (selectedSection == "all" || selectedSection == "controls") {
            OvelaCard {
                OvelaSectionHeader(title = "Segmented Control, Switches & Slider")
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                OvelaSegmentedControl(
                    options = listOf("Android", "Go / Gio", "Web"),
                    selected = selectedSegment,
                    onSelect = { selectedSegment = it },
                    labelProvider = { it }
                )
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                OvelaListItem(
                    title = "GPU Pre-Blur Cache",
                    subtitle = "24 MiB LRU byte budget",
                    glassContainer = true,
                    trailing = { OvelaSwitch(checked = switchA, onCheckedChange = { switchA = it }) }
                )
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
                OvelaListItem(
                    title = "Reduce Motion",
                    subtitle = "Fallback to minimal fades",
                    glassContainer = true,
                    trailing = { OvelaSwitch(checked = switchB, onCheckedChange = { switchB = it }) }
                )
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                Column(verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tactile Slider (2dp → 8dp)", style = OvelaTheme.typography.caption, color = OvelaTheme.colors.textMuted)
                        Text("${(sliderVal * 100).roundToInt()}%", style = OvelaTheme.typography.label)
                    }
                    OvelaSlider(value = sliderVal, onValueChange = { sliderVal = it })
                }
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
                OvelaProgressBar(progress = sliderVal)
            }
            }
            }
        }
    }
}

private enum class DemoSheetType {
    SearchSelect,
    FormEditor,
    ActionMenu,
    FullControls
}

@Composable
private fun SurfacesAndOverlaysTab(
    collapsibleHeaderEnabled: Boolean,
    topScrollBehavior: OvelaTopScrollBehavior
) {
    val toast = LocalOvelaToastHost.current
    val headerState = rememberOvelaCollapsibleHeaderState()
    val scrollState = rememberScrollState()
    SyncOvelaCollapsibleHeaderWithScroll(
        headerState = if (collapsibleHeaderEnabled) headerState else null,
        scrollState = scrollState
    )
    var activeSheet by remember { mutableStateOf<DemoSheetType?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var sheetQuery by remember { mutableStateOf("") }
    var editorTitle by remember { mutableStateOf("Favorites") }
    var editorVisibility by remember { mutableStateOf("Private") }
    var editorPinned by remember { mutableStateOf(true) }
    var detailGain by remember { mutableFloatStateOf(0.72f) }
    var detailCardExpanded by remember { mutableStateOf(true) }
    var selectedSection by remember { mutableStateOf("all") }
    val railItems = remember {
        listOf(
            OvelaRailItem("all", "All"),
            OvelaRailItem("sheets", "Bottom Sheets"),
            OvelaRailItem("dialogs", "Dialogs & Toasts"),
            OvelaRailItem("surfaces", "Surfaces")
        )
    }
    LaunchedEffect(selectedSection) {
        scrollState.scrollTo(0)
    }

    val sheetItems = remember {
        listOf(
            "Sony WH-1000XM5",
            "Sennheiser HD 600",
            "Apple AirPods Pro 2",
            "Moondrop Blessing 3",
            "Audio-Technica ATH-M50x",
            "Focal Clear Mg",
            "Beyerdynamic DT 1990 Pro",
            "Shure SE846"
        )
    }

    OvelaScrollPage(
        headerState = headerState,
        isContentScrolled = { scrollState.value > 0 },
        topScrollBehavior = topScrollBehavior,
        railContent = {
            OvelaRailNav(
                items = railItems,
                selectedId = selectedSection,
                onSelect = { selectedSection = it.id }
            )
        },
        header = {
            OvelaTopBar(
                title = "Overlays",
                subtitle = "Sheets, Dialogs & Toasts",
                applyStatusBarPadding = false
            )
        }
    ) { inlineHeader ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 112.dp)
        ) {
            inlineHeader?.invoke()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OvelaTheme.spacing.md)
                    .padding(top = OvelaTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.md)
            ) {
            if (selectedSection == "all" || selectedSection == "sheets") {
            OvelaCard {
                OvelaSectionHeader(title = "Bottom Sheet Gallery")
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                Column(verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)) {
                    OvelaButton(
                        text = "1. Search & Select Sheet (List + Filter)",
                        variant = OvelaButtonVariant.Tonal,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeSheet = DemoSheetType.SearchSelect }
                    )
                    OvelaButton(
                        text = "2. Form & Editor Sheet (Inputs + Segment + Save)",
                        variant = OvelaButtonVariant.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeSheet = DemoSheetType.FormEditor }
                    )
                    OvelaButton(
                        text = "3. Quick Action Menu Sheet (Compact)",
                        variant = OvelaButtonVariant.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeSheet = DemoSheetType.ActionMenu }
                    )
                    OvelaButton(
                        text = "4. Full-Height Controls Sheet (86% Height)",
                        variant = OvelaButtonVariant.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeSheet = DemoSheetType.FullControls }
                    )
                }
            }
            }

            if (selectedSection == "all" || selectedSection == "dialogs") {
            OvelaCard {
                OvelaSectionHeader(title = "Dialogs & Toasts")
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.md))
                OvelaButton(
                    text = "Open OvelaDialog (CLARO #1C1C1E)",
                    variant = OvelaButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showDialog = true }
                )
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)
                ) {
                    OvelaButton(
                        text = "Info",
                        variant = OvelaButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { toast?.show("Synced design tokens", OvelaToastTone.Info) }
                    )
                    OvelaButton(
                        text = "Active",
                        variant = OvelaButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { toast?.show("Applied successfully", OvelaToastTone.Success) }
                    )
                    OvelaButton(
                        text = "Warn",
                        variant = OvelaButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { toast?.show("Standby mode active", OvelaToastTone.Warning) }
                    )
                }
            }
            }

            if (selectedSection == "all" || selectedSection == "surfaces") {
            OvelaCard(tone = OvelaSurfaceTone.Card) {
                Text("Card Surface (5% white · 10% border)", style = OvelaTheme.typography.subtitle)
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.xs))
                Text("CLARO's default ultra-light settings card.", style = OvelaTheme.typography.caption, color = OvelaTheme.colors.textMuted)
            }
            OvelaCard(tone = OvelaSurfaceTone.Regular) {
                Text("Regular Surface (8% white · 16% border)", style = OvelaTheme.typography.subtitle)
                Spacer(modifier = Modifier.height(OvelaTheme.spacing.xs))
                Text("Used for interactive inputs and secondary controls.", style = OvelaTheme.typography.caption, color = OvelaTheme.colors.textMuted)
            }

            OvelaCard(contentPadding = PaddingValues(vertical = OvelaTheme.spacing.sm, horizontal = OvelaTheme.spacing.sm)) {
                OvelaListItem(
                    title = "Notifications",
                    subtitle = "Floating pill toast preferences",
                    leadingIcon = Icons.Rounded.Notifications,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = OvelaTheme.colors.textPrimary.copy(alpha = 0.5f)
                        )
                    },
                    onClick = { toast?.show("Notifications tapped") }
                )
                OvelaDivider(modifier = Modifier.padding(horizontal = OvelaTheme.spacing.md))
                OvelaListItem(
                    title = "Language",
                    subtitle = "Korean · English",
                    leadingIcon = Icons.Rounded.Settings,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = OvelaTheme.colors.textPrimary.copy(alpha = 0.5f)
                        )
                    },
                    onClick = { toast?.show("Language tapped") }
                )
            }

            OvelaCard {
                OvelaEmptyState(
                    icon = Icons.Rounded.Inbox,
                    title = "Nothing here yet",
                    description = "Empty states stay calm and monochrome over the blurred glass backdrop.",
                    action = {
                        OvelaButton(
                            text = "Create Item",
                            variant = OvelaButtonVariant.Tonal,
                            onClick = { toast?.show("Created sample item", OvelaToastTone.Success) }
                        )
                    }
                )
            }
            }
            }
        }
    }

    when (activeSheet) {
        DemoSheetType.SearchSelect -> {
            OvelaBottomSheet(
                onDismissRequest = { activeSheet = null },
                minHeight = 340.dp,
                maxHeightFraction = 0.80f
            ) {
                val filtered = remember(sheetQuery) {
                    if (sheetQuery.isBlank()) sheetItems
                    else sheetItems.filter { it.contains(sheetQuery, ignoreCase = true) }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = OvelaTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)
                ) {
                    item {
                        OvelaSheetTitleVisibility {
                            Text(
                                text = "Search & Select",
                                style = OvelaTheme.typography.headline,
                                modifier = Modifier.padding(bottom = OvelaTheme.spacing.sm)
                            )
                        }
                    }
                    item {
                        OvelaTextField(
                            value = sheetQuery,
                            onValueChange = { sheetQuery = it },
                            placeholder = "Filter items inside sheet...",
                            leadingIcon = Icons.Rounded.Search,
                            modifier = Modifier.padding(bottom = OvelaTheme.spacing.sm)
                        )
                    }
                    items(filtered) { entry ->
                        OvelaListItem(
                            title = entry,
                            subtitle = "Tap to select or drag handle down to dismiss",
                            glassContainer = true,
                            onClick = {
                                toast?.show("Selected: $entry", OvelaToastTone.Success)
                                activeSheet = null
                            }
                        )
                    }
                }
            }
        }

        DemoSheetType.FormEditor -> {
            OvelaBottomSheet(
                onDismissRequest = { activeSheet = null },
                maxHeightFraction = 0.84f
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = OvelaTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.md)
                ) {
                    OvelaSheetTitleVisibility {
                        Text(
                            text = "Edit Collection",
                            style = OvelaTheme.typography.headline
                        )
                    }
                    OvelaTextField(
                        value = editorTitle,
                        onValueChange = { editorTitle = it },
                        label = "Collection Name",
                        placeholder = "Enter a name..."
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)) {
                        OvelaSectionHeader(title = "Visibility")
                        OvelaSegmentedControl(
                            options = listOf("Private", "Shared", "Public"),
                            selected = editorVisibility,
                            onSelect = { editorVisibility = it },
                            labelProvider = { it }
                        )
                    }
                    OvelaListItem(
                        title = "Pin to top",
                        subtitle = "Keep this collection visible at the top of library",
                        glassContainer = true,
                        trailing = {
                            OvelaSwitch(
                                checked = editorPinned,
                                onCheckedChange = { editorPinned = it }
                            )
                        },
                        onClick = { editorPinned = !editorPinned }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)
                    ) {
                        OvelaButton(
                            text = "Delete",
                            variant = OvelaButtonVariant.Danger,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                toast?.show("Deleted '$editorTitle'", OvelaToastTone.Danger)
                                activeSheet = null
                            }
                        )
                        OvelaButton(
                            text = "Save",
                            variant = OvelaButtonVariant.Primary,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                toast?.show("Saved '$editorTitle' ($editorVisibility)", OvelaToastTone.Success)
                                activeSheet = null
                            }
                        )
                    }
                }
            }
        }

        DemoSheetType.ActionMenu -> {
            OvelaBottomSheet(
                onDismissRequest = { activeSheet = null }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = OvelaTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.sm)
                ) {
                    OvelaSheetTitleVisibility {
                        Text(
                            text = "Quick Actions",
                            style = OvelaTheme.typography.headline,
                            modifier = Modifier.padding(bottom = OvelaTheme.spacing.xs)
                        )
                    }
                    OvelaListItem(
                        title = "Rename Item",
                        subtitle = "Change display title and metadata",
                        leadingIcon = Icons.Rounded.Edit,
                        glassContainer = true,
                        onClick = {
                            toast?.show("Rename selected")
                            activeSheet = null
                        }
                    )
                    OvelaListItem(
                        title = "Move to Folder",
                        subtitle = "Organize into a virtual collection",
                        leadingIcon = Icons.Rounded.Folder,
                        glassContainer = true,
                        onClick = {
                            toast?.show("Move selected")
                            activeSheet = null
                        }
                    )
                    OvelaListItem(
                        title = "Remove Permanently",
                        subtitle = "This action cannot be undone",
                        leadingIcon = Icons.Rounded.Delete,
                        leadingIconTint = OvelaTheme.colors.danger,
                        glassContainer = true,
                        onClick = {
                            toast?.show("Removed item", OvelaToastTone.Danger)
                            activeSheet = null
                        }
                    )
                }
            }
        }

        DemoSheetType.FullControls -> {
            OvelaBottomSheet(
                onDismissRequest = { activeSheet = null },
                fillHeightFraction = 0.86f
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = OvelaTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(OvelaTheme.spacing.md)
                ) {
                    OvelaSheetTitleVisibility {
                        Column {
                            Text(
                                text = "Full-Height Controls",
                                style = OvelaTheme.typography.headline
                            )
                            Text(
                                text = "86% fixed-height sheet with nested scrollable cards & sliders",
                                style = OvelaTheme.typography.caption,
                                color = OvelaTheme.colors.textMuted
                            )
                        }
                    }
                    OvelaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Output Level", style = OvelaTheme.typography.subtitle)
                            Text("${(detailGain * 100).roundToInt()}%", style = OvelaTheme.typography.label)
                        }
                        Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
                        OvelaSlider(value = detailGain, onValueChange = { detailGain = it })
                        Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
                        OvelaProgressBar(progress = detailGain)
                    }
                    OvelaCollapsibleCard(
                        title = "Nested Collapsible Card",
                        expanded = detailCardExpanded,
                        onToggleExpanded = { detailCardExpanded = !detailCardExpanded },
                        badge = { OvelaStatusBadge(OvelaStatusTone.Active, "Live") }
                    ) {
                        Text(
                            text = "Cards, switches, and inputs compose cleanly inside fixed-height Ovela sheets.",
                            style = OvelaTheme.typography.body,
                            color = OvelaTheme.colors.textSecondary
                        )
                        OvelaButton(
                            text = "Apply Changes",
                            variant = OvelaButtonVariant.Tonal,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                toast?.show("Applied sheet controls", OvelaToastTone.Success)
                                activeSheet = null
                            }
                        )
                    }
                }
            }
        }

        null -> Unit
    }

    if (showDialog) {
        OvelaDialog(
            onDismissRequest = { showDialog = false },
            title = "Remove Folder?",
            description = "Matches CLARO's restrained #1C1C1E dialog with hairline border and crisp right-aligned text actions.",
            actions = {
                OvelaDialogAction(
                    text = "Cancel",
                    color = OvelaTheme.colors.textSecondary,
                    emphasized = false,
                    onClick = { showDialog = false }
                )
                Spacer(modifier = Modifier.width(OvelaTheme.spacing.sm))
                OvelaDialogAction(
                    text = "Delete",
                    color = OvelaTheme.colors.danger,
                    onClick = {
                        showDialog = false
                        toast?.show("Deleted item", OvelaToastTone.Danger)
                    }
                )
            }
        )
    }
}

@Composable
private fun ScrollAndMotionTab(
    collapsibleHeaderEnabled: Boolean,
    topScrollBehavior: OvelaTopScrollBehavior
) {
    val headerState = rememberOvelaCollapsibleHeaderState()
    val listState = rememberLazyListState()
    SyncOvelaCollapsibleHeaderWithScroll(
        headerState = if (collapsibleHeaderEnabled) headerState else null,
        listState = listState
    )

    val sampleEntries = remember {
        listOf(
            "가을 아침", "겨울 바다", "고래의 꿈", "기억의 습작",
            "나비효과", "낮달", "너의 의미", "노을",
            "다섯 번째 계절", "달빛", "도시의 밤", "들꽃",
            "라일락", "레몬트리", "로망스",
            "마음", "먼지", "무지개", "물결",
            "바람이 불어오는 곳", "밤편지", "별빛", "봄날",
            "사계", "새벽녘", "소나기", "숲속의 오두막",
            "아침 이슬", "안개", "여름밤", "은하수",
            "잔향", "정원", "조각구름", "지평선",
            "차향", "초록빛", "추억",
            "파도", "푸른 밤", "하늘", "호수",
            "Amber Glow", "Aurora Borealis", "Crystal Pane", "Deep Indigo",
            "Emerald Mist", "Frost Veil", "Glass Horizon", "Lunar Drift",
            "Midnight Echo", "Nebula Soft", "Ovela Motion", "Prism Light",
            "Quiet Surface", "Radiant Blur", "Silver Thread", "Tactile Spring",
            "Velvet Night", "Whisper Glass", "Zenith Calm"
        )
    }

    var selectedSection by remember { mutableStateOf("all") }
    val railItems = remember {
        listOf(
            OvelaRailItem("all", "All"),
            OvelaRailItem("korean", "Korean"),
            OvelaRailItem("english", "English")
        )
    }
    val filteredEntries = remember(sampleEntries, selectedSection) {
        when (selectedSection) {
            "korean" -> sampleEntries.filter { it.first() >= '\uAC00' }
            "english" -> sampleEntries.filter { it.first() < '\uAC00' }
            else -> sampleEntries
        }
    }
    LaunchedEffect(selectedSection) {
        listState.scrollToItem(0)
    }

    OvelaScrollPage(
        headerState = headerState,
        isContentScrolled = {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        },
        topScrollBehavior = topScrollBehavior,
        railContent = {
            OvelaRailNav(
                items = railItems,
                selectedId = selectedSection,
                onSelect = { selectedSection = it.id }
            )
        },
        header = {
            OvelaTopBar(
                title = "Scroll",
                subtitle = "FastScroll & top-edge motion",
                applyStatusBarPadding = false
            )
        }
    ) { inlineHeader ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = if (inlineHeader == null) OvelaTheme.spacing.sm else 0.dp,
                bottom = 112.dp
            )
        ) {
            if (inlineHeader != null) {
                item(key = "inline_header") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        inlineHeader()
                        Spacer(modifier = Modifier.height(OvelaTheme.spacing.sm))
                    }
                }
            }
            items(filteredEntries) { label ->
                OvelaCard(
                    tone = OvelaSurfaceTone.Card,
                    contentPadding = PaddingValues(
                        horizontal = OvelaTheme.spacing.md,
                        vertical = OvelaTheme.spacing.md
                    ),
                    modifier = Modifier.padding(
                        start = OvelaTheme.spacing.md,
                        end = OvelaTheme.spacing.lg,
                        bottom = OvelaTheme.spacing.sm
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = label, style = OvelaTheme.typography.subtitle)
                        Text(
                            text = OvelaFastScrollHelper.sectionLabelFor(label),
                            style = OvelaTheme.typography.caption,
                            color = OvelaTheme.colors.textMuted
                        )
                    }
                }
            }
        }

        OvelaFastScrollOverlay(
            listState = listState,
            itemCount = filteredEntries.size,
            sectionLabelProvider = { idx ->
                filteredEntries.getOrNull(idx)?.let { OvelaFastScrollHelper.sectionLabelFor(it) } ?: ""
            },
            bottomPadding = 112.dp
        )
    }
}
