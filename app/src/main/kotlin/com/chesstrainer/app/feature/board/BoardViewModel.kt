package com.chesstrainer.app.feature.board

import androidx.lifecycle.ViewModel
import com.chesstrainer.app.feature.game.HistoryStep
import com.chesstrainer.app.feature.game.HistoryView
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

    /** Taps act on the position on screen, which may be an earlier one. */
    fun onSquareTap(square: Square) {
        val current = _state.value
        val base = current.shownGame
        if (base.isOver) return
        apply(base, MoveInputReducer.onTap(base.position, current.input, square))
    }

    fun onPromotionChosen(type: PieceType) {
        val current = _state.value
        val base = current.shownGame
        apply(base, MoveInputReducer.onPromotionChosen(base.position, current.input, type))
    }

    fun onHistoryStep(step: HistoryStep) {
        _state.update { it.copy(history = it.history.step(step, it.game.ply), input = MoveInputState.Idle) }
    }

    fun onGoToPly(ply: Int) {
        _state.update { it.copy(history = it.history.goTo(ply, it.game.ply), input = MoveInputState.Idle) }
    }

    fun onPromotionCancelled() {
        _state.update { it.copy(input = MoveInputState.Idle) }
    }

    fun undo() {
        _state.update { it.copy(game = it.game.undo(), input = MoveInputState.Idle, history = HistoryView.LIVE) }
    }

    fun flipBoard() {
        _state.update { it.copy(orientation = it.orientation.opposite) }
    }

    fun newGame() {
        _state.update { BoardUiState(game = Game.new(), orientation = it.orientation) }
    }

    /** Applies input made on [base]; a played move continues from [base] and returns to live. */
    private fun apply(base: Game, outcome: MoveInputOutcome) {
        when (outcome) {
            is MoveInputOutcome.Updated -> _state.update { it.copy(input = outcome.state) }
            is MoveInputOutcome.Play -> _state.update {
                it.copy(game = base.play(outcome.move), input = MoveInputState.Idle, history = HistoryView.LIVE)
            }
        }
    }
}
