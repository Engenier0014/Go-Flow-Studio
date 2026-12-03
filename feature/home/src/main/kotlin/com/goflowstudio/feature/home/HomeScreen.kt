package com.goflowstudio.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goflowstudio.core.designsystem.brand.BrandGradientColors
import com.goflowstudio.core.designsystem.brand.BrandWordmark
import com.goflowstudio.core.designsystem.component.GlassActionPill
import com.goflowstudio.core.designsystem.component.GlassBanner
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassDivider
import com.goflowstudio.core.designsystem.component.GlassEmptyState
import com.goflowstudio.core.designsystem.component.GlassIconButton
import com.goflowstudio.core.designsystem.component.GlassScreen
import com.goflowstudio.core.designsystem.component.GlassSectionHeader
import com.goflowstudio.core.designsystem.component.GlassStatusRow
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.ComponentStatus
import com.goflowstudio.core.model.ProductionComponent

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenStudio: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Re-check when returning to the app, for example after installing a browser.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    HomeScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onOpenStudio = onOpenStudio,
        onOpenBrowser = onOpenBrowser,
        onOpenSettings = onOpenSettings,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val spacing = GoFlowTheme.spacing
    val screenPadding = Modifier.padding(horizontal = spacing.screen)

    GlassScreen(
        modifier = modifier,
        testTag = "home_list",
        topBar = { scroll ->
            GlassTopBar(
                scrolled = scroll.scrolled,
                actions = {
                    GlassIconButton(GoFlowIcons.Bell, contentDescription = "Notifications", onClick = { sheet = SHEET_NOTIFICATIONS })
                    GlassIconButton(GoFlowIcons.User, contentDescription = "Your studio", onClick = { sheet = SHEET_ACCOUNT })
                },
            ) {
                BrandWordmark()
            }
        },
    ) {
        item(key = "hero") {
            HeroArtwork(Modifier.padding(top = spacing.sm))
        }
        item(key = "headline") {
            Column(screenPadding.padding(top = spacing.sm), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text(state.greeting, style = GoFlowTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal), color = GoFlowTheme.colors.textSecondary)
                Text(
                    text = buildAnnotatedString {
                        append("Imagine it.\nWe'll ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, brush = Brush.linearGradient(BrandGradientColors))) { append("create") }
                        append(" it.")
                    },
                    style = GoFlowTheme.typography.hero,
                    color = GoFlowTheme.colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    "Your complete AI video production studio.",
                    style = GoFlowTheme.typography.bodyLarge,
                    color = GoFlowTheme.colors.textSecondary,
                )
            }
        }
        item(key = "cta") {
            GlassActionPill(
                text = "Create New Video",
                onClick = { sheet = SHEET_CREATE },
                modifier = screenPadding.padding(top = spacing.xxl).testTag("create_new_video"),
            )
        }
        if (state.online == false) {
            item(key = "offline") {
                GlassBanner(
                    icon = GoFlowIcons.CloudOff,
                    title = "You're offline",
                    message = "Online services can't be reached until the connection is back. Everything stored on this device still works.",
                    accent = GoFlowTheme.colors.critical,
                    modifier = screenPadding.padding(top = spacing.xxl),
                )
            }
        }
        item(key = "status_header") {
            GlassSectionHeader(
                title = "Production system",
                supportingText = state.lastChecked ?: "Checking this device…",
                actionLabel = "Re-check",
                actionIcon = GoFlowIcons.Refresh,
                actionEnabled = !state.checking,
                onAction = onRefresh,
                modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md),
            )
        }
        item(key = "status_card") {
            GlassCard(modifier = screenPadding, contentPadding = PaddingValues(vertical = 6.dp)) {
                state.components.forEachIndexed { index, status ->
                    if (index > 0) GlassDivider()
                    ComponentRow(status, onClick = { sheet = SHEET_COMPONENT_PREFIX + status.component.name })
                }
            }
        }
        item(key = "projects_header") {
            GlassSectionHeader(
                title = "Recent projects",
                modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md),
            )
        }
        item(key = "projects_empty") {
            GlassCard(modifier = screenPadding) {
                GlassEmptyState(
                    icon = GoFlowIcons.Folder,
                    title = "No projects yet",
                    message = "Your video projects will appear here. Creating projects arrives in Phase 2.",
                )
            }
        }
        item(key = "end") { Spacer(Modifier.height(spacing.lg)) }
    }

    when {
        sheet == SHEET_NOTIFICATIONS -> NotificationsSheet(onDismiss = { sheet = null })
        sheet == SHEET_ACCOUNT -> AccountSheet(
            onDismiss = { sheet = null },
            onOpenSettings = { sheet = null; onOpenSettings() },
        )
        sheet == SHEET_CREATE -> CreateVideoSheet(
            onDismiss = { sheet = null },
            onOpenStudio = { sheet = null; onOpenStudio() },
        )
        sheet?.startsWith(SHEET_COMPONENT_PREFIX) == true -> {
            val name = sheet!!.removePrefix(SHEET_COMPONENT_PREFIX)
            val status = state.components.firstOrNull { it.component.name == name }
            if (status != null) {
                ComponentSheet(
                    status = status,
                    onDismiss = { sheet = null },
                    onOpenBrowser = { sheet = null; onOpenBrowser() },
                    onOpenSettings = { sheet = null; onOpenSettings() },
                )
            }
        }
    }
}

@Composable
private fun ComponentRow(status: ComponentStatus, onClick: () -> Unit) {
    GlassStatusRow(
        title = status.component.title,
        kind = status.kind,
        detail = status.detail,
        icon = status.component.icon(),
        onClick = onClick,
        onClickLabel = "Show details",
        modifier = Modifier.testTag("status_${status.component.name}"),
    )
}

internal fun ProductionComponent.icon(): ImageVector = when (this) {
    ProductionComponent.AiDirector -> GoFlowIcons.Wand
    ProductionComponent.FlowBrowser -> GoFlowIcons.Browser
    ProductionComponent.FlowExtension -> GoFlowIcons.Puzzle
    ProductionComponent.ElevenLabs -> GoFlowIcons.Waveform
    ProductionComponent.EditingBrain -> GoFlowIcons.Scissors
    ProductionComponent.CloudRendering -> GoFlowIcons.Cloud
}

private const val SHEET_NOTIFICATIONS = "notifications"
private const val SHEET_ACCOUNT = "account"
private const val SHEET_CREATE = "create"
private const val SHEET_COMPONENT_PREFIX = "component:"
