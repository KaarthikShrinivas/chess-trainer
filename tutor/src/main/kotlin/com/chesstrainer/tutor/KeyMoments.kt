package com.chesstrainer.tutor

import com.chesstrainer.core.model.Color
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.MoveClass
import com.chesstrainer.review.MoveReview

/** Picks the moves worth a tutor's time: the player's costliest errors, in game order. */
object KeyMoments {

    /** At most this many moments per game, so the session stays short. */
    const val MAX_MOMENTS = 3

    private val SERIOUS = setOf(MoveClass.BLUNDER, MoveClass.MISS, MoveClass.MISTAKE)

    /**
     * The [userColor] player's blunders, misses and mistakes with the biggest drop in winning
     * chance; inaccuracies only when there are none of those. Moves without an engine best move
     * are skipped, as there is nothing to teach from them.
     */
    fun pick(review: GameReview, userColor: Color, max: Int = MAX_MOMENTS): List<MoveReview> {
        val own = review.moves.filter { it.color == userColor && it.bestMove != null && it.bestMove != it.move }
        val serious = own.filter { it.moveClass in SERIOUS }
        val pool = serious.ifEmpty { own.filter { it.moveClass == MoveClass.INACCURACY } }
        return pool.sortedByDescending { it.winBefore - it.winAfter }.take(max).sortedBy { it.ply }
    }
}
