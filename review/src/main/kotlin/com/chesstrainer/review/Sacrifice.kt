package com.chesstrainer.review

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.movegen.Attacks
import com.chesstrainer.core.position.MaterialBalance
import com.chesstrainer.core.position.Position

/** Detects moves that knowingly give up material, the main ingredient of a brilliant move. */
object Sacrifice {

    /**
     * True when [move] puts a piece (not a pawn) where the opponent can take it and come out
     * ahead: the square is undefended, or the cheapest attacker is worth less than what it wins.
     * A simplified exchange check; it looks at the moved piece only.
     */
    fun isSacrifice(before: Position, move: Move): Boolean {
        val mover = before.pieceAt(move.from) ?: return false
        val pieceType = move.promotion ?: mover.type
        if (pieceType == PieceType.PAWN || pieceType == PieceType.KING) return false
        val after = before.play(move)
        val cheapestAttacker = after.legalMoves()
            .filter { it.to == move.to }
            .mapNotNull { after.pieceAt(it.from)?.type }
            .minByOrNull(MaterialBalance::value) ?: return false

        val pieceValue = MaterialBalance.value(pieceType)
        val captured = before.pieceAt(move.to)?.type?.let(MaterialBalance::value) ?: 0
        val defended = Attacks.isSquareAttacked(after, move.to, mover.color)
        val opponentGain = if (defended) pieceValue - MaterialBalance.value(cheapestAttacker) else pieceValue
        return opponentGain - captured > 0
    }
}
