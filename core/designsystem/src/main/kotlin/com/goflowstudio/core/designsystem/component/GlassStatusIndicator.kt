package com.goflowstudio.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.theme.GoFlowColors
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.StatusKind

/** The colour that represents [kind]. Never the only cue: a text label always accompanies it. */
fun GoFlowColors.statusColor(kind: StatusKind): Color = when (kind) {
    StatusKind.Connected, StatusKind.Ready -> success
    StatusKind.Running, StatusKind.Generating, StatusKind.Downloading -> active
    StatusKind.NeedsAttention -> warning
    StatusKind.Offline -> critical
    StatusKind.NotConfigured, StatusKind.NotVerified, StatusKind.NotReady, StatusKind.Planned, StatusKind.Checking -> neutral
}

/**
 * A status pill: a coloured dot and the status name. Active states pulse (unless motion is
 * reduced), checks show a spinner, unverifiable states show a hollow ring and planned features
 * a dashed ring, so the state is readable without colour.
 */
@Composable
fun GlassStatusIndicator(
    kind: StatusKind,
    modifier: Modifier = Modifier,
    label: String = kind.label,
) {
    val colors = GoFlowTheme.colors
    val color = colors.statusColor(kind)
    Row(
        modifier
            .clip(GoFlowTheme.shapes.pill)
            .background(color.copy(alpha = 0.16f))
            .clearAndSetSemantics { contentDescription = "Status: $label" }
            .padding(start = 9.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(kind, color)
        Text(label, style = GoFlowTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1)
    }
}

@Composable
fun StatusDot(kind: StatusKind, color: Color = GoFlowTheme.colors.statusColor(kind), size: Dp = 8.dp) {
    when {
        kind == StatusKind.Checking -> GlassSpinner(size = size + 4.dp, strokeWidth = 1.6.dp, color = color)
        kind.isActive && !GoFlowTheme.reducedMotion -> PulsingDot(color, size)
        else -> Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2
            when (kind) {
                StatusKind.NotVerified -> drawCircle(color, radius = r - 0.75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                StatusKind.Planned -> drawCircle(
                    color,
                    radius = r - 0.75.dp.toPx(),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 1.6.dp.toPx()))),
                )
                else -> {
                    drawCircle(color.copy(alpha = 0.3f), radius = r * 1.0f)
                    drawCircle(color, radius = r * 0.72f)
                }
            }
        }
    }
}

@Composable
private fun PulsingDot(color: Color, size: Dp) {
    val transition = rememberInfiniteTransition(label = "statusPulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2
            drawCircle(color.copy(alpha = 0.45f * (1f - pulse)), radius = r * (0.7f + pulse * 0.9f))
            drawCircle(color, radius = r * 0.72f)
        }
    }
}
