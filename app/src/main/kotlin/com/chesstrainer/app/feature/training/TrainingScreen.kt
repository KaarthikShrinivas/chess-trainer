package com.chesstrainer.app.feature.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.theme.Spacing

/** Shown while the training lesson is put together, or when it could not be. */
@Composable
fun TrainingStatusScreen(state: TrainingUiState, onBack: () -> Unit) {
    Column(Modifier.fullScreen()) {
        ScreenTopBar("Training", onBack = onBack)
        Column(
            Modifier.readableWidth().padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (state) {
                is TrainingUiState.Failed -> {
                    Text(state.message, style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = onBack) { Text("Back") }
                }

                else -> {
                    RookLoader(progress = null, modifier = Modifier.fillMaxWidth())
                    Text("Preparing your training…", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
