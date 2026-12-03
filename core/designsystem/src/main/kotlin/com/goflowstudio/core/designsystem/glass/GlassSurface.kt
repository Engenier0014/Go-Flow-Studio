package com.goflowstudio.core.designsystem.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Frosted glass: a blurred, tinted view of what lies behind, a soft top-to-bottom sheen and a
 * luminous edge.
 *
 * Real-time blur needs Android 12+ and is skipped when the user turns it off, on low-RAM devices
 * in Auto mode, outside a [GlassBackdrop], and inside sheets and dialogs ([NoBackdropBlur]). Then
 * the surface is drawn with a more opaque tint instead, so text keeps the same contrast.
 */
@Composable
fun Modifier.glass(
    shape: Shape,
    tone: GlassTone = GlassTone.Regular,
    border: Boolean = true,
): Modifier {
    val colors = GoFlowTheme.colors
    val spec = colors.glass(tone)
    val hazeState = LocalHazeState.current
    val blur = GoFlowTheme.glass.blurEnabled && hazeState != null
    val background = colors.background
    // Styles compare by identity in Haze, so they must be remembered.
    val style = remember(spec, background) {
        HazeBlurStyle {
            blurRadius(spec.blurRadiusDp.dp)
            backgroundColor(background)
            colorEffects(listOf(HazeColorEffect.tint(spec.tint)))
            fallbackColorEffect(HazeColorEffect.tint(spec.fallback))
            noiseFactor(0.06f)
        }
    }
    val sheen = remember(spec) { Brush.verticalGradient(listOf(spec.highlightTop, spec.highlightBottom)) }
    val edge = remember(spec) { Brush.verticalGradient(listOf(spec.borderTop, spec.borderBottom)) }

    val filled = if (blur) {
        this.clip(shape).hazeBlur(HazeInput.Sources(hazeState!!), style = style)
    } else {
        this.clip(shape).background(spec.fallback)
    }
    val lit = filled.background(sheen)
    return if (border) lit.border(1.dp, edge, shape) else lit
}

/** A [Box] drawn as [glass]. The building block of every glass component. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = GoFlowTheme.shapes.large,
    tone: GlassTone = GlassTone.Regular,
    border: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier.glass(shape, tone, border), content = content)
}
