package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/**
 * One row in a settings or status list. Rows are grouped inside a [GlassCard] and separated by
 * [GlassDivider]. A chevron is shown by default when the row is clickable.
 */
@Composable
fun GlassSettingsItem(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = GoFlowTheme.colors.accent,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = if (onClick != null) {
        { Icon(GoFlowIcons.ChevronRight, null, Modifier.size(18.dp), tint = GoFlowTheme.colors.textTertiary) }
    } else {
        null
    },
) {
    val colors = GoFlowTheme.colors
    val click = if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .then(click)
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) GlassIconTile(icon, tint = iconTint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = GoFlowTheme.typography.titleSmall, color = colors.textPrimary)
            if (subtitle != null) Text(subtitle, style = GoFlowTheme.typography.bodySmall, color = colors.textSecondary)
        }
        if (trailing != null) trailing()
    }
}

/** A rounded glass square holding a line icon. */
@Composable
fun GlassIconTile(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = GoFlowTheme.colors.accent, size: androidx.compose.ui.unit.Dp = 40.dp) {
    Box(modifier.size(size).glass(GoFlowTheme.shapes.small, GlassTone.Subtle), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(size * 0.5f), tint = tint)
    }
}

/** A hairline divider for lists inside glass cards. */
@Composable
fun GlassDivider(modifier: Modifier = Modifier, inset: androidx.compose.ui.unit.Dp = 16.dp) {
    Box(
        modifier
            .padding(horizontal = inset)
            .fillMaxWidth()
            .height(1.dp)
            .background(GoFlowTheme.colors.divider),
    )
}
