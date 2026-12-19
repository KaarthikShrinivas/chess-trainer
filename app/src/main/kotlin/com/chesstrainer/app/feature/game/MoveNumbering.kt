package com.chesstrainer.app.feature.game

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.position.Position

/**
 * Move numbers for a game's moves (ply 1 is the first move played). Games set up from a position
 * can start with Black to move or at a later move number, so numbers come from the start position.
 */
data class MoveNumbering(val firstMoveNumber: Int = 1, val blackMovesFirst: Boolean = false) {
    init {
        require(firstMoveNumber >= 1) { "Move numbers start at 1" }
    }

    /** Half-moves before ply 1 within its move: 1 when Black moves first. */
    private val offset: Int get() = if (blackMovesFirst) 1 else 0

    /** True when ply [ply] is a White move. */
    fun isWhiteMove(ply: Int): Boolean = (ply - 1 + offset) % 2 == 0

    /** Move number of ply [ply], e.g. 12 for "12... e5". */
    fun moveNumber(ply: Int): Int = firstMoveNumber + (ply - 1 + offset) / 2

    /** "12." before a White move, "12..." before a Black one. */
    fun prefix(ply: Int): String = "${moveNumber(ply)}" + if (isWhiteMove(ply)) "." else "..."

    companion object {
        val STANDARD = MoveNumbering()

        fun of(start: Position): MoveNumbering =
            MoveNumbering(start.fullmoveNumber, blackMovesFirst = start.sideToMove == Color.BLACK)
    }
}
