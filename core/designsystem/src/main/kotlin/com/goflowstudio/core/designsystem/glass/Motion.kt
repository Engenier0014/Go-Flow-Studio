package com.goflowstudio.core.designsystem.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/** Shrinks a control slightly while pressed. Disabled when motion is reduced. */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource, enabled: Boolean = true): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val active = enabled && !GoFlowTheme.reducedMotion
    val scale by animateFloatAsState(
        targetValue = if (active && pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 900f),
        label = "pressScale",
    )
    return if (scale == 1f) this else graphicsLayer { scaleX = scale; scaleY = scale }
}
