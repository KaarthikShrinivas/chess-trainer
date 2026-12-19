package com.chesstrainer.app.feature.board

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.feature.game.HistoryStep
import com.chesstrainer.app.feature.game.HistoryView
import com.chesstrainer.app.feature.game.MoveInputOutcome
import com.chesstrainer.app.feature.game.MoveInputReducer
import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.app.feature.games.FinishedGameSaver
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.label
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.gamestore.GameInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Analysis board: the user plays both sides, and can save the game to review it later.
 *
 * @param saver stores the game; its id opens the review.
 * @param removeSaved deletes an earlier saved copy, so saving again replaces it instead of piling up copies.
 */
class BoardViewModel(
    private val saver: FinishedGameSaver = FinishedGameSaver.NONE,
    private val removeSaved: suspend (gameId: String) -> Unit = {},
) : ViewModel() {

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

    /** Saves the whole game (not just the moves on screen), replacing this board's earlier save. */
    fun save() {
        val current = _state.value
        if (!current.canSave) return
        val game = current.game
        _state.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val id = saver.save(game, ANALYSIS_INFO, if (game.isOver) game.status.label else UNFINISHED_TERMINATION)
            if (id != null) current.saved?.let { removeSaved(it.gameId) }
            _state.update {
                it.copy(
                    isSaving = false,
                    saveFailed = id == null,
                    saved = id?.let { savedId -> SavedGame(savedId, game) } ?: it.saved,
                )
            }
        }
    }

    companion object {
        private val ANALYSIS_INFO = GameInfo(white = "White", black = "Black", userColor = null)
        private const val UNFINISHED_TERMINATION = "Analysis"

        fun factory(saver: FinishedGameSaver, removeSaved: suspend (String) -> Unit): ViewModelProvider.Factory =
            viewModelFactory { initializer { BoardViewModel(saver, removeSaved) } }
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
