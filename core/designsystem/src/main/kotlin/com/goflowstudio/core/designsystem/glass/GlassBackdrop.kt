package com.goflowstudio.core.designsystem.glass

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.goflowstudio.core.designsystem.theme.GoFlowPalette
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.util.Random

/** The shared blur state. Glass surfaces sample the sources registered with it. */
internal val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Root of every Go-Flow screen: the ambient plum background, registered as the lowest glass
 * source, with [content] drawn on top.
 *
 * Source layering:
 * - zIndex 0: this background.
 * - zIndex 1: scrolling screen content ([glassContentSource]).
 *
 * Glass inside scrolling content blurs only the background. Pinned chrome (top bar and bottom
 * navigation) is outside every source, so it blurs both the background and the content scrolling
 * beneath it. Sheets and dialogs do not blur: see [NoBackdropBlur].
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val hazeState = rememberHazeState()
    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Box(modifier.fillMaxSize().background(GoFlowTheme.colors.background)) {
            AmbientBackground(Modifier.fillMaxSize().hazeSource(hazeState, zIndex = 0f))
            content()
        }
    }
}

/**
 * Turns real-time blur off for glass drawn in [content], which then uses its opaque fallback.
 * Sheets and dialogs wrap their content in it: they are separate windows over a scrim, so glass
 * inside them would otherwise sample the screen behind the overlay instead of the overlay itself.
 */
@Composable
internal fun NoBackdropBlur(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalHazeState provides null, content = content)
}

/** Marks scrolling content as a glass source, so pinned chrome blurs it. */
@Composable
fun Modifier.glassContentSource(): Modifier {
    val state = LocalHazeState.current ?: return this
    return this.hazeSource(state, zIndex = 1f)
}

/**
 * Deep plum gradient with soft rose, peach, violet and indigo glows, plus fine grain that hides
 * gradient banding. Static on purpose: an animated backdrop would force every glass surface to
 * re-blur on every frame.
 */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    val colors = GoFlowTheme.colors
    val grain = rememberGrainBrush()
    Canvas(modifier) {
        drawRect(
            Brush.verticalGradient(
                0f to colors.backgroundTop,
                0.38f to colors.backgroundMiddle,
                0.72f to Color(0xFF1C1A2B),
                1f to colors.backgroundBottom,
            ),
        )
        val w = size.width
        val h = size.height
        glow(Offset(w * 0.52f, -h * 0.06f), w * 1.0f, GoFlowPalette.GlowRose, 0.70f)
        glow(Offset(w * 0.86f, h * 0.02f), w * 0.48f, GoFlowPalette.GlowPeach, 0.32f)
        glow(Offset(-w * 0.08f, h * 0.36f), w * 0.78f, GoFlowPalette.GlowViolet, 0.42f)
        glow(Offset(w * 1.08f, h * 0.60f), w * 0.80f, GoFlowPalette.GlowMauve, 0.32f)
        glow(Offset(w * 0.18f, h * 0.98f), w * 0.92f, GoFlowPalette.GlowIndigo, 0.26f)
        drawRect(grain)
    }
}

private fun DrawScope.glow(center: Offset, radius: Float, color: Color, alpha: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = alpha),
            0.35f to color.copy(alpha = alpha * 0.62f),
            0.7f to color.copy(alpha = alpha * 0.18f),
            1f to Color.Transparent,
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** A small tile of monochrome noise, repeated. Seeded, so screenshots are reproducible. */
@Composable
private fun rememberGrainBrush(): ShaderBrush = remember {
    val size = 128
    val random = Random(20261203L)
    val pixels = IntArray(size * size) {
        val value = random.nextInt(256)
        val alpha = 6 + random.nextInt(9)
        (alpha shl 24) or (value shl 16) or (value shl 8) or value
    }
    val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}
