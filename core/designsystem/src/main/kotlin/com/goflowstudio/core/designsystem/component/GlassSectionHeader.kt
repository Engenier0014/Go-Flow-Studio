package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/** A section title with an optional small glass action on the right (for example "Re-check"). */
@Composable
fun GlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    actionEnabled: Boolean = true,
    onAction: (() -> Unit)? = null,
) {
    val colors = GoFlowTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = GoFlowTheme.typography.title, color = colors.textPrimary, modifier = Modifier.semantics { heading() })
            if (supportingText != null) {
                Text(supportingText, style = GoFlowTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        if (actionLabel != null && onAction != null) {
            val shape = GoFlowTheme.shapes.pill
            Row(
                Modifier
                    .minimumInteractiveComponentSize()
                    .glass(shape, GlassTone.Subtle)
                    .clickable(enabled = actionEnabled, role = Role.Button, onClick = onAction)
                    .heightIn(min = 36.dp)
                    .padding(start = if (actionIcon != null) 12.dp else 14.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val tint = if (actionEnabled) colors.accent else colors.textTertiary
                if (actionIcon != null) Icon(actionIcon, null, Modifier.size(16.dp), tint = tint)
                Text(actionLabel, style = GoFlowTheme.typography.label, color = if (actionEnabled) colors.textPrimary else colors.textTertiary)
            }
        }
    }
}

/** Large screen title with a supporting line, placed at the top of a screen's scrolling content. */
@Composable
fun GlassScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            style = GoFlowTheme.typography.display,
            color = GoFlowTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(subtitle, style = GoFlowTheme.typography.bodyLarge, color = GoFlowTheme.colors.textSecondary)
        }
    }
}
