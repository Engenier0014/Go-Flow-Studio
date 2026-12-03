package com.goflowstudio.core.designsystem.project

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.goflowstudio.core.designsystem.art.ArtImage
import com.goflowstudio.core.designsystem.art.GoFlowArt
import com.goflowstudio.core.designsystem.component.GlassPosterCard
import com.goflowstudio.core.designsystem.component.GlassProgressIndicator
import com.goflowstudio.core.designsystem.component.GlassTag
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.BuiltInProfile
import com.goflowstudio.core.model.PipelineStep
import com.goflowstudio.core.model.Project
import com.goflowstudio.core.model.ProjectState
import com.goflowstudio.core.model.formatDuration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The artwork shown for a profile, or the general sky art for projects without one. */
fun BuiltInProfile?.art(): GoFlowArt = when (this) {
    BuiltInProfile.LittleMelodyWorld -> GoFlowArt.Melody
    BuiltInProfile.IslamicContent -> GoFlowArt.Calm
    BuiltInProfile.CinematicStorytelling -> GoFlowArt.Cinematic
    null -> GoFlowArt.Sky
}

/** "Today", "Yesterday" or a short date such as "3 Dec 2026". */
fun formatProjectDate(millis: Long, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val day = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    return when (day) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(day)
    }
}

/** Where a project stands, in a few words: "Not started", "Step 5 of 11" or its state. */
fun Project.progressLabel(): String {
    val done = state.completedSteps
    return when {
        state == ProjectState.Delivered -> "Delivered"
        done == null -> state.label
        done == 0 -> "Not started · next: ${PipelineStep.Plan.title}"
        else -> "Step ${done + 1} of ${PipelineStep.entries.size}"
    }
}

/** A project as a poster: its artwork, name, date, length and real progress. */
@Composable
fun ProjectPoster(
    project: Project,
    nowMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = project.state.completedSteps
    GlassPosterCard(
        title = project.title,
        subtitle = "${formatProjectDate(project.updatedAtMillis, nowMillis)} · ${formatDuration(project.durationSeconds)} · ${project.format.label}",
        modifier = modifier,
        onClick = onClick,
        onClickLabel = "Open project",
        badge = { GlassTag(project.state.label, dark = project.state != ProjectState.Delivered) },
        footer = {
            if (done != null && done > 0) {
                GlassProgressIndicator(progress = done.toFloat() / PipelineStep.entries.size)
            } else {
                Text(project.progressLabel(), style = GoFlowTheme.typography.labelSmall, color = GoFlowTheme.colors.accent)
            }
        },
    ) {
        ArtImage(project.profile.art(), Modifier.fillMaxSize(), thumbnail = true)
    }
}
