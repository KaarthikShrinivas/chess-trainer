package com.chesstrainer.app.feature.game

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.ui.board.MoveInput
import com.chesstrainer.ui.board.TapResult

/** A promotion waiting for the user to pick a piece. */
data class PendingPromotion(val from: Square, val to: Square)

/** The user's half-finished move: selected piece, its targets, and any pending promotion. */
data class MoveInputState(
    val selected: Square? = null,
    val legalTargets: Set<Square> = emptySet(),
    val pendingPromotion: PendingPromotion? = null,
) {
    companion object {
        val Idle = MoveInputState()
    }
}

/** Result of feeding user input into [MoveInputReducer]. */
sealed interface MoveInputOutcome {
    /** Selection changed; no move yet. */
    data class Updated(val state: MoveInputState) : MoveInputOutcome

    /** The user completed a legal move. Input should return to [MoveInputState.Idle]. */
    data class Play(val move: Move) : MoveInputOutcome
}

/** Pure tap-to-move rules shared by every screen with a playable board. */
object MoveInputReducer {

    fun onTap(position: Position, state: MoveInputState, square: Square): MoveInputOutcome {
        if (state.pendingPromotion != null) return MoveInputOutcome.Updated(state)
        return when (val result = MoveInput.onTap(position, state.selected, square)) {
            is TapResult.Selected -> MoveInputOutcome.Updated(
                MoveInputState(selected = result.square, legalTargets = MoveInput.legalTargets(position, result.square)),
            )

            TapResult.Cleared -> MoveInputOutcome.Updated(MoveInputState.Idle)

            is TapResult.MoveChosen -> MoveInputOutcome.Play(result.move)

            is TapResult.NeedsPromotion -> MoveInputOutcome.Updated(
                state.copy(pendingPromotion = PendingPromotion(result.from, result.to)),
            )
        }
    }

    fun onPromotionChosen(position: Position, state: MoveInputState, type: PieceType): MoveInputOutcome {
        val pending = state.pendingPromotion ?: return MoveInputOutcome.Updated(state)
        val move = MoveInput.promotionMove(position, pending.from, pending.to, type)
        return if (move != null) MoveInputOutcome.Play(move) else MoveInputOutcome.Updated(MoveInputState.Idle)
    }
}
