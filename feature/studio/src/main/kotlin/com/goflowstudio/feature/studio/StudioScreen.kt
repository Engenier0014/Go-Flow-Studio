package com.goflowstudio.feature.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.semantics.contentDescription
import com.goflowstudio.core.designsystem.component.GlassButton
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassDivider
import com.goflowstudio.core.designsystem.component.GlassEmptyState
import com.goflowstudio.core.designsystem.component.GlassIconTile
import com.goflowstudio.core.designsystem.component.GlassScreen
import com.goflowstudio.core.designsystem.component.GlassScreenHeader
import com.goflowstudio.core.designsystem.component.GlassSectionHeader
import com.goflowstudio.core.designsystem.component.GlassStatusIndicator
import com.goflowstudio.core.designsystem.component.GlassStatusRow
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.StatusKind

/** One step of the production pipeline and the phase that builds it. */
data class PipelineStage(val title: String, val detail: String, val icon: ImageVector, val phase: Int)

val ProductionPipeline: List<PipelineStage> = listOf(
    PipelineStage("Research", "Topic research and notes from the AI Director", GoFlowIcons.Bulb, 5),
    PipelineStage("Script", "Narration and the scene list, for your approval", GoFlowIcons.Document, 5),
    PipelineStage("Storyboard", "A prompt and references for every scene", GoFlowIcons.Grid, 5),
    PipelineStage("Generate", "Scenes made in Google Flow through the browser extension", GoFlowIcons.Image, 6),
    PipelineStage("Collect", "Downloads matched to scenes by file name, then validated", GoFlowIcons.Download, 6),
    PipelineStage("Voice", "Voice-over from the approved script with ElevenLabs", GoFlowIcons.Waveform, 7),
    PipelineStage("Edit", "The Editing Brain builds the timeline with your profile", GoFlowIcons.Scissors, 7),
    PipelineStage("Render", "Final render, then automatic quality checks", GoFlowIcons.Film, 8),
    PipelineStage("Deliver", "A delivery package that you publish yourself", GoFlowIcons.Package, 9),
)

@Composable
fun StudioScreen(modifier: Modifier = Modifier) {
    val spacing = GoFlowTheme.spacing
    val screenPadding = Modifier.padding(horizontal = spacing.screen)
    GlassScreen(
        modifier = modifier,
        testTag = "studio_list",
        topBar = { scroll -> GlassTopBar(scrolled = scroll.scrolled, title = if (scroll.pastHeader) "Studio" else null) },
    ) {
        item(key = "header") {
            GlassScreenHeader(
                title = "Studio",
                subtitle = "Plan, generate, edit and deliver, with your approval at every step.",
                modifier = screenPadding.padding(top = spacing.sm),
            )
        }
        item(key = "new_project") {
            GlassCard(modifier = screenPadding.padding(top = spacing.xxl)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassIconTile(GoFlowIcons.Plus)
                    Column(Modifier.weight(1f)) {
                        Text("Start a project", style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary)
                        Text("Creating projects arrives in Phase 2.", style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary)
                    }
                }
                Spacer(Modifier.height(spacing.lg))
                GlassButton(
                    text = "New project",
                    onClick = {},
                    enabled = false,
                    leadingIcon = GoFlowIcons.Plus,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_button"),
                )
            }
        }
        item(key = "pipeline_header") {
            GlassSectionHeader(
                title = "Production pipeline",
                supportingText = "What each step will do, and the phase that builds it",
                modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md),
            )
        }
        item(key = "pipeline") {
            GlassCard(modifier = screenPadding, contentPadding = PaddingValues(vertical = 10.dp)) {
                ProductionPipeline.forEachIndexed { index, stage ->
                    StageRow(index, stage, isFirst = index == 0, isLast = index == ProductionPipeline.lastIndex)
                }
            }
        }
        item(key = "approvals_header") {
            GlassSectionHeader(
                title = "Approval Center",
                modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md),
            )
        }
        item(key = "approvals") {
            GlassCard(modifier = screenPadding) {
                GlassEmptyState(
                    icon = GoFlowIcons.CheckCircle,
                    title = "Nothing waiting for approval",
                    message = "Scripts, scenes and finished videos will wait here for you. Nothing is published without your final approval.",
                )
            }
        }
        item(key = "tools_header") {
            GlassSectionHeader(title = "Studio tools", modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md))
        }
        item(key = "tools") {
            GlassCard(modifier = screenPadding, contentPadding = PaddingValues(vertical = 4.dp)) {
                ToolRow(GoFlowIcons.Settings, "Editing profiles", "Your pacing, captions and style rules", 4)
                GlassDivider()
                ToolRow(GoFlowIcons.Timer, "Timeline editor", "Fine-tune what the Editing Brain built", 7)
                GlassDivider()
                ToolRow(GoFlowIcons.Shield, "Quality checks", "Black frames, silence, missing scenes", 8)
            }
        }
    }
}

@Composable
private fun ToolRow(icon: ImageVector, title: String, subtitle: String, phase: Int) {
    GlassStatusRow(title = title, kind = StatusKind.Planned, detail = subtitle, icon = icon, statusLabel = "Phase $phase")
}

@Composable
private fun StageRow(index: Int, stage: PipelineStage, isFirst: Boolean, isLast: Boolean) {
    val colors = GoFlowTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 16.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Step ${index + 1}, ${stage.title}: ${stage.detail}. Planned for Phase ${stage.phase}."
            },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Timeline rail with the step number.
        Box(Modifier.width(40.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            val rail = colors.accent.copy(alpha = 0.35f)
            Canvas(Modifier.fillMaxHeight().width(2.dp)) {
                val x = size.width / 2
                val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                if (!isFirst) drawLine(rail, Offset(x, 0f), Offset(x, size.height / 2 - 20.dp.toPx()), 2.dp.toPx(), StrokeCap.Round, dash)
                if (!isLast) drawLine(rail, Offset(x, size.height / 2 + 20.dp.toPx()), Offset(x, size.height), 2.dp.toPx(), StrokeCap.Round, dash)
            }
            GlassIconTile(stage.icon, size = 40.dp)
        }
        // Same arrangement as GlassStatusRow: the pill shares the title line, the detail gets the full width.
        Column(Modifier.weight(1f).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${index + 1}. ${stage.title}",
                    modifier = Modifier.weight(1f),
                    style = GoFlowTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                GlassStatusIndicator(StatusKind.Planned, label = "Phase ${stage.phase}")
            }
            Text(stage.detail, style = GoFlowTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}
