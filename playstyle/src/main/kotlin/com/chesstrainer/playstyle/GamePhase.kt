package com.chesstrainer.playstyle

import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.position.MaterialBalance
import com.chesstrainer.core.position.Position

/** Stage of a game, used to split accuracy and errors. */
enum class GamePhase(val label: String) {
    OPENING("Opening"),
    MIDDLEGAME("Middlegame"),
    ENDGAME("Endgame"),
    ;

    companion object {
        /** The first 10 moves of each side count as the opening, unless the queens are already off. */
        private const val OPENING_PLIES = 20

        /** Endgame once both sides together have at most this much non-pawn material (e.g. R+B v R+N = 16). */
        private const val ENDGAME_MATERIAL = 26

        /** Phase of [position], reached after [ply] half-moves. */
        fun of(position: Position, ply: Int): GamePhase {
            val pieceMaterial = position.pieces()
                .filter { it.second.type != PieceType.PAWN && it.second.type != PieceType.KING }
                .sumOf { MaterialBalance.value(it.second.type) }
            return when {
                pieceMaterial <= ENDGAME_MATERIAL -> ENDGAME
                ply < OPENING_PLIES -> OPENING
                else -> MIDDLEGAME
            }
        }
    }
}
