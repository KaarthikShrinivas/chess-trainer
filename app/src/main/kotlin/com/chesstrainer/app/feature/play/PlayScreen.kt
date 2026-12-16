package com.chesstrainer.app.feature.play

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.MenuRow
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.tabScreen

/** Play menu: bots and the free analysis board. */
@Composable
fun PlayScreen(onOpenBots: () -> Unit, onOpenBoard: () -> Unit) {
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("Play")
        SectionTitle("PLAY")
        AppCard {
            MenuRow(Icons.Filled.Face, "Play bots", "Pick a bot by level and style", onClick = onOpenBots)
            MenuRow(Icons.Filled.Refresh, "Continue last game", enabled = false)
        }
        SectionTitle("PRACTICE")
        AppCard {
            MenuRow(Icons.Filled.Edit, "Analysis board", "Move both sides freely", onClick = onOpenBoard)
        }
    }
}
