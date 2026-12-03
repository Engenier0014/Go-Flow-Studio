package com.goflowstudio.core.model

/**
 * Turns checked facts into the statuses shown to the user.
 *
 * Rule: a component is Connected, Ready or Running only after a real check succeeded. In Phase 1
 * the only real checks are network connectivity and whether the Lemur Browser is installed;
 * everything else reports what is missing and which phase adds it.
 */
object StatusRules {

    /** The package name of Lemur Browser on Google Play. */
    const val LEMUR_PACKAGE = "com.lemurbrowser.exts"

    /** Google Flow's address. The extension also matches `labs.google`, where Flow used to live. */
    const val FLOW_URL = "https://flow.google.com/"

    fun productionStatus(env: EnvironmentSnapshot): List<ComponentStatus> = listOf(
        ComponentStatus(
            ProductionComponent.AiDirector,
            StatusKind.NotConfigured,
            "No AI provider connected yet",
            availableInPhase = 5,
        ),
        flowBrowserStatus(env),
        ComponentStatus(
            ProductionComponent.FlowExtension,
            if (env.extensionImported) StatusKind.NotVerified else StatusKind.NotConfigured,
            if (env.extensionImported) "Imported, not yet tested on this device" else "No extension imported yet",
            availableInPhase = 3,
        ),
        ComponentStatus(
            ProductionComponent.ElevenLabs,
            StatusKind.NotConfigured,
            "No API key added",
            availableInPhase = 7,
        ),
        ComponentStatus(
            ProductionComponent.EditingBrain,
            StatusKind.Planned,
            "The on-device editing engine is not built yet",
            availableInPhase = 7,
        ),
        ComponentStatus(
            ProductionComponent.CloudRendering,
            StatusKind.NotConfigured,
            "No render service connected",
            availableInPhase = 8,
        ),
    )

    /** Status for every [ProductionComponent] while the first check runs. */
    fun checking(): List<ComponentStatus> = ProductionComponent.entries.map {
        ComponentStatus(it, StatusKind.Checking, "Checking this device…")
    }

    private fun flowBrowserStatus(env: EnvironmentSnapshot): ComponentStatus = when {
        !env.online -> ComponentStatus(
            ProductionComponent.FlowBrowser,
            StatusKind.Offline,
            "No internet connection",
            availableInPhase = 3,
        )
        env.lemurInstalled -> ComponentStatus(
            ProductionComponent.FlowBrowser,
            StatusKind.Ready,
            listOfNotNull("Lemur Browser", env.lemurVersion).joinToString(" ") +
                " is installed · extension support not tested yet",
            availableInPhase = 3,
        )
        else -> ComponentStatus(
            ProductionComponent.FlowBrowser,
            StatusKind.NotConfigured,
            "Lemur Browser is not installed",
            availableInPhase = 3,
        )
    }

    /**
     * The seven browser indicators for the external-browser route (Lemur).
     *
     * An external browser is a separate app: Android does not let Go-Flow see which page it shows,
     * whether the user is signed in, or which extensions it runs. Those indicators therefore stay
     * [StatusKind.NotVerified] until a verifiable signal exists (Phase 3 device tests and, later,
     * validated downloads).
     */
    fun browserIndicators(env: EnvironmentSnapshot): List<BrowserIndicatorState> {
        val browser = when {
            !env.online -> BrowserIndicatorState(
                BrowserIndicator.BrowserOnline, StatusKind.Offline, "This device has no internet connection",
            )
            env.lemurInstalled -> BrowserIndicatorState(
                BrowserIndicator.BrowserOnline,
                StatusKind.Ready,
                listOfNotNull("Lemur Browser", env.lemurVersion).joinToString(" ") + " is installed and the device is online",
            )
            env.otherBrowserAvailable -> BrowserIndicatorState(
                BrowserIndicator.BrowserOnline,
                StatusKind.NotConfigured,
                "Lemur Browser is not installed. Other browsers here cannot load the extension.",
            )
            else -> BrowserIndicatorState(
                BrowserIndicator.BrowserOnline, StatusKind.NotConfigured, "No browser app was found",
            )
        }
        val needsLemur = !env.lemurInstalled
        val list = listOf(
            browser,
            BrowserIndicatorState(
                BrowserIndicator.FlowWebsiteLoaded,
                StatusKind.NotVerified,
                "An external browser does not tell other apps which page it shows",
            ),
            BrowserIndicatorState(
                BrowserIndicator.UserSignedIn,
                StatusKind.NotVerified,
                "Go-Flow never reads your Google sign-in. Check it in the browser.",
            ),
            BrowserIndicatorState(
                BrowserIndicator.ExtensionInstalled,
                if (needsLemur) StatusKind.NotConfigured else StatusKind.NotVerified,
                if (needsLemur) "Install Lemur Browser first" else "Confirmed by the device tests in Phase 3",
            ),
            BrowserIndicatorState(
                BrowserIndicator.ExtensionEnabled,
                if (needsLemur) StatusKind.NotConfigured else StatusKind.NotVerified,
                if (needsLemur) "Install Lemur Browser first" else "Confirmed by the device tests in Phase 3",
            ),
            BrowserIndicatorState(
                BrowserIndicator.ExtensionRunning,
                if (needsLemur) StatusKind.NotConfigured else StatusKind.NotVerified,
                if (needsLemur) "Install Lemur Browser first" else "Confirmed when its downloads arrive and pass validation",
            ),
        )
        return list + productionReady(list)
    }

    /** Production is ready only when every other indicator was verified as working. */
    fun productionReady(others: List<BrowserIndicatorState>): BrowserIndicatorState {
        val verified = others.filter { it.indicator != BrowserIndicator.ProductionReady }
        val allGood = verified.size == BrowserIndicator.entries.size - 1 && verified.all { it.kind.isPositive || it.kind.isActive }
        return if (allGood) {
            BrowserIndicatorState(BrowserIndicator.ProductionReady, StatusKind.Ready, "Every check above passed")
        } else {
            val open = verified.count { !(it.kind.isPositive || it.kind.isActive) }
            BrowserIndicatorState(
                BrowserIndicator.ProductionReady,
                StatusKind.NotReady,
                "$open of ${verified.size} checks are not verified yet",
            )
        }
    }
}
