package com.goflowstudio.core.designsystem.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

@Immutable
data class GlassNavItem(val key: String, val label: String, val icon: ImageVector)

object GlassBottomNavigationDefaults {
    val BarHeight: Dp = 64.dp
    val BottomMargin: Dp = 12.dp

    /** Space to leave below scrolling content so its end is not hidden by the dock. */
    val ContentPadding: Dp = BarHeight + BottomMargin + 20.dp
}

/**
 * The floating navigation dock from the references: a glass capsule of round items. The selected
 * destination becomes a white pill with its icon and label; the others show their icon, and every
 * item is announced by its label.
 */
@Composable
fun GlassBottomNavigation(
    items: List<GlassNavItem>,
    selectedKey: String,
    onSelect: (GlassNavItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = GlassBottomNavigationDefaults.BottomMargin),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(GlassBottomNavigationDefaults.BarHeight)
                .glass(GoFlowTheme.shapes.pill, GlassTone.Chrome)
                .padding(horizontal = 8.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            items.forEach { item ->
                DockItem(item = item, selected = item.key == selectedKey, onClick = { onSelect(item) })
            }
        }
    }
}

@Composable
private fun DockItem(item: GlassNavItem, selected: Boolean, onClick: () -> Unit) {
    val colors = GoFlowTheme.colors
    val content = if (selected) colors.onPrimary else colors.textSecondary
    val resize = if (GoFlowTheme.reducedMotion) snap() else spring<androidx.compose.ui.unit.IntSize>(stiffness = Spring.StiffnessMediumLow)
    Row(
        Modifier
            .height(48.dp)
            .defaultMinSize(minWidth = 48.dp)
            .clip(GoFlowTheme.shapes.pill)
            .background(if (selected) colors.primary else Color.Transparent)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = if (selected) colors.onPrimary else Color.White),
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) { contentDescription = item.label }
            .animateContentSize(resize)
            .padding(horizontal = if (selected) 16.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Icon(item.icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = content)
        if (selected) {
            Text(item.label, style = GoFlowTheme.typography.label, color = content, maxLines = 1)
        }
    }
}
