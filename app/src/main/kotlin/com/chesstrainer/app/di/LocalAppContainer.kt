package com.chesstrainer.app.di

import androidx.compose.runtime.staticCompositionLocalOf

/** Gives composables access to app-wide dependencies. Provided once in MainActivity. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer not provided")
}
