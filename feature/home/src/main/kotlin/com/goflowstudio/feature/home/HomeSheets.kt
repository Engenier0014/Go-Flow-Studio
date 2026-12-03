package com.goflowstudio.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.component.GlassBottomSheet
import com.goflowstudio.core.designsystem.component.GlassButton
import com.goflowstudio.core.designsystem.component.GlassButtonStyle
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassEmptyState
import com.goflowstudio.core.designsystem.component.GlassIconTile
import com.goflowstudio.core.designsystem.component.GlassStatusIndicator
import com.goflowstudio.core.designsystem.component.SheetBullet
import com.goflowstudio.core.designsystem.component.SheetFact
import com.goflowstudio.core.designsystem.component.SheetParagraph
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.ComponentStatus
import com.goflowstudio.core.model.ProductionComponent

@Composable
internal fun NotificationsSheet(onDismiss: () -> Unit) {
    GlassBottomSheet(onDismissRequest = onDismiss, title = "Notifications") {
        GlassEmptyState(
            icon = GoFlowIcons.Bell,
            title = "No notifications yet",
            message = "Generation, download and approval updates will appear here once those features arrive.",
        )
    }
}

@Composable
internal fun AccountSheet(onDismiss: () -> Unit, onOpenSettings: () -> Unit) {
    GlassBottomSheet(onDismissRequest = onDismiss, title = "Your studio") {
        SheetBullet("Go-Flow Studio works on this device. There is no Go-Flow account and nothing to sign in to.", icon = GoFlowIcons.Phone)
        SheetBullet("Your Google sign-in stays inside your browser. Go-Flow never asks for your password, codes, cookies or tokens.", icon = GoFlowIcons.Shield)
        SheetBullet("Nothing is ever published without your final approval.", icon = GoFlowIcons.Lock)
        GlassButton(
            text = "Privacy and settings",
            onClick = onOpenSettings,
            style = GlassButtonStyle.Secondary,
            leadingIcon = GoFlowIcons.Settings,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun CreateVideoSheet(onDismiss: () -> Unit, onOpenStudio: () -> Unit) {
    GlassBottomSheet(onDismissRequest = onDismiss, title = "New video", modifier = Modifier.testTag("create_sheet")) {
        SheetParagraph("Creating projects arrives in Phase 2. This is how each video will be made, with your approval at every step:")
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PipelineStep(GoFlowIcons.Bulb, "Idea and research", "The AI Director plans the story")
                PipelineStep(GoFlowIcons.Document, "Script and storyboard", "You approve every scene")
                PipelineStep(GoFlowIcons.Image, "Scenes generated in Google Flow", "Through the browser and extension")
                PipelineStep(GoFlowIcons.Waveform, "Voice-over and edit", "ElevenLabs and the Editing Brain")
                PipelineStep(GoFlowIcons.Film, "Render and quality checks", "On the phone or a render service")
                PipelineStep(GoFlowIcons.Package, "Delivery package", "Ready for you to publish yourself")
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton("Close", onClick = onDismiss, style = GlassButtonStyle.Secondary, modifier = Modifier.weight(1f))
            GlassButton("Explore the Studio", onClick = onOpenStudio, modifier = Modifier.weight(1.4f))
        }
    }
}

@Composable
private fun PipelineStep(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassIconTile(icon, size = 38.dp)
        Column {
            Text(title, style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary)
            Text(detail, style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary)
        }
    }
}

@Composable
internal fun ComponentSheet(
    status: ComponentStatus,
    onDismiss: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    GlassBottomSheet(onDismissRequest = onDismiss, title = status.component.title, modifier = Modifier.testTag("component_sheet")) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIconTile(status.component.icon(), size = 48.dp)
            Text(status.detail, style = GoFlowTheme.typography.bodyLarge, color = GoFlowTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        }
        SheetFact("Status") { GlassStatusIndicator(status.kind) }
        status.availableInPhase?.let { phase ->
            SheetFact("Built in") {
                Text("Phase $phase", style = GoFlowTheme.typography.label, color = GoFlowTheme.colors.textPrimary)
            }
        }
        SheetParagraph(status.component.description(), modifier = Modifier.padding(top = 4.dp))
        val browserSide = status.component == ProductionComponent.FlowBrowser || status.component == ProductionComponent.FlowExtension
        GlassButton(
            text = if (browserSide) "Open the Browser screen" else "Open Settings",
            onClick = if (browserSide) onOpenBrowser else onOpenSettings,
            style = GlassButtonStyle.Secondary,
            leadingIcon = if (browserSide) GoFlowIcons.Browser else GoFlowIcons.Settings,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun ProductionComponent.description(): String = when (this) {
    ProductionComponent.AiDirector ->
        "Plans each video: research notes, script, storyboard and a prompt for every scene. It will use an AI provider you choose. Keys are stored encrypted on this device."
    ProductionComponent.FlowBrowser ->
        "Google Flow runs in a separate browser that can load the generation extension. Go-Flow checks that Lemur Browser is installed and opens Flow in it. It cannot see inside the browser."
    ProductionComponent.FlowExtension ->
        "Flow Batch Studio automates Google Flow inside that browser, using your own Google account and credits. Go-Flow will inspect the package and show its permissions before you enable it."
    ProductionComponent.ElevenLabs ->
        "Creates voice-overs from the approved script, with your own ElevenLabs account and API key."
    ProductionComponent.EditingBrain ->
        "Builds the timeline: matches downloaded clips to scenes, times the cuts to the voice-over and applies your editing profile."
    ProductionComponent.CloudRendering ->
        "Optional. Renders long or heavy videos on a server when the phone would be too slow. Off unless you set it up."
}
