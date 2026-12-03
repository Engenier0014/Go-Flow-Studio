package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.glass.pressScale
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

enum class GlassIconButtonStyle {
    /** Round frosted glass, as in the reference toolbars. */
    Glass,

    /** Solid pearl circle for the emphasised action. */
    Primary,

    /** Icon only. */
    Plain,
}

/**
 * A round icon button. The visible circle is [size]; the touch target is at least 48 dp.
 * [contentDescription] is required, because the icon is the only label.
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassIconButtonStyle = GlassIconButtonStyle.Glass,
    size: Dp = 44.dp,
    enabled: Boolean = true,
    showBadge: Boolean = false,
) {
    val colors = GoFlowTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val tint = if (style == GlassIconButtonStyle.Primary) colors.onPrimary else colors.textPrimary
    val container = when (style) {
        GlassIconButtonStyle.Glass -> Modifier.glass(CircleShape, GlassTone.Subtle)
        GlassIconButtonStyle.Primary -> Modifier.clip(CircleShape).background(colors.primary)
        GlassIconButtonStyle.Plain -> Modifier.clip(CircleShape)
    }
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .pressScale(interaction, enabled)
            .alpha(if (enabled) 1f else 0.4f)
            .then(container)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tint),
                enabled = enabled,
                role = Role.Button,
                onClickLabel = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(size * 0.48f), tint = tint)
        if (showBadge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-size * 0.2f), y = size * 0.2f)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.accentPink),
            )
        }
    }
}
