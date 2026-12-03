package com.goflowstudio.feature.project

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goflowstudio.core.designsystem.art.ArtImage
import com.goflowstudio.core.designsystem.art.LocalImage
import com.goflowstudio.core.designsystem.component.GlassBanner
import com.goflowstudio.core.designsystem.component.GlassButton
import com.goflowstudio.core.designsystem.component.GlassButtonStyle
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassDialog
import com.goflowstudio.core.designsystem.component.GlassDivider
import com.goflowstudio.core.designsystem.component.GlassEmptyState
import com.goflowstudio.core.designsystem.component.GlassIconButton
import com.goflowstudio.core.designsystem.component.GlassLoadingState
import com.goflowstudio.core.designsystem.component.GlassScreen
import com.goflowstudio.core.designsystem.component.GlassSectionHeader
import com.goflowstudio.core.designsystem.component.GlassTag
import com.goflowstudio.core.designsystem.component.GlassTextField
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.project.art
import com.goflowstudio.core.designsystem.project.formatProjectDate
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.PipelineStep
import com.goflowstudio.core.model.Project
import com.goflowstudio.core.model.ProjectReference
import com.goflowstudio.core.model.ProjectRules
import com.goflowstudio.core.model.ProjectState
import com.goflowstudio.core.model.VideoFormat
import com.goflowstudio.core.model.formatDuration

@Composable
fun ProjectRoute(
    viewModel: ProjectViewModel,
    onBack: () -> Unit,
    onOpenProject: (projectId: String) -> Unit,
    onClosed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val open by rememberUpdatedState(onOpenProject)
    val closed by rememberUpdatedState(onClosed)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ProjectEvent.OpenProject -> open(event.projectId)
                ProjectEvent.Closed -> closed()
            }
        }
    }
    val pickPictures = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(8)) { uris ->
        viewModel.addPictures(uris)
    }
    ProjectScreen(
        state = state,
        onBack = onBack,
        onRename = viewModel::rename,
        onDuplicate = viewModel::duplicate,
        onDelete = viewModel::delete,
        onAddPictures = { pickPictures.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onRemovePicture = viewModel::removePicture,
        onDismissNotice = viewModel::dismissNotice,
        modifier = modifier,
    )
}

/**
 * The video board (docs/UX_PLAN.md §4.3): preview, the eleven-step pipeline with the current step
 * lit, the next step, reference pictures, scenes and the project's details.
 */
@Composable
fun ProjectScreen(
    state: ProjectUiState,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onAddPictures: () -> Unit,
    onRemovePicture: (String) -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val project = state.project
    val spacing = GoFlowTheme.spacing
    val screenPadding = Modifier.padding(horizontal = spacing.screen)

    GlassScreen(
        modifier = modifier,
        testTag = "project_list",
        bottomPadding = spacing.xxl,
        topBar = { scroll ->
            GlassTopBar(
                scrolled = scroll.scrolled,
                title = if (scroll.pastHeader) project?.title else null,
                navigationIcon = { GlassIconButton(GoFlowIcons.ArrowLeft, contentDescription = "Back", onClick = onBack) },
                actions = {
                    if (project != null) {
                        GlassIconButton(GoFlowIcons.More, contentDescription = "Project options", onClick = { sheet = SHEET_MENU }, modifier = Modifier.testTag("project_menu"))
                    }
                },
            )
        },
    ) {
        when {
            state.loading -> item(key = "loading") { GlassLoadingState("Opening the project…", screenPadding.padding(top = spacing.huge)) }
            project == null -> item(key = "missing") {
                GlassCard(screenPadding.padding(top = spacing.lg)) {
                    GlassEmptyState(GoFlowIcons.Folder, "Project not found", "It may have been deleted. Your other projects are in the Studio.")
                    GlassButton("Back", onClick = onBack, style = GlassButtonStyle.Secondary, modifier = Modifier.fillMaxWidth().padding(top = spacing.md))
                }
            }
            else -> {
                item(key = "title") {
                    Column(screenPadding.padding(top = spacing.sm), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(
                            project.title,
                            style = GoFlowTheme.typography.display,
                            color = GoFlowTheme.colors.textPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }.testTag("project_title"),
                        )
                        Text(
                            listOfNotNull(project.profile?.title ?: "Any idea", project.language, "Updated ${formatProjectDate(project.updatedAtMillis, state.nowMillis).lowercaseFirstIfRelative()}").joinToString(" · "),
                            style = GoFlowTheme.typography.bodySmall,
                            color = GoFlowTheme.colors.textSecondary,
                        )
                    }
                }
                item(key = "preview") { Preview(project, screenPadding.padding(top = spacing.xl)) }
                state.notice?.let { notice ->
                    item(key = "notice") {
                        GlassBanner(
                            icon = GoFlowIcons.Info,
                            title = "Note",
                            message = notice,
                            accent = GoFlowTheme.colors.warning,
                            modifier = screenPadding.padding(top = spacing.lg),
                            action = { GlassButton("OK", onClick = onDismissNotice, style = GlassButtonStyle.Ghost) },
                        )
                    }
                }
                item(key = "pipeline_header") {
                    GlassSectionHeader(
                        title = "Production",
                        supportingText = project.state.completedSteps?.let { done ->
                            if (done >= PipelineStep.entries.size) "All ${PipelineStep.entries.size} steps done"
                            else "Step ${done + 1} of ${PipelineStep.entries.size} · ${PipelineStep.entries[done].title}"
                        } ?: project.state.label,
                        modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md),
                    )
                }
                item(key = "pipeline") { PipelineRail(project, onOpenStep = { sheet = SHEET_STEP_PREFIX + it.name }) }
                item(key = "next") { NextStepCard(project, onAddPictures, screenPadding.padding(top = spacing.xl)) }
                item(key = "references_header") {
                    GlassSectionHeader(
                        title = "Reference pictures",
                        supportingText = "${state.references.size} of 8 · keep characters and places consistent",
                        actionLabel = "Add",
                        actionIcon = GoFlowIcons.Plus,
                        actionEnabled = !state.busy && state.references.size < 8,
                        onAction = onAddPictures,
                        modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md),
                    )
                }
                item(key = "references") { References(state.references, state.busy, onAddPictures, onRemovePicture) }
                item(key = "scenes_header") {
                    GlassSectionHeader(title = "Scenes", modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md))
                }
                item(key = "scenes") {
                    GlassCard(screenPadding) {
                        GlassEmptyState(
                            icon = GoFlowIcons.Layers,
                            title = "No scenes yet",
                            message = "Scene cards appear here once the storyboard is written. Each scene gets its own ID, prompt, picture and clip.",
                        )
                    }
                }
                item(key = "details") { Details(project, state.nowMillis, screenPadding.padding(top = spacing.xxxl)) }
            }
        }
    }

    if (project != null) {
        when {
            sheet == SHEET_MENU -> ProjectMenuSheet(
                onDismiss = { sheet = null },
                onRename = { sheet = DIALOG_RENAME },
                onDuplicate = { sheet = null; onDuplicate() },
                onDelete = { sheet = DIALOG_DELETE },
            )
            sheet == DIALOG_RENAME -> RenameDialog(project.title, onDismiss = { sheet = null }, onRename = { sheet = null; onRename(it) })
            sheet == DIALOG_DELETE -> GlassDialog(
                onDismissRequest = { sheet = null },
                title = "Delete this project?",
                message = "\"${project.title}\" and the pictures saved in it are removed from Go-Flow. Photos in your gallery are not touched. This cannot be undone.",
                confirmText = "Delete",
                onConfirm = { sheet = null; onDelete() },
                icon = GoFlowIcons.Trash,
                modifier = Modifier.testTag("delete_dialog"),
            )
            sheet?.startsWith(SHEET_STEP_PREFIX) == true -> {
                val step = PipelineStep.entries.firstOrNull { it.name == sheet!!.removePrefix(SHEET_STEP_PREFIX) }
                if (step != null) StepSheet(step, project, onDismiss = { sheet = null })
            }
        }
    }
}

/** "Today" reads better as "updated today". */
private fun String.lowercaseFirstIfRelative(): String = if (this == "Today" || this == "Yesterday") lowercase() else "on $this"

@Composable
private fun Preview(project: Project, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val width = when (project.format) {
            VideoFormat.Landscape -> maxWidth
            VideoFormat.Portrait -> 220.dp
            VideoFormat.Square -> 300.dp.coerceAtMost(maxWidth)
        }
        Box(
            Modifier
                .width(width)
                .height(width / project.format.aspectRatio)
                .clip(GoFlowTheme.shapes.extraLarge)
                .semantics(mergeDescendants = true) { contentDescription = "Preview, ${project.format.label}. No video yet." }
                .testTag("project_preview"),
        ) {
            ArtImage(project.profile.art(), Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33031524), Color(0x00031524), Color(0xCC031524)))))
            Row(Modifier.align(Alignment.TopStart).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassTag(project.state.label, dark = project.state != ProjectState.Delivered)
            }
            Row(Modifier.align(Alignment.TopEnd).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassTag(formatDuration(project.durationSeconds))
                GlassTag(project.format.label)
            }
            Row(
                Modifier.align(Alignment.BottomStart).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(40.dp).glass(CircleShape, GlassTone.Subtle), contentAlignment = Alignment.Center) {
                    Icon(GoFlowIcons.Film, null, Modifier.size(18.dp), tint = GoFlowTheme.colors.textPrimary)
                }
                Text("No video yet", style = GoFlowTheme.typography.label, color = GoFlowTheme.colors.textPrimary)
            }
        }
    }
}

private enum class StepProgress(val label: String) { Done("Done"), Current("Next step"), Later("Later") }

private fun Project.progressOf(step: PipelineStep): StepProgress? {
    val done = state.completedSteps ?: return null
    return when {
        step.ordinal < done -> StepProgress.Done
        step.ordinal == done -> StepProgress.Current
        else -> StepProgress.Later
    }
}

@Composable
private fun PipelineRail(project: Project, onOpenStep: (PipelineStep) -> Unit) {
    val colors = GoFlowTheme.colors
    val spacing = GoFlowTheme.spacing
    LazyRow(
        modifier = Modifier.fillMaxWidth().testTag("pipeline"),
        contentPadding = PaddingValues(horizontal = spacing.screen - 16.dp),
    ) {
        itemsIndexed(PipelineStep.entries, key = { _, step -> step.name }) { index, step ->
            val progress = project.progressOf(step)
            val last = index == PipelineStep.entries.lastIndex
            Column(
                Modifier
                    .width(76.dp)
                    // The tag must come before clearAndSetSemantics, which clears what follows it.
                    .testTag("step_${step.name}")
                    .clip(GoFlowTheme.shapes.medium)
                    .clearAndSetSemantics {
                        role = Role.Button
                        contentDescription = "Step ${index + 1}, ${step.title}"
                        stateDescription = progress?.label ?: project.state.label
                        onClick(label = "Show step") { onOpenStep(step); true }
                    }
                    .clickable { onOpenStep(step) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                    RailLine(visible = index > 0, lit = progress == StepProgress.Done || progress == StepProgress.Current, modifier = Modifier.weight(1f))
                    val size = if (progress == StepProgress.Current) 44.dp else 36.dp
                    val circle = when (progress) {
                        StepProgress.Current -> Modifier.clip(CircleShape).background(colors.primary)
                        StepProgress.Done -> Modifier.clip(CircleShape).background(colors.accent.copy(alpha = 0.9f))
                        else -> Modifier.glass(CircleShape, GlassTone.Subtle)
                    }
                    Box(Modifier.size(size).then(circle), contentAlignment = Alignment.Center) {
                        if (progress == StepProgress.Done) {
                            Icon(GoFlowIcons.Check, null, Modifier.size(18.dp), tint = colors.onPrimary)
                        } else {
                            Text(
                                "${index + 1}",
                                style = GoFlowTheme.typography.label,
                                color = if (progress == StepProgress.Current) colors.onPrimary else colors.textSecondary,
                            )
                        }
                    }
                    RailLine(visible = !last, lit = progress == StepProgress.Done, modifier = Modifier.weight(1f))
                }
                Text(
                    step.title,
                    style = GoFlowTheme.typography.labelSmall,
                    color = if (progress == StepProgress.Current) colors.textPrimary else colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RailLine(visible: Boolean, lit: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(2.dp)
            .background(
                when {
                    !visible -> Color.Transparent
                    lit -> GoFlowTheme.colors.accent
                    else -> GoFlowTheme.colors.textPrimary.copy(alpha = 0.18f)
                },
            ),
    )
}

@Composable
private fun NextStepCard(project: Project, onAddPictures: () -> Unit, modifier: Modifier = Modifier) {
    val colors = GoFlowTheme.colors
    val step = project.currentStep
    GlassCard(modifier.fillMaxWidth().testTag("next_step"), shape = GoFlowTheme.shapes.extraLarge, tone = GlassTone.Raised, contentPadding = PaddingValues(20.dp)) {
        when {
            project.state == ProjectState.NeedsAttention -> {
                Text("Needs attention", style = GoFlowTheme.typography.overline, color = colors.warning)
                Text(
                    "This project was saved by a newer version of Go-Flow, or a step stopped with a problem. Nothing has been lost.",
                    style = GoFlowTheme.typography.body,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            step == null -> {
                Text("Delivered", style = GoFlowTheme.typography.overline, color = colors.success)
                Text("Every step is done.", style = GoFlowTheme.typography.title, color = colors.textPrimary, modifier = Modifier.padding(top = 6.dp))
            }
            else -> {
                Text("NEXT STEP", style = GoFlowTheme.typography.overline, color = colors.accent)
                Text(step.title, style = GoFlowTheme.typography.headline, color = colors.textPrimary, modifier = Modifier.padding(top = 4.dp))
                Text(step.summary, style = GoFlowTheme.typography.body, color = colors.textSecondary, modifier = Modifier.padding(top = 6.dp))
                Row(
                    Modifier.padding(top = 14.dp).fillMaxWidth().clip(GoFlowTheme.shapes.medium).background(colors.textPrimary.copy(alpha = 0.06f)).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(GoFlowIcons.Info, null, Modifier.size(18.dp).padding(top = 1.dp), tint = colors.textSecondary)
                    Text(step.requirement(), style = GoFlowTheme.typography.bodySmall, color = colors.textSecondary)
                }
                if (project.state == ProjectState.Draft) {
                    GlassButton(
                        text = "Add reference pictures",
                        onClick = onAddPictures,
                        style = GlassButtonStyle.Secondary,
                        leadingIcon = GoFlowIcons.Image,
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    )
                }
            }
        }
    }
}

/** What a step needs before it can run, and the phase that builds it. */
internal fun PipelineStep.requirement(): String = when (this) {
    PipelineStep.Plan, PipelineStep.Script, PipelineStep.Storyboard, PipelineStep.References ->
        "Needs an AI provider for the AI Director. Connecting one arrives in Phase $phase; this project is saved and continues from here."
    PipelineStep.Images, PipelineStep.Videos ->
        "Runs in Google Flow inside the Browser tab with your own Google account. Automatic generation arrives in Phase $phase."
    PipelineStep.Voice -> "Needs your ElevenLabs API key. Voice-over arrives in Phase $phase."
    PipelineStep.Edit -> "Done by the Editing Brain on this phone. It arrives in Phase $phase."
    PipelineStep.Render, PipelineStep.Check -> "Runs on this phone or an optional render service. It arrives in Phase $phase."
    PipelineStep.Deliver -> "Prepares the final package for your approval. Nothing is published by Go-Flow. It arrives in Phase $phase."
}

@Composable
private fun References(references: List<ProjectReference>, busy: Boolean, onAdd: () -> Unit, onRemove: (String) -> Unit) {
    val spacing = GoFlowTheme.spacing
    if (references.isEmpty()) {
        GlassCard(
            Modifier.padding(horizontal = spacing.screen).fillMaxWidth(),
            onClick = if (busy) null else onAdd,
            onClickLabel = "Add reference pictures",
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(48.dp).glass(GoFlowTheme.shapes.medium, GlassTone.Subtle), contentAlignment = Alignment.Center) {
                    Icon(GoFlowIcons.Plus, null, Modifier.size(22.dp), tint = GoFlowTheme.colors.textPrimary)
                }
                Column(Modifier.weight(1f)) {
                    Text("Add pictures of characters or places", style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary)
                    Text("Optional. They are copied into the project.", style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary)
                }
            }
        }
    } else {
        LazyRow(
            modifier = Modifier.fillMaxWidth().testTag("references"),
            contentPadding = PaddingValues(horizontal = spacing.screen),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            items(references, key = { it.id }) { reference ->
                Box(Modifier.size(104.dp)) {
                    LocalImage(java.io.File(reference.path), "Reference picture", Modifier.fillMaxSize().clip(GoFlowTheme.shapes.medium), maxSizePx = 312)
                    GlassIconButton(
                        GoFlowIcons.Close,
                        contentDescription = "Remove reference picture",
                        onClick = { onRemove(reference.id) },
                        size = 28.dp,
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
            }
        }
    }
}

@Composable
private fun Details(project: Project, nowMillis: Long, modifier: Modifier = Modifier) {
    val colors = GoFlowTheme.colors
    GlassCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("YOUR IDEA", style = GoFlowTheme.typography.overline, color = colors.textSecondary)
            Text(project.idea, style = GoFlowTheme.typography.bodyLarge, color = colors.textPrimary, modifier = Modifier.testTag("project_idea"))
        }
        GlassDivider()
        Fact("Style", project.profile?.title ?: "Any idea")
        Fact("Format", "${project.format.label} · ${project.format.description}")
        Fact("Length", formatDuration(project.durationSeconds))
        Fact("Language", project.language)
        Fact("Created", formatProjectDate(project.createdAtMillis, nowMillis))
        Fact("Updated", formatProjectDate(project.updatedAtMillis, nowMillis))
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).semantics(mergeDescendants = true) {}) {
        Text(label, style = GoFlowTheme.typography.body, color = GoFlowTheme.colors.textTertiary, modifier = Modifier.width(96.dp))
        Text(value, style = GoFlowTheme.typography.body, color = GoFlowTheme.colors.textPrimary, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    val field = rememberTextFieldState(current)
    val name = field.text.toString().trim()
    val valid = name.isNotEmpty() && name.length <= ProjectRules.MAX_TITLE_LENGTH
    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Rename project",
        message = null,
        confirmText = "Save",
        onConfirm = { if (valid) onRename(name) },
        confirmEnabled = valid,
        icon = GoFlowIcons.Pencil,
        modifier = Modifier.testTag("rename_dialog"),
    ) {
        GlassTextField(field, placeholder = "Project name", modifier = Modifier.fillMaxWidth().testTag("rename_field"))
        if (name.length > ProjectRules.MAX_TITLE_LENGTH) {
            Text("Keep the name under ${ProjectRules.MAX_TITLE_LENGTH} characters.", style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.critical)
        }
    }
}

private const val SHEET_MENU = "menu"
private const val DIALOG_RENAME = "rename"
private const val DIALOG_DELETE = "delete"
private const val SHEET_STEP_PREFIX = "step:"
