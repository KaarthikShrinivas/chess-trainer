package com.chesstrainer.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.chesstrainer.app.feature.board.BoardScreen
import com.chesstrainer.app.ui.theme.ChessTrainerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChessTrainerTheme {
                BoardScreen()
            }
        }
    }
}
