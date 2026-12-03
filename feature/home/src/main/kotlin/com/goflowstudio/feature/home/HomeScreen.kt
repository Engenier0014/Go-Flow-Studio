package com.goflowstudio.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.goflowstudio.core.designsystem.component.GlassBanner
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassEmptyState
import com.goflowstudio.core.designsystem.component.GlassIconButton
import com.goflowstudio.core.designsystem.component.GlassScreen
import com.goflowstudio.core.designsystem.component.GlassSectionHeader
import com.goflowstudio.core.designsystem.component.GlassSlideToAction
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.component.StatusDot
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.project.ProjectPoster
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.ComponentStatus
import com.goflowstudio.core.model.ProductionComponent
import com.goflowstudio.core.model.Project

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onCreateVideo: (profileId: String?) -> Unit,
    onOpenProject: (projectId: String) -> Unit,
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
        onCreateVideo = onCreateVideo,
        onOpenProject = onOpenProject,
        onOpenStudio = onOpenStudio,
        onOpenBrowser = onOpenBrowser,
        onOpenSettings = onOpenSettings,
        modifier = modifier,
    )
}

/**
 * Home starts videos (docs/UX_PLAN.md §4.1): the style deck, the headline, slide to create, the
 * projects to continue, and one compact production-readiness card.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onCreateVideo: (profileId: String?) -> Unit,
    onOpenProject: (projectId: String) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    var front by rememberSaveable { mutableIntStateOf(0) }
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
        item(key = "deck") {
            StyleDeck(
                cards = StyleCards,
                front = front,
                onFrontChange = { front = it },
                onOpen = { card -> onCreateVideo(card.profile?.id) },
                modifier = Modifier.padding(top = spacing.md),
            )
        }
        item(key = "headline") {
            Column(screenPadding.padding(top = spacing.xxl), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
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
            GlassSlideToAction(
                text = "Create New Video",
                onComplete = { onCreateVideo(StyleCards[front % StyleCards.size].profile?.id) },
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
        item(key = "continue_header") {
            val projects = state.recentProjects
            GlassSectionHeader(
                title = "Continue",
                supportingText = when {
                    projects == null -> "Loading your projects…"
                    projects.isEmpty() -> "Your projects will appear here"
                    else -> "Pick up where you left off"
                },
                actionLabel = if (!projects.isNullOrEmpty()) "Studio" else null,
                actionIcon = GoFlowIcons.ChevronRight,
                onAction = onOpenStudio,
                modifier = screenPadding
                    .padding(top = spacing.xxxl, bottom = spacing.md)
                    .testTag(if (projects == null) "continue_loading" else "continue_header"),
            )
        }
        item(key = "continue") {
            val projects = state.recentProjects
            if (projects.isNullOrEmpty()) {
                if (projects != null) {
                    GlassCard(modifier = screenPadding.testTag("projects_empty")) {
                        GlassEmptyState(
                            icon = GoFlowIcons.Film,
                            title = "No projects yet",
                            message = "Slide \"Create New Video\" above to describe your first video. It is saved on this phone straight away.",
                        )
                    }
                }
            } else {
                ContinueRow(projects, state.nowMillis, onOpenProject)
            }
        }
        item(key = "readiness") {
            ReadinessCard(
                state = state,
                onClick = { sheet = SHEET_READINESS },
                modifier = screenPadding.padding(top = spacing.xxxl),
            )
        }
        item(key = "end") { Spacer(Modifier.height(spacing.lg)) }
    }

    when {
        sheet == SHEET_NOTIFICATIONS -> NotificationsSheet(onDismiss = { sheet = null })
        sheet == SHEET_ACCOUNT -> AccountSheet(
            onDismiss = { sheet = null },
            onOpenSettings = { sheet = null; onOpenSettings() },
        )
        sheet == SHEET_READINESS -> ReadinessSheet(
            state = state,
            onDismiss = { sheet = null },
            onRefresh = onRefresh,
            onOpenComponent = { component -> sheet = SHEET_COMPONENT_PREFIX + component.name },
        )
        sheet?.startsWith(SHEET_COMPONENT_PREFIX) == true -> {
            val name = sheet!!.removePrefix(SHEET_COMPONENT_PREFIX)
            val status = state.components.firstOrNull { it.component.name == name }
            if (status != null) {
                ComponentSheet(
                    status = status,
                    onDismiss = { sheet = SHEET_READINESS },
                    onOpenBrowser = { sheet = null; onOpenBrowser() },
                    onOpenSettings = { sheet = null; onOpenSettings() },
                )
            }
        }
    }
}

@Composable
private fun ContinueRow(projects: List<Project>, nowMillis: Long, onOpenProject: (String) -> Unit) {
    val spacing = GoFlowTheme.spacing
    LazyRow(
        modifier = Modifier.fillMaxWidth().testTag("continue_row"),
        contentPadding = PaddingValues(horizontal = spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        items(projects, key = { it.id }) { project ->
            ProjectPoster(
                project = project,
                nowMillis = nowMillis,
                onClick = { onOpenProject(project.id) },
                modifier = Modifier.width(176.dp).aspectRatio(0.74f).testTag("project_${project.id}"),
            )
        }
    }
}

/** "n of 6 ready" with one small icon per production component; opens the full list. */
@Composable
private fun ReadinessCard(state: HomeUiState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = GoFlowTheme.colors
    GlassCard(
        modifier = modifier.fillMaxWidth().testTag("readiness_card"),
        onClick = onClick,
        onClickLabel = "Show production readiness",
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Production readiness", style = GoFlowTheme.typography.titleSmall, color = colors.textPrimary)
                Text(
                    if (state.checking) "Checking this device…" else "${state.readyCount} of ${state.components.size} ready · ${state.lastChecked.orEmpty()}",
                    style = GoFlowTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Icon(GoFlowIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.textTertiary)
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            state.components.forEach { ComponentBadge(it) }
        }
    }
}

@Composable
private fun ComponentBadge(status: ComponentStatus) {
    Box(Modifier.size(44.dp)) {
        Box(
            Modifier.size(40.dp).align(Alignment.Center).glass(CircleShape, GlassTone.Subtle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(status.component.icon(), contentDescription = null, modifier = Modifier.size(20.dp), tint = GoFlowTheme.colors.textPrimary)
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .clip(CircleShape)
                .background(GoFlowTheme.colors.backgroundMiddle)
                .padding(2.dp),
        ) {
            StatusDot(status.kind, size = 9.dp)
        }
    }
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
private const val SHEET_READINESS = "readiness"
private const val SHEET_COMPONENT_PREFIX = "component:"
