package com.mijo.recipebox

import android.app.Application
import android.os.StrictMode

class RecipeBoxApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            // Debugging aid: logs disk/network access made by mistake on the main thread.
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder().detectDiskWrites().detectNetwork().penaltyLog().build()
            )
        }
        container = AppContainer(this)
        container.seedIfNeeded()
    }
}
