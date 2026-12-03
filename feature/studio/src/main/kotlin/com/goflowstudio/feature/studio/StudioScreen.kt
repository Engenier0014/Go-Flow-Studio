package com.goflowstudio.feature.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goflowstudio.core.designsystem.component.GlassBottomSheet
import com.goflowstudio.core.designsystem.component.GlassButton
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassChip
import com.goflowstudio.core.designsystem.component.GlassEmptyState
import com.goflowstudio.core.designsystem.component.GlassIconButton
import com.goflowstudio.core.designsystem.component.GlassIconButtonStyle
import com.goflowstudio.core.designsystem.component.GlassIconTile
import com.goflowstudio.core.designsystem.component.GlassLoadingState
import com.goflowstudio.core.designsystem.component.GlassScreen
import com.goflowstudio.core.designsystem.component.GlassScreenHeader
import com.goflowstudio.core.designsystem.component.GlassSectionHeader
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.component.SheetFact
import com.goflowstudio.core.designsystem.component.SheetParagraph
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.project.ProjectPoster
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.BuiltInProfile
import com.goflowstudio.core.model.PipelineStep
import com.goflowstudio.core.model.ProjectGroup

/** The production desk: tools that work across projects, each built in a later phase. */
enum class DeskTool(val title: String, val icon: ImageVector, val phase: Int, val description: String) {
    Approvals(
        "Approval Center", GoFlowIcons.CheckCircle, 5,
        "Scripts, storyboards, scenes and finished videos wait here for your decision. Nothing moves on, and nothing is published, without your approval.",
    ),
    Profiles(
        "Editing profiles", GoFlowIcons.Layers, 4,
        "Pacing, captions, transitions, music and safety rules for each kind of video. Three examples are built in: " +
            BuiltInProfile.entries.joinToString { it.title } + ". The profile manager lets you edit them and make your own.",
    ),
    Timeline("Timeline", GoFlowIcons.Timer, 7, "A simple view for quick fixes and a detailed view for every clip, voice line and caption the Editing Brain placed."),
    Renders("Render queue", GoFlowIcons.Film, 8, "Videos waiting to render on this phone or on an optional render service, with progress you can follow."),
    Quality("Quality check", GoFlowIcons.Shield, 8, "Automatic checks for missing scenes, black frames, frozen video, silence, loudness and sync before you see the result."),
    Delivery("Delivery packages", GoFlowIcons.Package, 9, "The final video with thumbnail, title, description, tags and a checklist, ready for you to publish yourself."),
}

@Composable
fun StudioRoute(
    viewModel: StudioViewModel,
    onNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StudioScreen(state, viewModel::selectFilter, onNewProject, onOpenProject, modifier)
}

/**
 * Runs productions (docs/UX_PLAN.md §4.4): every project as a poster with real filters, the
 * production desk, and how a video is made.
 */
@Composable
fun StudioScreen(
    state: StudioUiState,
    onSelectFilter: (ProjectGroup?) -> Unit,
    onNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = GoFlowTheme.spacing
    val screenPadding = Modifier.padding(horizontal = spacing.screen)
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }

    GlassScreen(
        modifier = modifier,
        testTag = "studio_list",
        topBar = { scroll ->
            GlassTopBar(
                scrolled = scroll.scrolled,
                title = if (scroll.pastHeader) "Studio" else null,
                actions = {
                    GlassIconButton(
                        GoFlowIcons.Plus,
                        contentDescription = "New video",
                        onClick = onNewProject,
                        style = GlassIconButtonStyle.Primary,
                        modifier = Modifier.testTag("new_project_button"),
                    )
                },
            )
        },
    ) {
        item(key = "header") {
            GlassScreenHeader(
                title = "Studio",
                subtitle = "Every video you are making, and where each one stands.",
                modifier = screenPadding.padding(top = spacing.sm),
            )
        }
        item(key = "filters") {
            val filters: List<ProjectGroup?> = listOf(null) + ProjectGroup.entries
            LazyRow(
                contentPadding = PaddingValues(horizontal = spacing.screen),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier.padding(top = spacing.xl).testTag("studio_filters"),
            ) {
                items(filters, key = { it?.name ?: "all" }) { group ->
                    GlassChip(
                        text = "${group?.label ?: "All"} ${state.count(group)}",
                        selected = state.filter == group,
                        onClick = { onSelectFilter(group) },
                        modifier = Modifier.testTag("filter_${group?.name ?: "all"}"),
                    )
                }
            }
        }
        val visible = state.visible
        when {
            visible == null -> item(key = "loading") { GlassLoadingState("Loading your projects…", screenPadding.padding(top = spacing.xxl)) }
            visible.isEmpty() -> item(key = "empty") {
                GlassCard(screenPadding.padding(top = spacing.xl).testTag("studio_empty")) {
                    GlassEmptyState(
                        icon = GoFlowIcons.Film,
                        title = if (state.filter == null) "No projects yet" else "No ${state.filter.label.lowercase()} projects",
                        message = if (state.filter == null) "Describe an idea and Go-Flow saves it as your first project."
                        else "Projects move here as they reach this stage.",
                        action = if (state.filter == null) {
                            { GlassButton("New video", onClick = onNewProject, leadingIcon = GoFlowIcons.Plus) }
                        } else {
                            null
                        },
                    )
                }
            }
            else -> visible.chunked(2).forEachIndexed { rowIndex, row ->
                item(key = "row_" + row.joinToString { it.id }) {
                    Row(
                        screenPadding.padding(top = if (rowIndex == 0) spacing.xl else spacing.md),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        row.forEach { project ->
                            ProjectPoster(
                                project = project,
                                nowMillis = state.nowMillis,
                                onClick = { onOpenProject(project.id) },
                                modifier = Modifier.weight(1f).aspectRatio(0.72f).testTag("project_${project.id}"),
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        item(key = "desk_header") {
            GlassSectionHeader(
                title = "Production desk",
                supportingText = "Tools that work across your projects",
                modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md),
            )
        }
        DeskTool.entries.chunked(2).forEachIndexed { rowIndex, row ->
            item(key = "desk_$rowIndex") {
                Row(
                    screenPadding.padding(top = if (rowIndex == 0) 0.dp else spacing.md).height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    row.forEach { tool ->
                        DeskTile(
                            tool = tool,
                            status = tool.status(state),
                            onClick = { sheet = tool.name },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
        item(key = "how") {
            GlassCard(
                screenPadding.padding(top = spacing.xxxl).fillMaxWidth().testTag("how_card"),
                onClick = { sheet = SHEET_HOW },
                onClickLabel = "Show the production steps",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    GlassIconTile(GoFlowIcons.Activity)
                    Column(Modifier.weight(1f)) {
                        Text("How a video is made", style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary)
                        Text(
                            "${PipelineStep.entries.size} steps from idea to delivery, with your approval along the way",
                            style = GoFlowTheme.typography.bodySmall,
                            color = GoFlowTheme.colors.textSecondary,
                        )
                    }
                }
            }
        }
    }

    when (val open = sheet) {
        null -> Unit
        SHEET_HOW -> GlassBottomSheet(onDismissRequest = { sheet = null }, title = "How a video is made", modifier = Modifier.testTag("how_sheet")) {
            PipelineStep.entries.forEachIndexed { index, step ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${index + 1}. ${step.title}", style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary)
                    Text("${step.summary} (Phase ${step.phase})", style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary)
                }
            }
        }
        else -> DeskTool.entries.firstOrNull { it.name == open }?.let { tool ->
            GlassBottomSheet(onDismissRequest = { sheet = null }, title = tool.title, modifier = Modifier.testTag("desk_sheet")) {
                SheetParagraph(tool.description)
                SheetFact("Now") { Text(tool.status(state), style = GoFlowTheme.typography.label, color = GoFlowTheme.colors.textPrimary) }
                SheetFact("Built in") { Text("Phase ${tool.phase}", style = GoFlowTheme.typography.label, color = GoFlowTheme.colors.textPrimary) }
            }
        }
    }
}

/** A short, true status line for a desk tool. */
private fun DeskTool.status(state: StudioUiState): String = when (this) {
    DeskTool.Approvals -> state.count(ProjectGroup.NeedsYou).let { if (it == 0) "Nothing waiting" else "$it waiting for you" }
    DeskTool.Profiles -> "${BuiltInProfile.entries.size} built-in examples"
    else -> "Arrives in Phase $phase"
}

@Composable
private fun DeskTile(tool: DeskTool, status: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val later = tool != DeskTool.Approvals && tool != DeskTool.Profiles
    GlassCard(
        modifier = modifier.defaultMinSize(minHeight = 132.dp).testTag("desk_${tool.name}"),
        onClick = onClick,
        onClickLabel = "About ${tool.title}",
        contentPadding = PaddingValues(14.dp),
    ) {
        GlassIconTile(tool.icon, size = 40.dp, modifier = Modifier.alpha(if (later) 0.6f else 1f))
        Spacer(Modifier.weight(1f).heightIn(min = 12.dp))
        Text(tool.title, style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary)
        Text(status, style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary, modifier = Modifier.padding(top = 2.dp))
    }
}

private const val SHEET_HOW = "how"
