package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.StatusKind

/**
 * One line of a status list: an optional icon tile, the title with its [GlassStatusIndicator]
 * beside it, and the detail underneath at full width. The pill sits on the title line so that
 * long explanations wrap across the whole row instead of being squeezed beside it.
 *
 * The row is a single accessibility node read as "title, status, detail". When [onClick] is set
 * it is a button announcing [onClickLabel]; [showChevron] adds the usual navigation hint.
 */
@Composable
fun GlassStatusRow(
    title: String,
    kind: StatusKind,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: ImageVector? = null,
    statusLabel: String = kind.label,
    emphasised: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    showChevron: Boolean = false,
) {
    val colors = GoFlowTheme.colors
    val typography = GoFlowTheme.typography
    val interaction = if (onClick != null) {
        Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }
    Row(
        modifier
            .fillMaxWidth()
            .then(interaction)
            .padding(horizontal = 16.dp, vertical = if (emphasised) 16.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) GlassIconTile(icon)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (emphasised) 6.dp else 3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = if (emphasised) typography.title else typography.titleSmall,
                    color = colors.textPrimary,
                )
                GlassStatusIndicator(kind, label = statusLabel)
            }
            if (detail != null) Text(detail, style = typography.bodySmall, color = colors.textSecondary)
        }
        if (showChevron) Icon(GoFlowIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.textTertiary)
    }
}
