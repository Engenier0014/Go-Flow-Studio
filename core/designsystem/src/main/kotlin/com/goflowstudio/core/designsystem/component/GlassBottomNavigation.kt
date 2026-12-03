package com.goflowstudio.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

@Immutable
data class GlassNavItem(val key: String, val label: String, val icon: ImageVector)

object GlassBottomNavigationDefaults {
    val BarHeight: Dp = 72.dp
    val BottomMargin: Dp = 12.dp

    /** Space to leave below scrolling content so its end is not hidden by the bar. */
    val ContentPadding: Dp = BarHeight + BottomMargin + 20.dp
}

/**
 * The floating glass navigation capsule. The selected destination gets a pearl indicator behind
 * its icon; every item keeps a visible label.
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
            .padding(start = 14.dp, end = 14.dp, bottom = GlassBottomNavigationDefaults.BottomMargin),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(GlassBottomNavigationDefaults.BarHeight)
                .glass(GoFlowTheme.shapes.extraLarge, GlassTone.Chrome)
                .padding(horizontal = 6.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                NavItem(
                    item = item,
                    selected = item.key == selectedKey,
                    onClick = { onSelect(item) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NavItem(item: GlassNavItem, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = GoFlowTheme.colors
    val indicator by animateColorAsState(if (selected) colors.primary else Color.Transparent, label = "navIndicator")
    val iconTint by animateColorAsState(if (selected) colors.onPrimary else colors.textSecondary, label = "navIcon")
    val labelColor by animateColorAsState(if (selected) colors.textPrimary else colors.textSecondary, label = "navLabel")
    Column(
        modifier
            .fillMaxHeight()
            .clip(GoFlowTheme.shapes.large)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White),
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier
                .width(50.dp)
                .height(32.dp)
                .clip(GoFlowTheme.shapes.pill)
                .background(indicator),
            contentAlignment = Alignment.Center,
        ) {
            Icon(item.icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = iconTint)
        }
        Text(item.label, style = GoFlowTheme.typography.labelSmall, color = labelColor, maxLines = 1)
    }
}
