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
    /** How much this move counts in the game accuracy: more in sharp positions (see [WinChance.volatilityWeights]). */
    val weight: Double = 1.0,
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
    fun accuracy(color: Color): Double? {
        val own = moves.filter { it.color == color }
        return WinChance.gameAccuracy(own.map { it.accuracy }, own.map { it.weight })
    }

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

        val weights = WinChance.volatilityWeights(
            (0..game.ply).map { whiteWin(evals[it], game.positionAt(it).sideToMove) },
        )

        game.moves.indices.forEach { index ->
            val bookOpening = if (stillInBook) book?.lookup(game.positionAt(index + 1)) else null
            stillInBook = bookOpening != null
            if (bookOpening != null) opening = bookOpening
            reviews += reviewMove(
                game,
                index,
                evals,
                isBook = bookOpening != null,
                previous = reviews.lastOrNull(),
                weights[index],
            )
        }
        return GameReview(evals, reviews, opening, startSide = game.positionAt(0).sideToMove)
    }

    /** Classifies and scores the move at [index] (0-based ply) from the evaluations before and after it. */
    private fun reviewMove(
        game: Game,
        index: Int,
        evals: List<PositionEval>,
        isBook: Boolean,
        previous: MoveReview?,
        weight: Double,
    ): MoveReview {
        val before = game.positionAt(index)
        val move = game.moves[index]
        val evalBefore = evals[index]
        val winBefore = evalBefore.winChance
        val winAfter = playedMoveWin(move, evalBefore, evals[index + 1])
        val facts = MoveFacts(
            winBefore = winBefore,
            winAfter = winAfter,
            isBestMove = move == evalBefore.best,
            secondBestGap = evalBefore.secondScore?.let { winBefore - WinChance.of(it) } ?: 0.0,
            isBook = isBook,
            isSacrifice = Sacrifice.isSacrifice(before, move),
            opponentJustErred = previous?.moveClass in PUNISHABLE,
            isRecapture = isRecapture(game, index),
        )
        val best = evalBefore.best?.takeIf { before.isLegal(it) }
        return MoveReview(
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
            weight = weight,
        )
    }

    private val PUNISHABLE = setOf(MoveClass.MISTAKE, MoveClass.BLUNDER)

    /**
     * The mover's winning chance after [move], scored as consistently as possible. Each position
     * is searched on its own, and a short search can rate the position after the best move a bit
     * lower than the search before it did. Without care, playing the engine's own best move could
     * be called an inaccuracy. So:
     * - the best move keeps the evaluation it had in the search where it was found best;
     * - the second-best move uses its score from that same search;
     * - any other move can't be better than the second-best one, so it is capped at that score.
     */
    internal fun playedMoveWin(move: Move, before: PositionEval, after: PositionEval): Double {
        val fromNextPosition = 1 - after.winChance
        val secondWin = before.secondScore?.let(WinChance::of)
        return when {
            move == before.best -> maxOf(before.winChance, fromNextPosition)
            move == before.secondBest && secondWin != null -> secondWin
            secondWin != null -> minOf(fromNextPosition, secondWin)
            else -> fromNextPosition
        }
    }

    /** True when the move at [index] captures on the square the opponent's previous move captured on. */
    private fun isRecapture(game: Game, index: Int): Boolean {
        if (index == 0) return false
        val previous = game.moves[index - 1]
        val beforePrevious = game.positionAt(index - 1)
        val move = game.moves[index]
        return beforePrevious.isCapture(previous) && move.to == previous.to && game.positionAt(index).isCapture(move)
    }

    private fun whiteWin(eval: PositionEval, sideToMove: Color): Double =
        if (sideToMove == Color.WHITE) eval.winChance else 1 - eval.winChance
}
