package com.goflowstudio.core.model

/** How glass surfaces are drawn. */
enum class GlassBlurMode(val label: String) {
    /** Real-time blur on Android 12+ devices that are not marked as low-RAM. */
    Auto("Auto"),

    /** Real-time blur whenever the platform supports it (Android 12+). */
    On("On"),

    /** Tinted glass without blur. Cheapest on battery and GPU. */
    Off("Off"),
}

/** Whether decorative motion follows the system setting or is always reduced. */
enum class MotionPreference(val label: String) {
    System("System"),
    Reduced("Reduced"),
}

data class AppearanceSettings(
    val blurMode: GlassBlurMode = GlassBlurMode.Auto,
    val motion: MotionPreference = MotionPreference.System,
)
