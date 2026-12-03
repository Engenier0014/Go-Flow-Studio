package com.goflowstudio.core.data

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.goflowstudio.core.model.StatusRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AndroidBrowserAppSourceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val source = AndroidBrowserAppSource(context)

    @Test
    fun lemurIsReportedMissingWhenNotInstalled() {
        assertNull(source.lemurVersion())
    }

    @Test
    fun lemurVersionIsReadFromThePackage() {
        install(StatusRules.LEMUR_PACKAGE, versionName = "2.4.1")
        assertEquals("2.4.1", source.lemurVersion())
    }

    @Test
    fun lemurWithoutVersionNameIsStillInstalled() {
        install(StatusRules.LEMUR_PACKAGE, versionName = null)
        assertEquals("", source.lemurVersion())
    }

    @Test
    fun anotherPackageIsNotMistakenForLemur() {
        install("com.lemurbrowser.exts.fake", versionName = "1.0")
        assertNull(source.lemurVersion())
    }

    @Test
    fun browserAvailabilityFollowsHttpsLinkHandlers() {
        assertFalse(source.anyBrowserAvailable())

        val view = Intent(Intent.ACTION_VIEW, Uri.parse(StatusRules.FLOW_URL)).addCategory(Intent.CATEGORY_BROWSABLE)
        val browser = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "org.example.browser"
                name = "org.example.browser.MainActivity"
                applicationInfo = ApplicationInfo().apply { packageName = "org.example.browser" }
            }
        }
        shadowOf(context.packageManager).addResolveInfoForIntent(view, browser)

        assertTrue(source.anyBrowserAvailable())
    }

    private fun install(packageName: String, versionName: String?) {
        val info = PackageInfo().apply {
            this.packageName = packageName
            this.versionName = versionName
            applicationInfo = ApplicationInfo().apply { this.packageName = packageName }
        }
        shadowOf(context.packageManager).installPackage(info)
    }
}
