package com.goflowstudio.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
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
import com.goflowstudio.core.designsystem.component.GlassDivider
import com.goflowstudio.core.designsystem.component.GlassEmptyState
import com.goflowstudio.core.designsystem.component.GlassIconTile
import com.goflowstudio.core.designsystem.component.GlassStatusIndicator
import com.goflowstudio.core.designsystem.component.GlassStatusRow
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

/** Every production component with its checked status; each row opens its details. */
@Composable
internal fun ReadinessSheet(
    state: HomeUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onOpenComponent: (ProductionComponent) -> Unit,
) {
    GlassBottomSheet(onDismissRequest = onDismiss, title = "Production readiness", modifier = Modifier.testTag("readiness_sheet")) {
        SheetParagraph(
            if (state.checking) "Checking this device…"
            else "${state.readyCount} of ${state.components.size} parts are ready. ${state.lastChecked.orEmpty()}. Only real checks count: nothing is shown as connected until it has been verified.",
        )
        GlassCard(contentPadding = PaddingValues(vertical = 6.dp)) {
            state.components.forEachIndexed { index, status ->
                if (index > 0) GlassDivider()
                GlassStatusRow(
                    title = status.component.title,
                    kind = status.kind,
                    detail = status.detail,
                    icon = status.component.icon(),
                    onClick = { onOpenComponent(status.component) },
                    onClickLabel = "Show details",
                    showChevron = true,
                    modifier = Modifier.testTag("status_${status.component.name}"),
                )
            }
        }
        GlassButton(
            text = if (state.checking) "Checking…" else "Re-check",
            onClick = onRefresh,
            enabled = !state.checking,
            style = GlassButtonStyle.Secondary,
            leadingIcon = GoFlowIcons.Refresh,
            modifier = Modifier.fillMaxWidth().testTag("recheck"),
        )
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
