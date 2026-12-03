package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.glass.pressScale
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

enum class GlassButtonStyle {
    /** Solid pearl with dark text: the one main action on a screen. */
    Primary,

    /** Frosted glass with light text. */
    Secondary,

    /** Text only, for low-emphasis actions. */
    Ghost,
}

/**
 * A pill button. When [enabled] is false it is visibly dimmed and announced as disabled; when
 * [loading] is true it shows a spinner and ignores taps.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassButtonStyle = GlassButtonStyle.Primary,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = GoFlowTheme.colors
    val shape = GoFlowTheme.shapes.pill
    val interaction = remember { MutableInteractionSource() }
    // A disabled primary button becomes a faint pearl outline of itself with light text: fading
    // the solid pearl would leave dark text on a grey block, which reads as muddy, not disabled.
    val primary = style == GlassButtonStyle.Primary
    val contentColor = when {
        primary && !enabled -> colors.textPrimary.copy(alpha = 0.55f)
        primary -> colors.onPrimary
        else -> colors.textPrimary
    }
    val container = when (style) {
        GlassButtonStyle.Primary -> Modifier.clip(shape).background(if (enabled) colors.primary else colors.primary.copy(alpha = 0.16f))
        GlassButtonStyle.Secondary -> Modifier.glass(shape, GlassTone.Subtle)
        GlassButtonStyle.Ghost -> Modifier.clip(shape)
    }
    Row(
        modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .pressScale(interaction, enabled = enabled && !loading)
            .alpha(if (enabled || primary) 1f else 0.4f)
            .then(container)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = contentColor),
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { if (loading) stateDescription = "Working" }
            .padding(horizontal = if (style == GlassButtonStyle.Ghost) 14.dp else 22.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            loading -> GlassSpinner(size = 18.dp, strokeWidth = 2.dp, color = contentColor)
            leadingIcon != null -> Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp), tint = contentColor)
        }
        Text(
            text = text,
            style = GoFlowTheme.typography.label,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingIcon != null && !loading) {
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp), tint = contentColor)
        }
    }
}
