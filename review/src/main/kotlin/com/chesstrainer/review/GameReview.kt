package com.chesstrainer.review

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.notation.San

/** Review of one move. [ply] counts from 1. Winning chances are from the mover's view. */
data class MoveReview(
    val ply: Int,
    val color: Color,
    val move: Move,
    val san: String,
    val moveClass: MoveClass,
    val accuracy: Double,
    val winBefore: Double,
    val winAfter: Double,
    val bestMove: Move?,
    val bestSan: String?,
)

/**
 * A full game review: per-move verdicts, accuracy per player and the opening played.
 * [startSide] is the side to move in the first position (Black for some set-up positions).
 */
data class GameReview(
    val evals: List<PositionEval>,
    val moves: List<MoveReview>,
    val opening: Opening?,
    val startSide: Color = Color.WHITE,
) {
    fun accuracy(color: Color): Double? = WinChance.gameAccuracy(moves.filter { it.color == color }.map { it.accuracy })

    fun count(color: Color, moveClass: MoveClass): Int = moves.count { it.color == color && it.moveClass == moveClass }

    /** Side to move after [ply] moves. */
    fun sideToMove(ply: Int): Color = if (ply % 2 == 0) startSide else startSide.opposite

    /** White's winning chance (0..1) after [ply] moves, for the evaluation bar and graph. */
    fun whiteWinChance(ply: Int): Double {
        val clamped = ply.coerceIn(0, evals.lastIndex)
        val eval = evals[clamped]
        return if (sideToMove(clamped) == Color.WHITE) eval.winChance else 1 - eval.winChance
    }
}

/** Turns raw position evaluations into a [GameReview]. Pure and deterministic. */
object ReviewBuilder {

    /**
     * @param evals one per position, start position first: exactly game.ply + 1 entries.
     * @param book used for book moves and the opening name; null to skip.
     */
    fun build(game: Game, evals: List<PositionEval>, book: OpeningBook?): GameReview {
        require(evals.size == game.ply + 1) { "Need ${game.ply + 1} evaluations, got ${evals.size}" }
        val reviews = mutableListOf<MoveReview>()
        var stillInBook = book != null
        var opening: Opening? = null

        game.moves.forEachIndexed { index, move ->
            val before = game.positionAt(index)
            val after = game.positionAt(index + 1)
            val bookOpening = if (stillInBook) book?.lookup(after) else null
            stillInBook = bookOpening != null
            if (bookOpening != null) opening = bookOpening

            val evalBefore = evals[index]
            val winBefore = evalBefore.winChance
            val winAfter = 1 - evals[index + 1].winChance
            val facts = MoveFacts(
                winBefore = winBefore,
                winAfter = winAfter,
                isBestMove = move == evalBefore.best,
                secondBestGap = evalBefore.secondScore?.let { winBefore - WinChance.of(it) } ?: 0.0,
                isBook = bookOpening != null,
                isSacrifice = Sacrifice.isSacrifice(before, move),
                opponentJustErred = reviews.lastOrNull()?.moveClass in PUNISHABLE,
            )
            val best = evalBefore.best?.takeIf { before.isLegal(it) }
            reviews += MoveReview(
                ply = index + 1,
                color = before.sideToMove,
                move = move,
                san = game.sanMoves[index],
                moveClass = MoveClassifier.classify(facts),
                accuracy = WinChance.moveAccuracy(winBefore, winAfter),
                winBefore = winBefore,
                winAfter = winAfter,
                bestMove = best,
                bestSan = best?.let { San.write(before, it) },
            )
        }
        return GameReview(evals, reviews, opening, startSide = game.positionAt(0).sideToMove)
    }

    private val PUNISHABLE = setOf(MoveClass.MISTAKE, MoveClass.BLUNDER)
}
