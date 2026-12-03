package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.glass.pressScale
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/**
 * A frosted glass card. Clickable when [onClick] is set, with a press response and a pearl ripple.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    shape: Shape = GoFlowTheme.shapes.large,
    tone: GlassTone = GlassTone.Regular,
    contentPadding: PaddingValues = PaddingValues(GoFlowTheme.spacing.lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val click = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = ripple(color = Color.White),
            onClickLabel = onClickLabel,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Column(
        modifier
            .pressScale(interaction, enabled = onClick != null)
            .glass(shape, tone)
            .then(click)
            .padding(contentPadding),
        content = content,
    )
}
