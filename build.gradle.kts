// Top-level build file. Each module applies the plugins it needs.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    // Declared (not applied) so that every module resolves the same Kotlin Gradle Plugin version.
    // AGP 9 compiles Kotlin itself, so Android modules do not apply kotlin-android.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
