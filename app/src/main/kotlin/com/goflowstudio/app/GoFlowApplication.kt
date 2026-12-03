package com.goflowstudio.app

import android.app.Application
import com.goflowstudio.core.designsystem.art.preloadArt
import kotlin.concurrent.thread

/** Creates the app-wide dependencies once per process. */
class GoFlowApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer.create(this)
        // Home's style cards are large images; decode them while the first frames are prepared.
        thread(name = "art-preload", priority = Thread.NORM_PRIORITY - 1) { preloadArt(resources) }
    }
}
