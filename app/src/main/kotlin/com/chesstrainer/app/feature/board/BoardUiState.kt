package com.chesstrainer.app.feature.board

import com.chesstrainer.app.feature.game.HistoryView
import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.app.feature.game.describeStatus
import com.chesstrainer.app.feature.game.truncatedTo
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color

/**
 * State of the analysis board, where the user moves both sides.
 *
 * @property history which move is on screen. Playing a move from an earlier position replaces
 *   the moves after it, as in an analysis board.
 */
data class BoardUiState(
    val game: Game = Game.new(),
    val input: MoveInputState = MoveInputState.Idle,
    val orientation: Color = Color.WHITE,
    val history: HistoryView = HistoryView.LIVE,
) {
    val canUndo: Boolean
        get() = game.moves.isNotEmpty()

    /** The game up to the move on screen; new moves are played from here. */
    val shownGame: Game
        get() = game.truncatedTo(history.shownPly(game.ply))

    val statusText: String
        get() = describeStatus(game)
}
