package com.goflowstudio.app

import android.content.Context
import com.goflowstudio.core.data.AndroidBrowserAppSource
import com.goflowstudio.core.data.AndroidConnectivitySource
import com.goflowstudio.core.data.AppearanceRepository
import com.goflowstudio.core.data.ExternalLauncher
import com.goflowstudio.core.data.StorageRepository
import com.goflowstudio.core.data.SystemStatusRepository
import com.goflowstudio.core.data.project.ProjectRepository
import com.goflowstudio.feature.browser.BrowserActions
import com.goflowstudio.feature.browser.LauncherBrowserActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * The app's dependencies, wired by hand. Tests build one from fakes with the primary constructor.
 *
 * Nothing here holds a credential: provider keys arrive in later phases and will live in
 * Android Keystore-backed storage, never in source code.
 */
class AppContainer(
    val systemStatus: SystemStatusRepository,
    val appearance: AppearanceRepository,
    val storage: StorageRepository,
    val browserActions: BrowserActions,
    /** Video projects saved on this phone. */
    val projects: ProjectRepository,
    /** Shown in Settings → About, for example "0.1.0-phase1 (1)". */
    val appVersion: String,
) {
    companion object {
        fun create(context: Context): AppContainer {
            val app = context.applicationContext
            // Lives as long as the process; status checks stop 5 s after the last screen stops watching.
            val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            return AppContainer(
                systemStatus = SystemStatusRepository(
                    connectivity = AndroidConnectivitySource(app),
                    browsers = AndroidBrowserAppSource(app),
                    scope = applicationScope,
                ),
                appearance = AppearanceRepository(app),
                storage = StorageRepository(app),
                browserActions = LauncherBrowserActions(ExternalLauncher(app)),
                projects = ProjectRepository.open(app),
                appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            )
        }
    }
}
