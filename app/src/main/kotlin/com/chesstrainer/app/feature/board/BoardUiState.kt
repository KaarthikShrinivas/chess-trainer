package com.chesstrainer.app.feature.board

import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.app.feature.game.describeStatus
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color

/** State of the analysis board, where the user moves both sides. */
data class BoardUiState(
    val game: Game = Game.new(),
    val input: MoveInputState = MoveInputState.Idle,
    val orientation: Color = Color.WHITE,
) {
    val canUndo: Boolean
        get() = game.moves.isNotEmpty()

    val statusText: String
        get() = describeStatus(game)
}
