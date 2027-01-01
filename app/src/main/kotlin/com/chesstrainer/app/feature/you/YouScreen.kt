package com.chesstrainer.app.feature.you

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.coerceAtLeast
import com.chesstrainer.app.feature.style.PlayStyleUiState
import com.chesstrainer.app.feature.style.ResultFigures
import com.chesstrainer.app.feature.style.StyleHeader
import com.chesstrainer.app.feature.style.TraitList
import com.chesstrainer.app.ui.components.CoachText
import com.chesstrainer.app.ui.components.Hairline
import com.chesstrainer.app.ui.components.NavRow
import com.chesstrainer.app.ui.components.TabTitle
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.tabScreen
import com.chesstrainer.app.ui.theme.Spacing

/** Where the You tab can take the user. */
data class YouActions(
    val openStyle: () -> Unit,
    val openGames: () -> Unit,
    val openImport: () -> Unit,
    val openBoard: () -> Unit,
    val openSettings: () -> Unit,
)

/** The You tab: how the user plays, their games, and everything that is theirs to set up. */
@Composable
fun YouScreen(style: PlayStyleUiState, chessComName: String?, actions: YouActions) {
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        Column(Modifier.readableWidth()) {
            StyleSummary(style)
            Column(Modifier.padding(start = Spacing.edge, end = Spacing.edge, bottom = Spacing.xl)) {
                if (style is PlayStyleUiState.Ready) NavRow("Openings, phases and advice", actions.openStyle)
                NavRow("Your games", actions.openGames)
                NavRow("Import from chess.com or PGN", actions.openImport, value = chessComName)
                NavRow("Analysis board", actions.openBoard)
                NavRow("Settings", actions.openSettings)
            }
        }
    }
}

@Composable
private fun StyleSummary(style: PlayStyleUiState) {
    if (style is PlayStyleUiState.Ready) {
        StyleHeader(style.report)
        Column(Modifier.padding(horizontal = Spacing.edge)) {
            Hairline()
            TraitList(style.report.traits, Modifier.padding(vertical = Spacing.m))
            Hairline()
            ResultFigures(style.report.metrics, Modifier.padding(vertical = Spacing.l))
        }
        return
    }
    TabTitle("Your style")
    CoachText(
        placeholder(style),
        Modifier.padding(start = Spacing.edge, end = Spacing.edge, bottom = Spacing.xl),
    )
}

/** What the coach says while there is no style profile to show. */
private fun placeholder(style: PlayStyleUiState): String = when (style) {
    is PlayStyleUiState.NotEnoughGames -> {
        val missing = (style.need - style.have).coerceAtLeast(1)
        val games = if (missing == 1) "one more game" else "$missing more games"
        "Play or import $games and I can tell you what kind of player you are."
    }

    is PlayStyleUiState.Failed -> style.message

    PlayStyleUiState.Loading, is PlayStyleUiState.Ready -> "Looking through your games."
}
