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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.pressScale
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/**
 * The luminous pearl action button, with a soft lavender-and-rose glow. Shows [text] next to the
 * icon when given (extended form).
 */
@Composable
fun GlassFloatingActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    enabled: Boolean = true,
) {
    val colors = GoFlowTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = GoFlowTheme.shapes.pill
    Row(
        modifier
            .defaultMinSize(minWidth = 60.dp, minHeight = 60.dp)
            .pressScale(interaction, enabled)
            .alpha(if (enabled) 1f else 0.4f)
            .drawBehind {
                val r = size.maxDimension * 0.95f
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to colors.accent.copy(alpha = 0.45f),
                        0.5f to colors.accentPink.copy(alpha = 0.18f),
                        1f to colors.accentPink.copy(alpha = 0f),
                        center = Offset(size.width / 2, size.height / 2),
                        radius = r,
                    ),
                    radius = r,
                )
            }
            .clip(shape)
            .background(colors.primary)
            .clickable(interaction, ripple(color = colors.onPrimary), enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription }
            .padding(horizontal = if (text != null) 22.dp else 18.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = colors.onPrimary)
        if (text != null) {
            Text(text, style = GoFlowTheme.typography.label, color = colors.onPrimary)
        }
    }
}
