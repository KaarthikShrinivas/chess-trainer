package com.chesstrainer.app.feature.board

import androidx.lifecycle.ViewModel
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.ui.board.MoveInput
import com.chesstrainer.ui.board.TapResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Over-the-board play for both sides. Bot play will build on this once the engine is added. */
class BoardViewModel : ViewModel() {

    private val _state = MutableStateFlow(BoardUiState())
    val state: StateFlow<BoardUiState> = _state.asStateFlow()

    fun onSquareTap(square: Square) {
        val current = _state.value
        if (current.game.isOver || current.pendingPromotion != null) return
        when (val result = MoveInput.onTap(current.game.position, current.selected, square)) {
            is TapResult.Selected -> select(result.square)
            TapResult.Cleared -> clearSelection()
            is TapResult.MoveChosen -> playMove(result.move)
            is TapResult.NeedsPromotion -> _state.update {
                it.copy(pendingPromotion = PendingPromotion(result.from, result.to))
            }
        }
    }

    fun onPromotionChosen(type: PieceType) {
        val pending = _state.value.pendingPromotion ?: return
        val move = MoveInput.promotionMove(_state.value.game.position, pending.from, pending.to, type)
        if (move == null) {
            onPromotionCancelled()
        } else {
            playMove(move)
        }
    }

    fun onPromotionCancelled() {
        _state.update { it.copy(pendingPromotion = null, selected = null, legalTargets = emptySet()) }
    }

    fun undo() {
        _state.update { it.copy(game = it.game.undo(), selected = null, legalTargets = emptySet(), pendingPromotion = null) }
    }

    fun flipBoard() {
        _state.update { it.copy(orientation = it.orientation.opposite) }
    }

    fun newGame() {
        _state.update { BoardUiState(game = Game.new(), orientation = it.orientation) }
    }

    private fun select(square: Square) {
        _state.update {
            it.copy(selected = square, legalTargets = MoveInput.legalTargets(it.game.position, square))
        }
    }

    private fun clearSelection() {
        _state.update { it.copy(selected = null, legalTargets = emptySet()) }
    }

    private fun playMove(move: Move) {
        _state.update {
            it.copy(game = it.game.play(move), selected = null, legalTargets = emptySet(), pendingPromotion = null)
        }
    }
}
