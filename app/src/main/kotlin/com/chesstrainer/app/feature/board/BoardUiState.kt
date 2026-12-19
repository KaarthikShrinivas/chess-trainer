package com.chesstrainer.app.feature.board

import com.chesstrainer.app.feature.game.HistoryView
import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.app.feature.game.describeStatus
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color

/**
 * State of the analysis board, where the user moves both sides.
 *
 * @property history which move is on screen. Playing a move from an earlier position replaces
 *   the moves after it, as in an analysis board.
 * @property saved the last save of this board, if any.
 */
data class BoardUiState(
    val game: Game = Game.new(),
    val input: MoveInputState = MoveInputState.Idle,
    val orientation: Color = Color.WHITE,
    val history: HistoryView = HistoryView.LIVE,
    val saved: SavedGame? = null,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
) {
    val canUndo: Boolean
        get() = game.moves.isNotEmpty()

    /** The saved copy matches the board, so it can be reviewed as it is. */
    val isSavedUpToDate: Boolean
        get() = saved?.game === game

    val canSave: Boolean
        get() = game.moves.isNotEmpty() && !isSaving && !isSavedUpToDate

    /** The game up to the move on screen; new moves are played from here. */
    val shownGame: Game
        get() = game.atPly(history.shownPly(game.ply))

    val statusText: String
        get() = if (saveFailed) "Could not save the game" else describeStatus(game)
}

/** A saved copy of the board's game: its store id and the game as it was saved. */
data class SavedGame(val gameId: String, val game: Game)
