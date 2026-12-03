package com.goflowstudio.feature.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * The Home hero: a stack of rounded frames, the front one an abstract, slowly moving scene of
 * light ribbons over a glowing horizon, with a miniature timeline. Decorative only, so it is
 * hidden from screen readers, and it stands still when motion is reduced.
 */
@Composable
internal fun HeroArtwork(modifier: Modifier = Modifier) {
    val reduced = GoFlowTheme.reducedMotion
    val time = if (reduced) {
        0.18f
    } else {
        val transition = rememberInfiniteTransition(label = "hero")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing)),
            label = "heroTime",
        ).value
    }
    val frame = RoundedCornerShape(30.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(272.dp)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        // Back frames: frosted glass, fanned out to the right.
        Box(
            Modifier
                .size(width = 196.dp, height = 226.dp)
                .offset(x = 40.dp, y = 4.dp)
                .graphicsLayer { rotationZ = 10f }
                .glass(frame, GlassTone.Subtle),
        )
        Box(
            Modifier
                .size(width = 200.dp, height = 230.dp)
                .offset(x = 20.dp, y = 2.dp)
                .graphicsLayer { rotationZ = 4.5f }
                .clip(frame)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFB9A3EA).copy(alpha = 0.55f), Color(0xFFE7A3C6).copy(alpha = 0.40f), Color(0xFFF4C3A6).copy(alpha = 0.30f)),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.28f), frame),
        )
        // Front frame: the animated scene.
        Box(
            Modifier
                .size(width = 206.dp, height = 236.dp)
                .graphicsLayer { rotationZ = -3f }
                .clip(frame)
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))), frame),
        ) {
            Canvas(Modifier.fillMaxSize()) { drawScene(time) }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(GoFlowTheme.colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GoFlowIcons.SparkleFilled, contentDescription = null, modifier = Modifier.size(17.dp), tint = GoFlowTheme.colors.onPrimary)
            }
        }
    }
}

private val Sky = Brush.verticalGradient(
    0f to Color(0xFF221C44),
    0.38f to Color(0xFF47358C),
    0.58f to Color(0xFFA866AE),
    0.66f to Color(0xFFF0AE97),
    0.665f to Color(0xFF8C5AA6),
    1f to Color(0xFF241C42),
)

private val RibbonColors = listOf(
    listOf(Color(0xFFC8B9FF), Color(0xFFF3A9D2), Color(0xFFFFD0B5)),
    listOf(Color(0xFF9F8CF0), Color(0xFFE48FC2)),
    listOf(Color(0xFFFFE1CC), Color(0xFFC9B4FF)),
)

private fun DrawScope.drawScene(time: Float) {
    val w = size.width
    val h = size.height
    val phase = time * 2f * PI.toFloat()
    drawRect(Sky)

    // Glowing sun on the horizon, gently breathing.
    val sunCenter = Offset(w * 0.5f, h * 0.665f)
    val breathe = 1f + 0.04f * sin(phase * 2f)
    val halo = w * 0.62f * breathe
    drawCircle(
        Brush.radialGradient(
            0f to Color(0xFFFFC6AE).copy(alpha = 0.75f),
            0.35f to Color(0xFFE98BBE).copy(alpha = 0.35f),
            1f to Color.Transparent,
            center = sunCenter,
            radius = halo,
        ),
        radius = halo,
        center = sunCenter,
    )
    val sun = w * 0.16f * breathe
    drawCircle(
        Brush.radialGradient(
            0f to Color.White,
            0.55f to Color(0xFFFFE0CF),
            1f to Color(0xFFFFB79C).copy(alpha = 0f),
            center = sunCenter,
            radius = sun,
        ),
        radius = sun,
        center = sunCenter,
    )

    // Reflection streaks below the horizon.
    for (i in 0 until 5) {
        val y = h * (0.70f + i * 0.045f)
        val half = w * (0.22f - i * 0.03f) * (1f + 0.08f * sin(phase + i))
        drawLine(
            Color(0xFFFFD2BE).copy(alpha = 0.55f - i * 0.09f),
            Offset(w * 0.5f - half, y),
            Offset(w * 0.5f + half, y),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Flowing light ribbons.
    for (i in RibbonColors.indices) {
        val baseY = h * (0.22f + i * 0.11f)
        val amp = h * 0.07f
        val p = phase + i * 1.9f
        val path = Path().apply {
            moveTo(-w * 0.1f, baseY + amp * sin(p))
            cubicTo(
                w * 0.25f, baseY - amp * 1.6f * sin(p + 1.1f),
                w * 0.62f, baseY + amp * 1.8f * sin(p + 2.3f),
                w * 1.1f, baseY - amp * sin(p + 0.7f),
            )
        }
        val brush = Brush.horizontalGradient(RibbonColors[i])
        drawPath(path, brush, alpha = 0.16f, style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, brush, alpha = 0.32f, style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, brush, alpha = 0.95f, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    }

    // Distant sparkles.
    val stars = listOf(0.14f to 0.12f, 0.31f to 0.07f, 0.72f to 0.15f, 0.86f to 0.33f, 0.09f to 0.41f, 0.55f to 0.05f)
    stars.forEachIndexed { i, (x, y) ->
        val twinkle = 0.45f + 0.45f * sin(phase * 3f + i * 1.7f).coerceAtLeast(0f)
        drawCircle(Color.White.copy(alpha = twinkle), radius = (1.1f + (i % 3) * 0.5f).dp.toPx(), center = Offset(w * x, h * y))
    }

    drawTimeline(time)
}

/** A miniature glass timeline with four clip slices and a moving playhead. */
private fun DrawScope.drawTimeline(time: Float) {
    val w = size.width
    val h = size.height
    val margin = 12.dp.toPx()
    val barHeight = 34.dp.toPx()
    val top = h - margin - barHeight
    val left = margin
    val width = w - margin * 2
    val radius = CornerRadius(12.dp.toPx())
    drawRoundRect(Color(0xFF1B1530).copy(alpha = 0.55f), Offset(left, top), Size(width, barHeight), radius)
    drawRoundRect(Color.White.copy(alpha = 0.28f), Offset(left, top), Size(width, barHeight), radius, style = Stroke(1.dp.toPx()))

    val pad = 5.dp.toPx()
    val gap = 3.dp.toPx()
    val slices = 4
    val sliceWidth = (width - pad * 2 - gap * (slices - 1)) / slices
    val sliceColors = listOf(
        listOf(Color(0xFF5B45A8), Color(0xFFB96BB2)),
        listOf(Color(0xFFB96BB2), Color(0xFFF0A890)),
        listOf(Color(0xFF7D5BC4), Color(0xFFE08FC0)),
        listOf(Color(0xFF3E3480), Color(0xFF8F6CD0)),
    )
    for (i in 0 until slices) {
        val x = left + pad + i * (sliceWidth + gap)
        drawRoundRect(
            Brush.verticalGradient(sliceColors[i], startY = top, endY = top + barHeight),
            Offset(x, top + pad),
            Size(sliceWidth, barHeight - pad * 2),
            CornerRadius(7.dp.toPx()),
        )
    }
    val progress = 0.12f + 0.76f * time
    val x = left + pad + (width - pad * 2) * progress
    drawLine(Color.White, Offset(x, top - 5.dp.toPx()), Offset(x, top + barHeight + 1.dp.toPx()), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(Color.White, radius = 3.5.dp.toPx(), center = Offset(x, top - 5.dp.toPx()))
}
