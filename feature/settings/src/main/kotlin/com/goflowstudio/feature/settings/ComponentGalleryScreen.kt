package com.goflowstudio.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.brand.BrandMark
import com.goflowstudio.core.designsystem.brand.BrandWordmark
import com.goflowstudio.core.designsystem.component.GlassBanner
import com.goflowstudio.core.designsystem.component.GlassBottomSheet
import com.goflowstudio.core.designsystem.component.GlassButton
import com.goflowstudio.core.designsystem.component.GlassSlideToAction
import com.goflowstudio.core.designsystem.component.GlassButtonStyle
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassChip
import com.goflowstudio.core.designsystem.component.GlassDialog
import com.goflowstudio.core.designsystem.component.GlassDivider
import com.goflowstudio.core.designsystem.component.GlassEmptyState
import com.goflowstudio.core.designsystem.component.GlassErrorState
import com.goflowstudio.core.designsystem.component.GlassFloatingActionButton
import com.goflowstudio.core.designsystem.component.GlassIconButton
import com.goflowstudio.core.designsystem.component.GlassIconButtonStyle
import com.goflowstudio.core.designsystem.component.GlassImageCard
import com.goflowstudio.core.designsystem.component.GlassLoadingState
import com.goflowstudio.core.designsystem.component.GlassProgressIndicator
import com.goflowstudio.core.designsystem.component.GlassScreen
import com.goflowstudio.core.designsystem.component.GlassSectionHeader
import com.goflowstudio.core.designsystem.component.GlassSegmentedControl
import com.goflowstudio.core.designsystem.component.GlassSettingsItem
import com.goflowstudio.core.designsystem.component.GlassSpinner
import com.goflowstudio.core.designsystem.component.GlassStatusIndicator
import com.goflowstudio.core.designsystem.component.GlassStatusRow
import com.goflowstudio.core.designsystem.component.GlassTextField
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.component.GlassVideoCard
import com.goflowstudio.core.designsystem.component.SheetParagraph
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.StatusKind

/**
 * Every design-system component in one scrollable page, with sample content, for visual review
 * and screenshot tests. Reached from Settings → About.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComponentGalleryScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = GoFlowTheme.spacing
    val pad = Modifier.padding(horizontal = spacing.screen)
    var chip by rememberSaveable { mutableStateOf("Featured") }
    var segment by rememberSaveable { mutableStateOf("Auto") }
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var taps by rememberSaveable { mutableStateOf(0) }
    val text = rememberTextFieldState()

    GlassScreen(
        modifier = modifier,
        bottomPadding = spacing.xxl,
        testTag = "gallery_list",
        topBar = { scroll ->
            GlassTopBar(
                scrolled = scroll.scrolled,
                title = "Component gallery",
                navigationIcon = { GlassIconButton(GoFlowIcons.ArrowLeft, contentDescription = "Back", onClick = onBack) },
            )
        },
    ) {
        item {
            Text(
                "Sample content for review. Buttons here only change this page.",
                style = GoFlowTheme.typography.body,
                color = GoFlowTheme.colors.textSecondary,
                modifier = pad.padding(top = spacing.sm),
            )
        }
        section("Brand", pad) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = 56.dp)
                BrandMark(size = 36.dp)
                BrandWordmark()
            }
        }
        section("Buttons", pad) {
            GlassButton("Primary action", onClick = { taps++ }, leadingIcon = GoFlowIcons.SparkleFilled, modifier = Modifier.fillMaxWidth())
            GlassButton("Secondary action", onClick = { taps++ }, style = GlassButtonStyle.Secondary, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton("Ghost", onClick = { taps++ }, style = GlassButtonStyle.Ghost)
                GlassButton("Disabled", onClick = {}, enabled = false)
                GlassButton("Saving", onClick = {}, loading = true, style = GlassButtonStyle.Secondary)
            }
            Text("Taps on this page: $taps", style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary)
            GlassSlideToAction("Slide to count a tap", onComplete = { taps++ })
        }
        section("Icon buttons and floating action button", pad) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(GoFlowIcons.Plus, "Add", onClick = { taps++ })
                GlassIconButton(GoFlowIcons.Mic, "Voice", onClick = { taps++ })
                GlassIconButton(GoFlowIcons.SparkleFilled, "Generate", onClick = { taps++ }, style = GlassIconButtonStyle.Primary)
                GlassIconButton(GoFlowIcons.More, "More", onClick = { taps++ }, style = GlassIconButtonStyle.Plain)
                GlassIconButton(GoFlowIcons.Bell, "Disabled", onClick = {}, enabled = false, showBadge = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassFloatingActionButton(GoFlowIcons.SparkleFilled, "Generate", onClick = { taps++ })
                GlassFloatingActionButton(GoFlowIcons.Plus, "New scene", onClick = { taps++ }, text = "New scene")
            }
        }
        section("Chips and segmented control", pad) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Featured", "Recent", "Saved").forEach { GlassChip(it, selected = chip == it, onClick = { chip = it }) }
            }
            GlassSegmentedControl(listOf("Auto", "On", "Off"), selected = segment, onSelect = { segment = it }, label = { it })
        }
        section("Text field", pad) {
            GlassTextField(text, placeholder = "Describe a scene…", leadingIcon = GoFlowIcons.Sparkle, modifier = Modifier.fillMaxWidth())
        }
        section("Status indicators and rows", pad) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusKind.entries.forEach { GlassStatusIndicator(it) }
            }
            GlassCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                GlassStatusRow(
                    title = "Status row",
                    kind = StatusKind.NotConfigured,
                    detail = "The detail runs under the title and status, across the whole row.",
                    icon = GoFlowIcons.Cloud,
                    onClick = { taps++ },
                    onClickLabel = "Show details",
                )
                GlassDivider()
                GlassStatusRow(
                    title = "Overall verdict",
                    kind = StatusKind.NotReady,
                    detail = "Emphasised, for a summary such as Production ready.",
                    emphasised = true,
                )
            }
        }
        section("Progress", pad) {
            GlassProgressIndicator(progress = 0.62f)
            GlassProgressIndicator(progress = null)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GlassSpinner()
                GlassSpinner(size = 18.dp)
            }
        }
        section("Cards", pad) {
            GlassCard(onClick = { taps++ }) {
                Text("Glass card", style = GoFlowTheme.typography.titleSmall)
                Text("Tap me: cards respond with a soft press.", style = GoFlowTheme.typography.body, color = GoFlowTheme.colors.textSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassImageCard("Sample image", subtitle = "Placeholder art", modifier = Modifier.weight(1f), onClick = { taps++ })
                GlassImageCard("Another image", subtitle = "4:5", aspectRatio = 0.8f, modifier = Modifier.weight(1f))
            }
            GlassVideoCard("Sample clip", subtitle = "Placeholder art", durationLabel = "00:12", onClick = { taps++ })
        }
        section("Section header and settings items", pad) {
            GlassSectionHeader("Section title", supportingText = "Supporting text", actionLabel = "Action", actionIcon = GoFlowIcons.Refresh, onAction = { taps++ })
            GlassCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                GlassSettingsItem("Clickable item", subtitle = "With chevron", icon = GoFlowIcons.Settings, onClick = { taps++ })
                GlassDivider()
                GlassSettingsItem("Disabled item", subtitle = "Clearly dimmed", icon = GoFlowIcons.Lock, enabled = false, onClick = {})
            }
        }
        section("States", pad) {
            GlassCard { GlassEmptyState(GoFlowIcons.Folder, "Empty state", "Explains why it is empty and what will fill it.") }
            GlassCard { GlassLoadingState("Loading state…") }
            GlassCard { GlassErrorState("Error state", "Says what went wrong and offers a retry.", onRetry = { taps++ }) }
            GlassBanner(GoFlowIcons.CloudOff, "Banner", "For conditions that affect the whole screen.")
        }
        section("Dialog and bottom sheet", pad) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton("Open dialog", onClick = { showDialog = true }, style = GlassButtonStyle.Secondary, modifier = Modifier.weight(1f))
                GlassButton("Open sheet", onClick = { showSheet = true }, style = GlassButtonStyle.Secondary, modifier = Modifier.weight(1f))
            }
        }
        section("Icons", pad) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GalleryIcons.forEach { (name, icon) -> IconCell(name, icon) }
            }
        }
    }

    if (showDialog) {
        GlassDialog(
            onDismissRequest = { showDialog = false },
            title = "Glass dialog",
            message = "Used for decisions that need a confirmation.",
            confirmText = "OK",
            onConfirm = { showDialog = false },
            icon = GoFlowIcons.Info,
        )
    }
    if (showSheet) {
        GlassBottomSheet(onDismissRequest = { showSheet = false }, title = "Glass bottom sheet") {
            SheetParagraph("Sheets hold details and short flows. Swipe down, tap outside or use the close button.")
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: String,
    pad: Modifier,
    content: @Composable () -> Unit,
) {
    item(key = "section_$title") {
        Column(pad.padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title.uppercase(), style = GoFlowTheme.typography.overline, color = GoFlowTheme.colors.textSecondary)
            content()
        }
    }
}

@Composable
private fun IconCell(name: String, icon: ImageVector) {
    Column(Modifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp), tint = GoFlowTheme.colors.textPrimary)
        Text(name, style = GoFlowTheme.typography.labelSmall.copy(fontSize = GoFlowTheme.typography.overline.fontSize), color = GoFlowTheme.colors.textSecondary, textAlign = TextAlign.Center, maxLines = 1)
    }
}

private val GalleryIcons: List<Pair<String, ImageVector>> = with(GoFlowIcons) {
    listOf(
        "Home" to Home, "Studio" to Studio, "Browser" to Browser, "Library" to Library, "Settings" to Settings,
        "Bell" to Bell, "User" to User, "Plus" to Plus, "Sparkle" to Sparkle, "Arrow" to ArrowRight,
        "Back" to ArrowLeft, "Chevron" to ChevronRight, "Close" to Close, "Check" to Check, "Refresh" to Refresh,
        "Search" to Search, "Link" to ExternalLink, "Trash" to Trash, "Download" to Download, "More" to More,
        "Play" to Play, "Image" to Image, "Video" to Video, "Film" to Film, "Mic" to Mic,
        "Wave" to Waveform, "Music" to Music, "Timer" to Timer, "Wand" to Wand, "Puzzle" to Puzzle,
        "Scissors" to Scissors, "Cloud" to Cloud, "Offline" to CloudOff, "Package" to Package, "Activity" to Activity,
        "Shield" to Shield, "Info" to Info, "Alert" to Alert, "Done" to CheckCircle, "Lock" to Lock,
        "Folder" to Folder, "Document" to Document, "Grid" to Grid, "Bulb" to Bulb, "Database" to Database,
        "Droplet" to Droplet, "Wind" to Wind, "Phone" to Phone,
    )
}
