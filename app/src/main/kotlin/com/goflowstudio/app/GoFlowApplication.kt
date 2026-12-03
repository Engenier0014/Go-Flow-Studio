package com.goflowstudio.app

import android.app.Application

/** Creates the app-wide dependencies once per process. */
class GoFlowApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer.create(this)
    }
}
