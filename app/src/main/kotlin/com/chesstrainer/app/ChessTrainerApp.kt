package com.chesstrainer.app

import android.app.Application
import android.content.ComponentCallbacks2
import com.chesstrainer.app.di.AppContainer

class ChessTrainerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.resumeBackgroundWork()
    }

    /** Leaving the app (or the system running low) frees the engine and the AI coach; both restart when needed. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            container.releaseEngineIfIdle()
            container.releaseAiCoach()
        }
    }
}
