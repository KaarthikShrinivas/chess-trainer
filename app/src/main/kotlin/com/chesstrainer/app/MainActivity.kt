package com.chesstrainer.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.chesstrainer.app.di.LocalAppContainer
import com.chesstrainer.app.navigation.AppNavHost
import com.chesstrainer.app.sound.LocalSoundPlayer
import com.chesstrainer.app.ui.theme.ChessTrainerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always dark, so system bar icons must be light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val container = (application as ChessTrainerApp).container
            CompositionLocalProvider(
                LocalAppContainer provides container,
                LocalSoundPlayer provides container.soundPlayer,
            ) {
                ChessTrainerTheme {
                    AppNavHost()
                }
            }
        }
    }
}
