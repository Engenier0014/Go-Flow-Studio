package com.goflowstudio.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/**
 * A slim glass progress bar with a lavender-to-rose fill. `progress = null` means indeterminate:
 * a highlight sweeps along the track (it holds still when motion is reduced).
 */
@Composable
fun GlassProgressIndicator(
    progress: Float?,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
) {
    val colors = GoFlowTheme.colors
    val fill = Brush.horizontalGradient(listOf(colors.accent, colors.accentPink, colors.accentPeach))
    val reduced = GoFlowTheme.reducedMotion
    val semantics = if (progress != null) Modifier.progressSemantics(progress.coerceIn(0f, 1f)) else Modifier.progressSemantics()
    val phase = if (progress == null && !reduced) {
        val transition = rememberInfiniteTransition(label = "progress")
        val value by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart), label = "phase")
        value
    } else {
        0.35f
    }
    Canvas(modifier.fillMaxWidth().height(height).then(semantics)) {
        val radius = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(Color.White.copy(alpha = 0.12f), cornerRadius = radius)
        if (progress != null) {
            val width = size.width * progress.coerceIn(0f, 1f)
            if (width > 0f) drawRoundRect(fill, size = Size(width, size.height), cornerRadius = radius)
        } else {
            val segment = size.width * 0.32f
            val start = (size.width + segment) * phase - segment
            drawRoundRect(
                fill,
                topLeft = Offset(start.coerceAtLeast(0f), 0f),
                size = Size((start + segment).coerceAtMost(size.width) - start.coerceAtLeast(0f), size.height),
                cornerRadius = radius,
            )
        }
    }
}

/** A small rotating gradient arc for short waits. */
@Composable
fun GlassSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    strokeWidth: Dp = 2.5.dp,
    color: Color? = null,
) {
    val colors = GoFlowTheme.colors
    val transition = rememberInfiniteTransition(label = "spinner")
    val angle by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "angle")
    val brush = if (color != null) {
        Brush.sweepGradient(listOf(color.copy(alpha = 0f), color))
    } else {
        Brush.sweepGradient(listOf(colors.accent.copy(alpha = 0f), colors.accent, colors.accentPink))
    }
    Canvas(modifier.size(size).progressSemantics()) {
        val stroke = strokeWidth.toPx()
        rotate(angle) {
            drawArc(
                brush = brush,
                startAngle = 0f,
                sweepAngle = 300f,
                useCenter = false,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}
