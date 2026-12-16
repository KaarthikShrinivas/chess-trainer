package com.chesstrainer.ui.board

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position

/** Outcome of tapping a square while choosing a move. */
sealed interface TapResult {
    /** A piece of the side to move is now selected. */
    data class Selected(val square: Square) : TapResult

    /** The selection was cleared without a move. */
    data object Cleared : TapResult

    /** A complete legal move was chosen. */
    data class MoveChosen(val move: Move) : TapResult

    /** A pawn reached the last rank; the caller must ask which piece to promote to. */
    data class NeedsPromotion(val from: Square, val to: Square) : TapResult
}

/** Tap-to-move rules, kept free of UI code so they can be unit tested. */
object MoveInput {

    fun onTap(position: Position, selected: Square?, tapped: Square): TapResult {
        if (selected != null && selected != tapped) {
            val candidates = position.legalMoves().filter { it.from == selected && it.to == tapped }
            when {
                candidates.any { it.promotion != null } -> return TapResult.NeedsPromotion(selected, tapped)
                candidates.size == 1 -> return TapResult.MoveChosen(candidates.single())
            }
        }
        return if (selected != tapped && canSelect(position, tapped)) {
            TapResult.Selected(tapped)
        } else {
            TapResult.Cleared
        }
    }

    /** Squares the piece on [selected] can legally move to. */
    fun legalTargets(position: Position, selected: Square?): Set<Square> {
        if (selected == null) return emptySet()
        return position.legalMoves().filter { it.from == selected }.map { it.to }.toSet()
    }

    /** Builds the promotion move, or null if it is not legal. */
    fun promotionMove(position: Position, from: Square, to: Square, piece: PieceType): Move? =
        position.legalMoves().firstOrNull { it.from == from && it.to == to && it.promotion == piece }

    private fun canSelect(position: Position, square: Square): Boolean {
        val piece = position.pieceAt(square) ?: return false
        return piece.color == position.sideToMove && position.legalMoves().any { it.from == square }
    }
}
