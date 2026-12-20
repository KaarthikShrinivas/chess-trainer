package com.chesstrainer.tutor

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.movegen.Attacks
import com.chesstrainer.core.position.Position

/** Board checks behind [SpotClues] and [PlanClues]. */
internal object ClueGeometry {

    /** Enemy pieces the best move captures or attacks right after it is played, captured piece first. */
    fun targetsOfBestMove(moment: TutorMoment): List<Square> {
        val move = moment.bestMove
        val after = moment.before.play(move)
        val captured = move.to.takeIf { moment.before.pieceAt(it) != null }
        return listOfNotNull(captured) + BoardVision.attackedEnemies(after, move.to)
    }

    /** First enemy piece the best move attacks that is worth attacking with the moving piece. */
    fun worthwhileTargets(moment: TutorMoment): Square? {
        val after = moment.before.play(moment.bestMove)
        val value = moment.before.pieceAt(moment.bestMove.from)?.type?.let(BoardVision::valueOf) ?: return null
        return BoardVision.attackedEnemies(after, moment.bestMove.to).firstOrNull {
            BoardVision.isWorthAttacking(
                after,
                it,
                value,
            )
        }
    }

    /**
     * The player's piece that was en prise before the move, is safe after the best move, and was left
     * en prise by the played move; null when there is none.
     */
    fun savedByBestMove(moment: TutorMoment): Square? {
        val own = moment.review.color
        val best = moment.bestMove
        val played = moment.review.move
        val afterBest = moment.before.play(best)
        val afterPlayed = moment.before.play(played)
        return moment.before.pieces(own).map { it.first }.firstOrNull { square ->
            val nowBest = if (best.from == square) best.to else square
            val nowPlayed = if (played.from == square) played.to else square
            BoardVision.isEnPrise(moment.before, square) &&
                afterBest.pieceAt(nowBest)?.color == own && !BoardVision.isEnPrise(afterBest, nowBest) &&
                afterPlayed.pieceAt(nowPlayed)?.color == own && BoardVision.isEnPrise(afterPlayed, nowPlayed)
        }
    }

    /**
     * After the best move, a line piece attacks an enemy piece with another valuable enemy piece right
     * behind it (a pin or skewer in the making). Returns (front, back).
     */
    fun linedUpAfterBestMove(moment: TutorMoment): Pair<Square, Square>? {
        val after = moment.before.play(moment.bestMove)
        val to = moment.bestMove.to
        if (after.pieceAt(to)?.type !in LINE_PIECES) return null
        val enemy = moment.review.color.opposite
        return BoardVision.attackedEnemies(after, to).firstNotNullOfOrNull { front ->
            BoardVision.pieceBehind(after, to, front)
                ?.takeIf { back -> after.pieceAt(back)?.color == enemy && isPinOrSkewer(after, front, back) }
                ?.let { front to it }
        }
    }

    /** A king or queen in front (skewer) or behind (pin) is what makes two lined-up pieces a target. */
    private fun isPinOrSkewer(position: Position, front: Square, back: Square): Boolean =
        listOf(front, back).any { position.pieceAt(it)?.type in ROYAL }

    fun isDefended(position: Position, square: Square, owner: Color): Boolean =
        Attacks.isSquareAttacked(position, square, owner)

    /** The player gives check with one of their first moves in the best line. */
    fun bestLineChecksEarly(moment: TutorMoment): Boolean = moment.best.san
        .take(CHECK_WINDOW)
        .filterIndexed { index, _ -> index % 2 == 0 }
        .any { it.endsWith("+") || it.endsWith("#") }

    /** The king is on its own first two ranks, where a pawn shield matters. */
    fun isAtHome(king: Square, color: Color): Boolean {
        val homeRank = if (color == Color.WHITE) 0 else LAST_RANK
        return kotlin.math.abs(king.rank - homeRank) <= 1
    }

    /** Own pawns on the three squares in front of the king. */
    fun pawnShield(position: Position, king: Square, color: Color): Int = SHIELD_FILES
        .mapNotNull { king.offset(it, color.pawnDirection) }
        .count { position.pieceAt(it)?.let { piece -> piece.type == PieceType.PAWN && piece.color == color } == true }

    /** Plies of the best line checked for the player's checks. */
    private const val CHECK_WINDOW = 5
    private const val LAST_RANK = 7
    private val SHIELD_FILES = listOf(-1, 0, 1)
    private val LINE_PIECES = setOf(PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN)
    private val ROYAL = setOf(PieceType.KING, PieceType.QUEEN)
}
