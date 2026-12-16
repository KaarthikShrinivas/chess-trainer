package com.chesstrainer.app.feature.board

import androidx.lifecycle.ViewModel
import com.chesstrainer.app.feature.game.MoveInputOutcome
import com.chesstrainer.app.feature.game.MoveInputReducer
import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Analysis board: the user plays both sides. */
class BoardViewModel : ViewModel() {

    private val _state = MutableStateFlow(BoardUiState())
    val state: StateFlow<BoardUiState> = _state.asStateFlow()

    fun onSquareTap(square: Square) {
        val current = _state.value
        if (current.game.isOver) return
        apply(MoveInputReducer.onTap(current.game.position, current.input, square))
    }

    fun onPromotionChosen(type: PieceType) {
        val current = _state.value
        apply(MoveInputReducer.onPromotionChosen(current.game.position, current.input, type))
    }

    fun onPromotionCancelled() {
        _state.update { it.copy(input = MoveInputState.Idle) }
    }

    fun undo() {
        _state.update { it.copy(game = it.game.undo(), input = MoveInputState.Idle) }
    }

    fun flipBoard() {
        _state.update { it.copy(orientation = it.orientation.opposite) }
    }

    fun newGame() {
        _state.update { BoardUiState(game = Game.new(), orientation = it.orientation) }
    }

    private fun apply(outcome: MoveInputOutcome) {
        when (outcome) {
            is MoveInputOutcome.Updated -> _state.update { it.copy(input = outcome.state) }
            is MoveInputOutcome.Play -> _state.update {
                it.copy(game = it.game.play(outcome.move), input = MoveInputState.Idle)
            }
        }
    }
}
