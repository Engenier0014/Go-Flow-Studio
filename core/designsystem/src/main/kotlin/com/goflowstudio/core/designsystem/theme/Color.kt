package com.goflowstudio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Raw palette. Sampled from the approved glassmorphism reference (deep plum base, lavender,
 * mauve and rose glows, pearl highlights) and adjusted so that text meets WCAG AA contrast on glass,
 * even over the brightest part of the backdrop (checked by ContrastTest).
 */
object GoFlowPalette {
    // Deep plum backgrounds
    val Plum950 = Color(0xFF14131D)
    val Plum900 = Color(0xFF1B1928)
    val Plum850 = Color(0xFF221E31)
    val Plum800 = Color(0xFF2A2540)
    val Plum700 = Color(0xFF3A2D55)
    val Plum600 = Color(0xFF4F3A70)
    val Plum500 = Color(0xFF664A85)

    // Ambient glows
    val GlowRose = Color(0xFF9C5089)
    val GlowMauve = Color(0xFF8B6AA0)
    val GlowViolet = Color(0xFF6C50B4)
    val GlowPeach = Color(0xFFE29A86)
    val GlowIndigo = Color(0xFF4E58B8)

    // Accents
    val Lavender = Color(0xFFC9BDF4)
    val Violet = Color(0xFF9479E0)
    val Pink = Color(0xFFEBA6CD)
    val Peach = Color(0xFFF6BEA2)
    val Pearl = Color(0xFFF6F3FB)

    // Text
    val TextPrimary = Color(0xFFF7F4FC)
    val TextSecondary = Color(0xFFDCD4E9)
    val TextTertiary = Color(0xFFC2B9D5)
    val Ink = Color(0xFF211A2D)

    // Status
    val Success = Color(0xFF6FD7A9)
    val Warning = Color(0xFFF2C077)
    val Critical = Color(0xFFF7978A)
    val Active = Color(0xFFA9BCFF)
    val Neutral = Color(0xFFBCB2D0)
}

/** One glass recipe: what is drawn behind content for a given [GlassTone]. */
@Immutable
data class GlassSpec(
    /** Tint over the blurred backdrop. */
    val tint: Color,
    /** Fill used when real-time blur is off or unavailable: more opaque, so text stays readable. */
    val fallback: Color,
    /** Top-to-bottom sheen drawn over the fill. */
    val highlightTop: Color,
    val highlightBottom: Color,
    /** Luminous edge, brighter at the top. */
    val borderTop: Color,
    val borderBottom: Color,
    val blurRadiusDp: Float,
)

/** How prominent a glass surface is. */
enum class GlassTone {
    /** Chips, small controls and nested tiles. */
    Subtle,

    /** Cards. */
    Regular,

    /** Sheets, dialogs and important panels. */
    Raised,

    /** Top bar and bottom navigation, which float over scrolling content. */
    Chrome,
}

@Immutable
data class GoFlowColors(
    val background: Color = GoFlowPalette.Plum900,
    val backgroundTop: Color = Color(0xFF3B2B52),
    val backgroundMiddle: Color = Color(0xFF241F36),
    val backgroundBottom: Color = GoFlowPalette.Plum950,

    val textPrimary: Color = GoFlowPalette.TextPrimary,
    val textSecondary: Color = GoFlowPalette.TextSecondary,
    val textTertiary: Color = GoFlowPalette.TextTertiary,

    /** Solid pearl used for primary buttons and selected items, with [onPrimary] content. */
    val primary: Color = GoFlowPalette.Pearl,
    val onPrimary: Color = GoFlowPalette.Ink,

    val accent: Color = GoFlowPalette.Lavender,
    val accentStrong: Color = GoFlowPalette.Violet,
    val accentPink: Color = GoFlowPalette.Pink,
    val accentPeach: Color = GoFlowPalette.Peach,

    val success: Color = GoFlowPalette.Success,
    val warning: Color = GoFlowPalette.Warning,
    val critical: Color = GoFlowPalette.Critical,
    val active: Color = GoFlowPalette.Active,
    val neutral: Color = GoFlowPalette.Neutral,

    val divider: Color = Color.White.copy(alpha = 0.09f),
    val scrim: Color = Color(0xFF0B0A12).copy(alpha = 0.62f),

    val glassSubtle: GlassSpec = GlassSpec(
        tint = Color(0xFF1E1A2C).copy(alpha = 0.50f),
        fallback = Color(0xFF2A2440).copy(alpha = 0.78f),
        highlightTop = Color.White.copy(alpha = 0.07f),
        highlightBottom = Color.White.copy(alpha = 0.02f),
        borderTop = Color.White.copy(alpha = 0.20f),
        borderBottom = Color.White.copy(alpha = 0.06f),
        blurRadiusDp = 16f,
    ),
    val glassRegular: GlassSpec = GlassSpec(
        tint = Color(0xFF211B31).copy(alpha = 0.54f),
        fallback = Color(0xFF282239).copy(alpha = 0.84f),
        highlightTop = Color.White.copy(alpha = 0.075f),
        highlightBottom = Color.White.copy(alpha = 0.02f),
        borderTop = Color.White.copy(alpha = 0.24f),
        borderBottom = Color.White.copy(alpha = 0.06f),
        blurRadiusDp = 22f,
    ),
    val glassRaised: GlassSpec = GlassSpec(
        tint = Color(0xFF231C35).copy(alpha = 0.68f),
        fallback = Color(0xFF29223D).copy(alpha = 0.96f),
        highlightTop = Color.White.copy(alpha = 0.08f),
        highlightBottom = Color.White.copy(alpha = 0.02f),
        borderTop = Color.White.copy(alpha = 0.26f),
        borderBottom = Color.White.copy(alpha = 0.07f),
        blurRadiusDp = 30f,
    ),
    val glassChrome: GlassSpec = GlassSpec(
        tint = Color(0xFF1C1829).copy(alpha = 0.60f),
        // Content scrolls under the bars, so without blur they must be nearly opaque or text ghosts through.
        fallback = Color(0xFF221D33).copy(alpha = 0.98f),
        highlightTop = Color.White.copy(alpha = 0.07f),
        highlightBottom = Color.White.copy(alpha = 0.03f),
        borderTop = Color.White.copy(alpha = 0.22f),
        borderBottom = Color.White.copy(alpha = 0.08f),
        blurRadiusDp = 28f,
    ),
) {
    fun glass(tone: GlassTone): GlassSpec = when (tone) {
        GlassTone.Subtle -> glassSubtle
        GlassTone.Regular -> glassRegular
        GlassTone.Raised -> glassRaised
        GlassTone.Chrome -> glassChrome
    }
}
