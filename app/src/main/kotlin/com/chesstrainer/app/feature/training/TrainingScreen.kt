package com.chesstrainer.app.feature.training

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.chesstrainer.app.ui.components.MessageScreen
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.WaitingScreen
import com.chesstrainer.app.ui.components.fullScreen

/** Shown while the training lesson is put together, or when it could not be. */
@Composable
fun TrainingStatusScreen(state: TrainingUiState, onBack: () -> Unit) {
    Column(Modifier.fullScreen()) {
        ScreenTopBar("Training", onBack = onBack)
        when (state) {
            is TrainingUiState.Failed -> MessageScreen(state.message, "Back", onBack)
            else -> WaitingScreen("Preparing your training.", progress = null)
        }
    }
}
