package com.chesstrainer.app.feature.play

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.MenuRow
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.tabScreen

/** Play menu: bots and the free analysis board. */
@Composable
fun PlayScreen(onOpenBots: () -> Unit, onOpenBoard: () -> Unit) {
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("Play")
        Column(Modifier.readableWidth()) {
            SectionTitle("Play")
            AppCard {
                MenuRow(Icons.Filled.SmartToy, "Play bots", "Pick a bot by level and style", onClick = onOpenBots)
            }
            SectionTitle("Practice")
            AppCard {
                MenuRow(Icons.Filled.GridOn, "Analysis board", "Move both sides freely", onClick = onOpenBoard)
            }
        }
    }
}
