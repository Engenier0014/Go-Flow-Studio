package com.goflowstudio.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG 2.2 contrast checks. Glass is translucent, so what lies behind it matters: every check
 * composites the surface over the brightest part of the ambient background it can sit on.
 *
 * Thresholds: 4.5:1 for normal text (AA), 7:1 for primary text and buttons (AAA), and 3:1 for
 * status dots, which are graphics with a text label beside them (WCAG 1.4.11).
 */
class ContrastTest {

    private val colors = GoFlowColors()

    /**
     * Just under the top bar, where the sky and ice glows overlap: the brightest backdrop that
     * scrolling content reaches (the glows' peaks lie above the top edge of the screen). Rendered
     * values 100 dp from the top of a phone are about sky 0.12 and ice 0.03; these bounds leave a
     * margin.
     */
    private val underContent = backdrop(sky = 0.16f, ice = 0.06f)

    /** The very top of the screen, behind the status bar and the top bar (rendered: 0.31 / 0.19). */
    private val underChrome = backdrop(sky = 0.36f, ice = 0.22f)

    private val contentTones = listOf(GlassTone.Subtle, GlassTone.Regular, GlassTone.Raised)

    @Test
    fun textOnContentGlassMeetsAa() {
        for (tone in contentTones) for (blurred in listOf(true, false)) {
            val surface = surface(tone, underContent, blurred)
            val where = "$tone glass (blur ${if (blurred) "on" else "off"})"
            assertContrast("primary text on $where", colors.textPrimary, surface, 7.0)
            assertContrast("secondary text on $where", colors.textSecondary, surface, 4.5)
            assertContrast("tertiary text on $where", colors.textTertiary, surface, 4.5)
            assertContrast("accent text on $where", colors.accent, surface, 4.5)
        }
    }

    @Test
    fun chromeTextMeetsAa() {
        for (blurred in listOf(true, false)) {
            val surface = surface(GlassTone.Chrome, underChrome, blurred)
            assertContrast("primary text on chrome", colors.textPrimary, surface, 7.0)
            assertContrast("secondary text on chrome", colors.textSecondary, surface, 4.5)
            assertContrast("tertiary text on chrome", colors.textTertiary, surface, 4.5)
        }
    }

    @Test
    fun textOnBareBackgroundMeetsAa() {
        assertContrast("primary text on the background", colors.textPrimary, underContent, 4.5)
        assertContrast("secondary text on the background", colors.textSecondary, underContent, 4.5)
    }

    @Test
    fun statusPillLabelsMeetAa() {
        val statuses = listOf(colors.success, colors.warning, colors.critical, colors.active, colors.neutral)
        for (tone in contentTones) for (status in statuses) {
            // GlassStatusIndicator fills the pill with the status colour at 16 % behind its label.
            val pill = over(status.copy(alpha = 0.16f), surface(tone, underContent, blurred = true))
            assertContrast("status label on $tone glass, pill $status", colors.textPrimary, pill, 4.5)
        }
    }

    @Test
    fun statusDotsStandOutFromGlass() {
        val statuses = mapOf(
            "success" to colors.success, "warning" to colors.warning, "critical" to colors.critical,
            "active" to colors.active, "neutral" to colors.neutral,
        )
        for (tone in contentTones) for ((name, status) in statuses) {
            assertContrast("$name dot on $tone glass", status, surface(tone, underContent, blurred = true), 3.0)
        }
    }

    @Test
    fun primaryButtonMeetsAaa() {
        assertContrast("ink on pearl", colors.onPrimary, colors.primary, 7.0)
    }

    @Test
    fun contrastFormulaMatchesKnownValues() {
        assertEquals(21.0, contrast(Color.Black, Color.White))
        assertEquals(1.0, contrast(Color(0xFF777777), Color(0xFF777777)))
        assertEquals(4.48, contrast(Color(0xFF777777), Color.White)) // the classic "almost AA" grey
    }

    private fun assertEquals(expected: Double, actual: Double) =
        org.junit.Assert.assertEquals(expected, actual, 0.01)

    private fun backdrop(sky: Float, ice: Float): Color {
        var c = colors.backgroundTop
        c = over(GoFlowPalette.GlowSky.copy(alpha = sky), c)
        c = over(GoFlowPalette.GlowIce.copy(alpha = ice), c)
        return over(Color.White.copy(alpha = 0.03f), c) // the grain lightens the backdrop slightly
    }

    private fun surface(tone: GlassTone, behind: Color, blurred: Boolean): Color {
        val spec = colors.glass(tone)
        val fill = over(if (blurred) spec.tint else spec.fallback, behind)
        return over(spec.highlightTop, fill)
    }

    private fun assertContrast(what: String, foreground: Color, background: Color, minimum: Double) {
        val ratio = contrast(foreground, background)
        assertTrue("$what: %.2f:1 is below %.1f:1".format(ratio, minimum), ratio >= minimum)
    }

    companion object {
        /** Source-over compositing of a translucent [top] onto an opaque [bottom]. */
        fun over(top: Color, bottom: Color): Color {
            val a = top.alpha
            return Color(
                red = top.red * a + bottom.red * (1 - a),
                green = top.green * a + bottom.green * (1 - a),
                blue = top.blue * a + bottom.blue * (1 - a),
            )
        }

        fun luminance(c: Color): Double {
            fun channel(v: Float): Double = if (v <= 0.04045f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
            return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
        }

        fun contrast(a: Color, b: Color): Double {
            val la = luminance(a)
            val lb = luminance(b)
            return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
        }
    }
}
