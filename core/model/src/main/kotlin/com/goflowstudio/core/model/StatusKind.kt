package com.goflowstudio.core.model

/**
 * The state of one part of the production system.
 *
 * The first eight values are the states named in the product brief. The last four keep the UI
 * honest: something that is being checked, cannot be verified from Go-Flow, is not ready, or has
 * not been built yet is never shown as connected.
 */
enum class StatusKind(val label: String, val isPositive: Boolean = false, val isActive: Boolean = false) {
    Connected("Connected", isPositive = true),
    Ready("Ready", isPositive = true),
    NotConfigured("Not configured"),
    Offline("Offline"),
    NeedsAttention("Needs attention"),
    Running("Running", isActive = true),
    Generating("Generating", isActive = true),
    Downloading("Downloading", isActive = true),

    /** A check is in progress. */
    Checking("Checking…"),

    /** Go-Flow has no way to confirm this from where it runs. */
    NotVerified("Not verified"),

    /** A combined state whose conditions are not all verified. */
    NotReady("Not ready"),

    /** The feature is not built yet. */
    Planned("Planned"),
}
