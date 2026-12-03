package com.goflowstudio.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/** A filter chip: pearl when selected, frosted glass otherwise (as in the reference tabs). */
@Composable
fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    role: Role = Role.Tab,
) {
    val colors = GoFlowTheme.colors
    val shape = GoFlowTheme.shapes.pill
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.textPrimary, label = "chipContent")
    val container = if (selected) Modifier.clip(shape).background(colors.primary) else Modifier.glass(shape, GlassTone.Subtle)
    Row(
        modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .then(container)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = content),
                role = role,
                onClick = onClick,
            )
            .defaultMinSize(minWidth = 56.dp)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp), tint = content)
        Text(text, style = GoFlowTheme.typography.label.copy(fontSize = GoFlowTheme.typography.bodySmall.fontSize), color = content, maxLines = 1)
    }
}

/**
 * A glass track with one pearl segment per option, used for settings with a few exclusive choices.
 */
@Composable
fun <T> GlassSegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = GoFlowTheme.colors
    val shape = GoFlowTheme.shapes.pill
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .glass(shape, GlassTone.Subtle)
            .padding(5.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val background by animateColorAsState(if (isSelected) colors.primary else Color.Transparent, label = "segment")
            val content by animateColorAsState(if (isSelected) colors.onPrimary else colors.textSecondary, label = "segmentText")
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(shape)
                    .background(background)
                    .selectable(
                        selected = isSelected,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = content),
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option),
                    style = GoFlowTheme.typography.label.copy(fontSize = GoFlowTheme.typography.bodySmall.fontSize),
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
