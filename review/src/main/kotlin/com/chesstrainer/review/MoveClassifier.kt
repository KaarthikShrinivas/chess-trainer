package com.chesstrainer.review

/** Facts about one move, all from the mover's point of view. */
data class MoveFacts(
    val winBefore: Double,
    val winAfter: Double,
    val isBestMove: Boolean,
    /** How much worse the second-best move was than the best (0 when there is no alternative). */
    val secondBestGap: Double,
    val isBook: Boolean,
    val isSacrifice: Boolean,
    /** The opponent's previous move was a mistake or blunder, so there was something to punish. */
    val opponentJustErred: Boolean,
    /** Takes back on the square where the opponent just captured: obvious, so never "Great". */
    val isRecapture: Boolean = false,
) {
    /** Winning chance given away by this move; never negative. */
    val loss: Double get() = (winBefore - winAfter).coerceAtLeast(0.0)
}

/**
 * Names a move from its [MoveFacts]. Thresholds are on winning chance lost (0..1), so the same
 * pawn means more in a balanced position than in a won one.
 */
object MoveClassifier {
    private const val NEAR_BEST = 0.02
    private const val GOOD = 0.05
    private const val INACCURACY = 0.10
    private const val MISTAKE = 0.20

    /** Brilliant: a sound sacrifice in a position that was not already completely won. */
    private const val BRILLIANT_MAX_WIN_BEFORE = 0.97
    private const val BRILLIANT_MIN_WIN_AFTER = 0.50

    /** Great: the only good move; every other move was much worse, and the game was still alive. */
    private const val GREAT_MIN_GAP = 0.15
    private const val GREAT_MAX_WIN_BEFORE = 0.95
    private const val GREAT_MIN_WIN_AFTER = 0.30

    /** Miss: did not punish the opponent's error, without falling into a lost position. */
    private const val MISS_MIN_WIN_AFTER = 0.30

    fun classify(facts: MoveFacts): MoveClass = with(facts) {
        when {
            isBook -> MoveClass.BOOK
            loss <= NEAR_BEST -> bestKind(facts)
            opponentJustErred && loss >= INACCURACY && winAfter >= MISS_MIN_WIN_AFTER -> MoveClass.MISS
            loss < GOOD -> MoveClass.GOOD
            loss < INACCURACY -> MoveClass.INACCURACY
            loss < MISTAKE -> MoveClass.MISTAKE
            else -> MoveClass.BLUNDER
        }
    }

    private fun bestKind(facts: MoveFacts): MoveClass = with(facts) {
        when {
            isSacrifice && winBefore < BRILLIANT_MAX_WIN_BEFORE && winAfter >= BRILLIANT_MIN_WIN_AFTER -> MoveClass.BRILLIANT
            isGreat() -> MoveClass.GREAT
            isBestMove -> MoveClass.BEST
            else -> MoveClass.EXCELLENT
        }
    }

    private fun MoveFacts.isGreat(): Boolean =
        isBestMove && !isRecapture && secondBestGap >= GREAT_MIN_GAP &&
            winBefore < GREAT_MAX_WIN_BEFORE && winAfter >= GREAT_MIN_WIN_AFTER
}
