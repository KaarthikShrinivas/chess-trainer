package com.chesstrainer.app

import android.app.Application
import com.chesstrainer.app.di.AppContainer

class ChessTrainerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
