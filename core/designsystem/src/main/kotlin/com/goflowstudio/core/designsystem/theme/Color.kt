package com.goflowstudio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Raw palette: "Sky". A deep ocean-blue backdrop lit by sky-blue, aqua and ice glows, smoked
 * blue-teal glass and white for the main action, after the user's two reference mockups and their
 * request for a sky-blue app. Text meets WCAG contrast on glass even over the brightest part of
 * the backdrop (checked by ContrastTest).
 */
object GoFlowPalette {
    // Ocean backgrounds, darkest first
    val Ocean950 = Color(0xFF051826)
    val Ocean900 = Color(0xFF07233B)
    val Ocean850 = Color(0xFF0A2C47)
    val Ocean800 = Color(0xFF0D3656)
    val Ocean700 = Color(0xFF104569)
    val Ocean600 = Color(0xFF15577F)
    val Ocean500 = Color(0xFF1A6A99)

    // Ambient glows
    val GlowSky = Color(0xFF6FCDF8)
    val GlowIce = Color(0xFFDDF4FF)
    val GlowAzure = Color(0xFF3792E4)
    val GlowAqua = Color(0xFF55DCE6)
    val GlowCobalt = Color(0xFF2452B4)

    // Accents
    val Sky = Color(0xFF8AD8FC)
    val SkyStrong = Color(0xFF38BDF8)
    val Aqua = Color(0xFF7CEBF7)
    val Ice = Color(0xFFC4EAFD)
    val Pearl = Color(0xFFF6FBFF)

    // Text
    val TextPrimary = Color(0xFFF4FAFF)
    val TextSecondary = Color(0xFFDAEBF7)
    val TextTertiary = Color(0xFFB7D3E6)
    val Ink = Color(0xFF062235)

    // Status
    val Success = Color(0xFF63E2AC)
    val Warning = Color(0xFFF8CB78)
    val Critical = Color(0xFFFFA392)
    val Active = Color(0xFF9ADCFF)
    val Neutral = Color(0xFFB3CBDC)
}

/** One glass recipe: what is drawn behind content for a given [GlassTone]. */
@Immutable
data class GlassSpec(
    /** Tint over the blurred backdrop, when real-time blur is on. */
    val tint: Color,
    /** Fill when blur is off (the default on most phones): the static backdrop shows through it. */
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

    /** Top bar and navigation dock, which float over scrolling content. */
    Chrome,
}

@Immutable
data class GoFlowColors(
    val background: Color = GoFlowPalette.Ocean900,
    val backgroundTop: Color = Color(0xFF0E4A79),
    val backgroundMiddle: Color = Color(0xFF0C3F68),
    val backgroundLow: Color = Color(0xFF0A2F52),
    val backgroundBottom: Color = GoFlowPalette.Ocean950,

    val textPrimary: Color = GoFlowPalette.TextPrimary,
    val textSecondary: Color = GoFlowPalette.TextSecondary,
    val textTertiary: Color = GoFlowPalette.TextTertiary,

    /** Solid white used for the main action and selected items, with [onPrimary] content. */
    val primary: Color = GoFlowPalette.Pearl,
    val onPrimary: Color = GoFlowPalette.Ink,

    val accent: Color = GoFlowPalette.Sky,
    val accentStrong: Color = GoFlowPalette.SkyStrong,
    val accentAqua: Color = GoFlowPalette.Aqua,
    val accentIce: Color = GoFlowPalette.Ice,

    val success: Color = GoFlowPalette.Success,
    val warning: Color = GoFlowPalette.Warning,
    val critical: Color = GoFlowPalette.Critical,
    val active: Color = GoFlowPalette.Active,
    val neutral: Color = GoFlowPalette.Neutral,

    val divider: Color = Color.White.copy(alpha = 0.10f),
    val scrim: Color = Color(0xFF020C14).copy(alpha = 0.64f),

    val glassSubtle: GlassSpec = GlassSpec(
        tint = Color(0xFF062239).copy(alpha = 0.62f),
        fallback = Color(0xFF062239).copy(alpha = 0.64f),
        highlightTop = Color.White.copy(alpha = 0.09f),
        highlightBottom = Color.White.copy(alpha = 0.025f),
        borderTop = Color.White.copy(alpha = 0.30f),
        borderBottom = Color.White.copy(alpha = 0.08f),
        blurRadiusDp = 16f,
    ),
    val glassRegular: GlassSpec = GlassSpec(
        tint = Color(0xFF05213A).copy(alpha = 0.62f),
        fallback = Color(0xFF05213A).copy(alpha = 0.68f),
        highlightTop = Color.White.copy(alpha = 0.085f),
        highlightBottom = Color.White.copy(alpha = 0.02f),
        borderTop = Color.White.copy(alpha = 0.32f),
        borderBottom = Color.White.copy(alpha = 0.07f),
        blurRadiusDp = 22f,
    ),
    val glassRaised: GlassSpec = GlassSpec(
        tint = Color(0xFF07243D).copy(alpha = 0.78f),
        fallback = Color(0xFF082840).copy(alpha = 0.97f),
        highlightTop = Color.White.copy(alpha = 0.08f),
        highlightBottom = Color.White.copy(alpha = 0.02f),
        borderTop = Color.White.copy(alpha = 0.30f),
        borderBottom = Color.White.copy(alpha = 0.08f),
        blurRadiusDp = 30f,
    ),
    val glassChrome: GlassSpec = GlassSpec(
        tint = Color(0xFF051E33).copy(alpha = 0.74f),
        // Content scrolls under the bars, so without blur they must be nearly opaque or text ghosts through.
        fallback = Color(0xFF07233B).copy(alpha = 0.98f),
        highlightTop = Color.White.copy(alpha = 0.08f),
        highlightBottom = Color.White.copy(alpha = 0.03f),
        borderTop = Color.White.copy(alpha = 0.30f),
        borderBottom = Color.White.copy(alpha = 0.09f),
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
