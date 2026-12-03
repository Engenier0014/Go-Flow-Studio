package com.goflowstudio.core.designsystem.brand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goflowstudio.core.designsystem.theme.GoFlowPalette
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/** The brand gradient: lavender to rose to peach. */
val BrandGradientColors = listOf(GoFlowPalette.Lavender, GoFlowPalette.Pink, GoFlowPalette.Peach)

/**
 * The Go-Flow Studio mark: a rounded play shape inside an open ribbon of light that "flows"
 * around it. Drawn in code, so it stays sharp at every size.
 */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val gradient = Brush.linearGradient(
            colors = BrandGradientColors,
            start = Offset(0f, s),
            end = Offset(s, 0f),
        )
        // Ribbon: an open ring that starts thin at the lower left and swells as it flows around.
        val ribbon = s * 0.085f
        val inset = ribbon / 2f + s * 0.03f
        drawArc(
            brush = gradient,
            startAngle = 128f,
            sweepAngle = 284f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(s - inset * 2, s - inset * 2),
            style = Stroke(width = ribbon, cap = StrokeCap.Round),
        )
        // Spark at the ribbon's open end.
        drawCircle(brush = gradient, radius = ribbon * 0.62f, center = Offset(s * 0.2f, s * 0.8f))
        // Play shape, rounded by a round-joined stroke over the fill.
        val play = Path().apply {
            moveTo(s * 0.415f, s * 0.335f)
            lineTo(s * 0.415f, s * 0.665f)
            lineTo(s * 0.69f, s * 0.5f)
            close()
        }
        drawPath(play, gradient)
        drawPath(play, gradient, style = Stroke(width = s * 0.075f, join = StrokeJoin.Round))
    }
}

/** "Go-Flow Studio": bold name, light descriptor. */
@Composable
fun BrandWordmark(modifier: Modifier = Modifier, markSize: Dp = 30.dp, fontSize: TextUnit = 19.sp) {
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = "Go-Flow Studio" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BrandMark(size = markSize)
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Go-Flow") }
                withStyle(SpanStyle(fontWeight = FontWeight.Light)) { append(" Studio") }
            },
            style = GoFlowTheme.typography.title.copy(fontSize = fontSize),
            color = GoFlowTheme.colors.textPrimary,
        )
    }
}
