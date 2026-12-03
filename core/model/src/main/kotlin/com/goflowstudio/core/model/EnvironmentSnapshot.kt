package com.goflowstudio.core.model

/**
 * Facts that Go-Flow actually checked on this device. Everything the status rules report is
 * derived from these values, so nothing is shown as working unless it was observed.
 *
 * @property online The device has a network with internet capability.
 * @property lemurInstalled The Lemur Browser package is installed (package-visibility query).
 * @property lemurVersion The installed Lemur version name, when it could be read.
 * @property otherBrowserAvailable Some app can open https links.
 * @property extensionImported An extension package was imported into Go-Flow (Phase 3 adds import).
 */
data class EnvironmentSnapshot(
    val online: Boolean,
    val lemurInstalled: Boolean,
    val lemurVersion: String? = null,
    val otherBrowserAvailable: Boolean = false,
    val extensionImported: Boolean = false,
)
