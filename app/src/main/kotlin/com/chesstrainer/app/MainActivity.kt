package com.chesstrainer.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.di.AppContainer
import com.chesstrainer.app.di.LocalAppContainer
import com.chesstrainer.app.navigation.AppNavHost
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.settings.LocalHapticsEnabled
import com.chesstrainer.app.settings.ThemeMode
import com.chesstrainer.app.sound.LocalSoundPlayer
import com.chesstrainer.app.ui.theme.ChessTrainerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val container = (application as ChessTrainerApp).container
            AppRoot(container)
        }
    }

    /** Provides app-wide services and settings, then draws the app in the chosen theme. */
    @Composable
    private fun AppRoot(container: AppContainer) {
        val settings = container.appearanceSettings
        val themeMode by settings.themeMode.collectAsStateWithLifecycle()
        val boardTheme by settings.boardTheme.collectAsStateWithLifecycle()
        val haptics by settings.haptics.collectAsStateWithLifecycle()
        val dark = when (themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
        LaunchedEffect(dark) { applySystemBars(dark) }
        CompositionLocalProvider(
            LocalAppContainer provides container,
            LocalSoundPlayer provides container.soundPlayer,
            LocalBoardTheme provides boardTheme,
            LocalHapticsEnabled provides haptics,
        ) {
            ChessTrainerTheme(darkTheme = dark) { AppNavHost() }
        }
    }

    /** Transparent system bars whose icons contrast with the app theme, not the phone's. */
    private fun applySystemBars(dark: Boolean) {
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
