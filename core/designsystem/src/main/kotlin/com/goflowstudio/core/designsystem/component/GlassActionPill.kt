package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.glass.pressScale
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/**
 * The hero call to action from the reference: a glass capsule with a pearl circle holding an
 * arrow, a centred label and fading chevrons. A single tap triggers it (no slide gesture needed).
 */
@Composable
fun GlassActionPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = GoFlowIcons.ArrowRight,
) {
    val colors = GoFlowTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .height(66.dp)
            .pressScale(interaction)
            .glass(GoFlowTheme.shapes.pill, GlassTone.Raised)
            .clickable(interaction, ripple(color = Color.White), role = Role.Button, onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(50.dp).clip(CircleShape).background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = colors.onPrimary)
        }
        Text(
            text,
            style = GoFlowTheme.typography.label.copy(fontSize = GoFlowTheme.typography.bodyLarge.fontSize),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        Row(Modifier.padding(end = 14.dp), horizontalArrangement = Arrangement.spacedBy((-9).dp)) {
            listOf(0.30f, 0.55f, 0.85f).forEach { alpha ->
                Icon(GoFlowIcons.ChevronRight, null, Modifier.size(18.dp), tint = colors.textPrimary.copy(alpha = alpha))
            }
        }
    }
}
