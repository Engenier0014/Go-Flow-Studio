package com.goflowstudio.core.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

sealed interface LaunchResult {
    /** @property usedPreferredApp Whether the preferred app (for example Lemur Browser) handled it. */
    data class Opened(val usedPreferredApp: Boolean) : LaunchResult

    data class Failed(val reason: String) : LaunchResult
}

/** Opens other apps. Go-Flow never reads anything back from them. */
class ExternalLauncher(private val context: Context) {

    /** Opens [url], preferring [preferredPackage] when it is installed and can handle it. */
    fun openUrl(url: String, preferredPackage: String? = null): LaunchResult {
        val base = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (preferredPackage != null && start(Intent(base).setPackage(preferredPackage))) {
            return LaunchResult.Opened(usedPreferredApp = true)
        }
        return if (start(base)) {
            LaunchResult.Opened(usedPreferredApp = false)
        } else {
            LaunchResult.Failed("No app on this device can open web links.")
        }
    }

    /** Opens the Google Play listing of [packageName], or its web page when Play is unavailable. */
    fun openStoreListing(packageName: String): LaunchResult {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (start(market)) return LaunchResult.Opened(usedPreferredApp = true)
        return openUrl("https://play.google.com/store/apps/details?id=$packageName")
    }

    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
