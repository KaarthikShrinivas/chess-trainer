package com.chesstrainer.app.feature.review

import com.chesstrainer.core.game.label
import com.chesstrainer.core.model.Color
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.MoveClass
import com.chesstrainer.review.MoveReview
import com.chesstrainer.tutor.KeyMoments

private val FINDS = setOf(MoveClass.BRILLIANT, MoveClass.GREAT)

/**
 * The moves worth going back to, in game order: the costliest errors of [userColor] and their best
 * find. With the side unknown, both players' moves count.
 */
fun reviewMoments(review: GameReview, userColor: Color?): List<MoveReview> {
    val sides = userColor?.let(::listOf) ?: Color.entries
    return sides.flatMap { side ->
        val find = review.moves.filter { it.color == side && it.moveClass in FINDS }.minByOrNull { it.moveClass }
        KeyMoments.pick(review, side) + listOfNotNull(find)
    }.sortedBy { it.ply }
}

/** Why a move is in the list, e.g. "Nxc7+ was much better". */
fun momentText(move: MoveReview): String = when {
    !move.moveClass.isError || move.bestSan == null -> move.moveClass.label
    move.moveClass == MoveClass.INACCURACY -> "${move.bestSan} was better"
    else -> "${move.bestSan} was much better"
}
