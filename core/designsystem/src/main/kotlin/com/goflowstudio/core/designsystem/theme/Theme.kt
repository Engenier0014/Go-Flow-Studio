package com.goflowstudio.core.designsystem.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.goflowstudio.core.model.GlassBlurMode
import com.goflowstudio.core.model.MotionPreference

/**
 * How glass is rendered on this device.
 *
 * @property blurEnabled Whether real-time backdrop blur is used. When false, glass is drawn with
 * a more opaque tint so text stays readable.
 * @property blurSupported Whether the platform can blur at all (Android 12+, API 31).
 */
@Immutable
data class GlassConfig(
    val blurEnabled: Boolean,
    val blurSupported: Boolean,
)

val LocalGoFlowColors = staticCompositionLocalOf { GoFlowColors() }
val LocalGoFlowTypography = staticCompositionLocalOf { GoFlowTypography() }
val LocalGoFlowSpacing = staticCompositionLocalOf { GoFlowSpacing() }
val LocalGoFlowShapes = staticCompositionLocalOf { GoFlowShapes() }
val LocalGlassConfig = staticCompositionLocalOf { GlassConfig(blurEnabled = false, blurSupported = false) }

/** True when decorative motion should be reduced (system setting or the in-app preference). */
val LocalReducedMotion = staticCompositionLocalOf { false }

object GoFlowTheme {
    val colors: GoFlowColors
        @Composable @ReadOnlyComposable get() = LocalGoFlowColors.current
    val typography: GoFlowTypography
        @Composable @ReadOnlyComposable get() = LocalGoFlowTypography.current
    val spacing: GoFlowSpacing
        @Composable @ReadOnlyComposable get() = LocalGoFlowSpacing.current
    val shapes: GoFlowShapes
        @Composable @ReadOnlyComposable get() = LocalGoFlowShapes.current
    val glass: GlassConfig
        @Composable @ReadOnlyComposable get() = LocalGlassConfig.current
    val reducedMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalReducedMotion.current
}

/**
 * The Go-Flow Studio theme: a dark glassmorphism look on top of a heavily themed Material 3.
 */
@Composable
fun GoFlowTheme(
    blurMode: GlassBlurMode = GlassBlurMode.Auto,
    motionPreference: MotionPreference = MotionPreference.System,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val glass = remember(blurMode, inspection) { resolveGlassConfig(context, blurMode, inspection) }
    val systemReduced = remember(context) { isSystemAnimationOff(context) }
    val reducedMotion = motionPreference == MotionPreference.Reduced || systemReduced

    val colors = remember { GoFlowColors() }
    val typography = remember { GoFlowTypography() }
    val shapes = remember { GoFlowShapes() }
    val scheme = remember(colors) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = GoFlowPalette.Ocean600,
            onPrimaryContainer = colors.textPrimary,
            secondary = colors.accent,
            onSecondary = colors.onPrimary,
            tertiary = colors.accentAqua,
            onTertiary = colors.onPrimary,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = GoFlowPalette.Ocean850,
            onSurface = colors.textPrimary,
            surfaceVariant = GoFlowPalette.Ocean800,
            onSurfaceVariant = colors.textSecondary,
            surfaceContainer = GoFlowPalette.Ocean850,
            surfaceContainerHigh = GoFlowPalette.Ocean800,
            surfaceContainerLow = GoFlowPalette.Ocean900,
            outline = colors.textTertiary,
            outlineVariant = colors.divider,
            error = colors.critical,
            onError = colors.onPrimary,
            scrim = colors.scrim,
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = typography.toMaterial(),
        shapes = Shapes(
            extraSmall = shapes.small,
            small = shapes.small,
            medium = shapes.medium,
            large = shapes.large,
            extraLarge = shapes.extraLarge,
        ),
    ) {
        CompositionLocalProvider(
            LocalGoFlowColors provides colors,
            LocalGoFlowTypography provides typography,
            LocalGoFlowSpacing provides GoFlowSpacing(),
            LocalGoFlowShapes provides shapes,
            LocalGlassConfig provides glass,
            LocalReducedMotion provides reducedMotion,
            LocalContentColor provides colors.textPrimary,
            LocalTextStyle provides typography.body,
            content = content,
        )
    }
}

internal fun resolveGlassConfig(context: Context, mode: GlassBlurMode, inspection: Boolean): GlassConfig {
    val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !inspection
    val enabled = when (mode) {
        GlassBlurMode.Off -> false
        GlassBlurMode.On -> supported
        GlassBlurMode.Auto -> supported && isHighPerformanceDevice(context)
    }
    return GlassConfig(blurEnabled = enabled, blurSupported = supported)
}

/**
 * Real-time blur re-renders every frame something moves beneath the glass, which budget GPUs
 * cannot sustain while scrolling. Auto therefore enables it only on phones that declare an Android
 * media performance class (a certified high-end device) and are not low-RAM devices. Everyone else
 * gets the same glass without blur, which looks almost identical over the static backdrop.
 */
internal fun isHighPerformanceDevice(context: Context): Boolean {
    val lowRam = context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
    val performanceClass = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.VERSION.MEDIA_PERFORMANCE_CLASS else 0
    return !lowRam && performanceClass >= Build.VERSION_CODES.S
}

/** The system "Remove animations" setting sets the animator duration scale to 0. */
internal fun isSystemAnimationOff(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
