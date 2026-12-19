package com.chesstrainer.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.chesstrainer.app.di.LocalAppContainer
import com.chesstrainer.app.navigation.AppNavHost
import com.chesstrainer.app.sound.LocalSoundPlayer
import com.chesstrainer.app.ui.theme.ChessTrainerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Transparent system bars; their icons follow the phone's light or dark setting, like the theme.
        enableEdgeToEdge()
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
