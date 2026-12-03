package com.goflowstudio.feature.project

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.component.GlassBottomSheet
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassDivider
import com.goflowstudio.core.designsystem.component.GlassSettingsItem
import com.goflowstudio.core.designsystem.component.SheetFact
import com.goflowstudio.core.designsystem.component.SheetParagraph
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.PipelineStep
import com.goflowstudio.core.model.Project

@Composable
internal fun ProjectMenuSheet(
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    GlassBottomSheet(onDismissRequest = onDismiss, title = "Project", modifier = Modifier.testTag("project_menu_sheet")) {
        GlassCard(contentPadding = PaddingValues(vertical = 4.dp)) {
            GlassSettingsItem("Rename", icon = GoFlowIcons.Pencil, onClick = onRename, modifier = Modifier.testTag("menu_rename"))
            GlassDivider()
            GlassSettingsItem(
                "Duplicate",
                icon = GoFlowIcons.Copy,
                subtitle = "A copy with the same idea and pictures, as a new draft",
                onClick = onDuplicate,
                modifier = Modifier.testTag("menu_duplicate"),
            )
            GlassDivider()
            GlassSettingsItem(
                "Delete",
                icon = GoFlowIcons.Trash,
                iconTint = GoFlowTheme.colors.critical,
                subtitle = "Asks before deleting",
                onClick = onDelete,
                modifier = Modifier.testTag("menu_delete"),
            )
        }
    }
}

@Composable
internal fun StepSheet(step: PipelineStep, project: Project, onDismiss: () -> Unit) {
    val done = project.state.completedSteps
    val status = when {
        done == null -> project.state.label
        step.ordinal < done -> "Done"
        step.ordinal == done -> "Next step"
        else -> "After ${PipelineStep.entries[step.ordinal - 1].title}"
    }
    GlassBottomSheet(onDismissRequest = onDismiss, title = "${step.ordinal + 1}. ${step.title}", modifier = Modifier.testTag("step_sheet")) {
        SheetParagraph(step.summary)
        SheetFact("Status") { Text(status, style = GoFlowTheme.typography.label, color = GoFlowTheme.colors.textPrimary) }
        SheetFact("Built in") { Text("Phase ${step.phase}", style = GoFlowTheme.typography.label, color = GoFlowTheme.colors.textPrimary) }
        SheetParagraph(step.requirement())
    }
}
