package com.goflowstudio.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.goflowstudio.core.designsystem.R

/**
 * Urbanist, a geometric sans-serif under the SIL Open Font License 1.1 (see
 * `assets/licenses/urbanist-OFL.txt`). One variable file covers every weight; Compose sets the
 * `wght` axis from each [Font]'s weight.
 */
val Urbanist: FontFamily = FontFamily(
    Font(R.font.urbanist_variable, FontWeight.Light),
    Font(R.font.urbanist_variable, FontWeight.Normal),
    Font(R.font.urbanist_variable, FontWeight.Medium),
    Font(R.font.urbanist_variable, FontWeight.SemiBold),
    Font(R.font.urbanist_variable, FontWeight.Bold),
    Font(R.font.urbanist_variable, FontWeight.ExtraBold),
)

/** Go-Flow text styles. Light display weights paired with bold accents, as in the reference. */
@Immutable
data class GoFlowTypography(
    /** Hero headline, for example "Imagine it. We'll create it." */
    val hero: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.Light, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = (-0.02).em),
    /** Large screen titles. */
    val display: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.Light, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.015).em),
    val headline: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    val title: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 24.sp),
    val titleSmall: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
    val bodyLarge: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 23.sp),
    val body: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    val bodySmall: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    val label: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.01.em),
    val labelSmall: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.02.em),
    /** Small uppercase-style captions above sections. */
    val overline: TextStyle = TextStyle(fontFamily = Urbanist, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.12.em),
)

internal fun GoFlowTypography.toMaterial(): Typography = Typography(
    displayLarge = hero,
    displayMedium = display,
    displaySmall = display.copy(fontSize = 30.sp, lineHeight = 36.sp),
    headlineLarge = headline.copy(fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = headline,
    headlineSmall = headline.copy(fontSize = 21.sp, lineHeight = 27.sp),
    titleLarge = title,
    titleMedium = titleSmall,
    titleSmall = titleSmall.copy(fontSize = 15.sp),
    bodyLarge = bodyLarge,
    bodyMedium = body,
    bodySmall = bodySmall,
    labelLarge = label,
    labelMedium = labelSmall.copy(fontSize = 13.sp),
    labelSmall = labelSmall,
)
