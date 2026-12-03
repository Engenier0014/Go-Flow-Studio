package com.goflowstudio.core.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.goflowstudio.core.model.StatusRules

/** What Go-Flow can learn about browser apps: only installation, through package visibility. */
interface BrowserAppSource {
    /** The installed Lemur Browser version name, `""` if installed without one, or `null` if not installed. */
    fun lemurVersion(): String?

    /** Whether any app can open https links. */
    fun anyBrowserAvailable(): Boolean
}

class AndroidBrowserAppSource(private val context: Context) : BrowserAppSource {

    override fun lemurVersion(): String? {
        val info = packageInfo(StatusRules.LEMUR_PACKAGE) ?: return null
        return info.versionName.orEmpty()
    }

    override fun anyBrowserAvailable(): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(StatusRules.FLOW_URL))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val pm = context.packageManager
        val matches = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return matches.isNotEmpty()
    }

    private fun packageInfo(packageName: String): PackageInfo? = try {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
        }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}
