package com.chesstrainer.bots

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import kotlin.math.abs
import kotlin.math.max

/** Centipawn bonuses that tilt a bot's choice between near-equal moves toward its style. */
object StyleBias {

    private const val CHECK_BONUS = 40
    private const val CAPTURE_BONUS = 25
    private const val KING_APPROACH_BONUS = 10
    private const val QUIET_MOVE_BONUS = 20

    fun bonus(position: Position, move: Move, style: BotStyle): Int = when (style) {
        BotStyle.BALANCED -> 0
        BotStyle.ATTACKER -> attackerBonus(position, move)
        BotStyle.POSITIONAL -> if (isQuiet(position, move)) QUIET_MOVE_BONUS else 0
    }

    private fun attackerBonus(position: Position, move: Move): Int {
        var bonus = 0
        if (position.isCapture(move)) bonus += CAPTURE_BONUS
        if (position.play(move).isInCheck()) bonus += CHECK_BONUS
        val enemyKing = position.kingSquare(position.sideToMove.opposite)
        if (enemyKing != null && distance(move.to, enemyKing) < distance(move.from, enemyKing)) {
            bonus += KING_APPROACH_BONUS
        }
        return bonus
    }

    private fun isQuiet(position: Position, move: Move): Boolean =
        !position.isCapture(move) && !position.play(move).isInCheck()

    private fun distance(a: Square, b: Square): Int = max(abs(a.file - b.file), abs(a.rank - b.rank))
}
