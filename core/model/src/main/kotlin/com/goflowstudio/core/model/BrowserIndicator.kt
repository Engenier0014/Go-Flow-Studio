package com.goflowstudio.core.model

/** The browser checks listed in the product brief, in display order. */
enum class BrowserIndicator(val title: String) {
    BrowserOnline("Browser online"),
    FlowWebsiteLoaded("Flow website loaded"),
    UserSignedIn("User signed in"),
    ExtensionInstalled("Extension installed"),
    ExtensionEnabled("Extension enabled"),
    ExtensionRunning("Extension running"),
    ProductionReady("Production ready"),
}

data class BrowserIndicatorState(
    val indicator: BrowserIndicator,
    val kind: StatusKind,
    val detail: String,
)
