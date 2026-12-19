package com.chesstrainer.app.feature.review

import androidx.compose.ui.graphics.Color
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.review.MoveClass
import com.chesstrainer.review.MoveReview
import com.chesstrainer.review.Opening
import com.chesstrainer.review.PositionEval
import java.util.Locale
import kotlin.math.abs

/** The app's own colour for each move class: cool colours for good moves, warm for errors. */
val MoveClass.color: Color
    get() = when (this) {
        MoveClass.BRILLIANT -> Color(0xFF2FB5C9)
        MoveClass.GREAT -> Color(0xFF5B8BD8)
        MoveClass.BEST -> Color(0xFF7DB43A)
        MoveClass.EXCELLENT -> Color(0xFF93C25A)
        MoveClass.GOOD -> Color(0xFF9AAE84)
        MoveClass.BOOK -> Color(0xFFA88865)
        MoveClass.INACCURACY -> Color(0xFFE6C440)
        MoveClass.MISTAKE -> Color(0xFFE8913B)
        MoveClass.MISS -> Color(0xFFE0675A)
        MoveClass.BLUNDER -> Color(0xFFD9413B)
    }

/** One-line coach comment for a reviewed move. */
fun explain(move: MoveReview, opening: Opening?): String {
    val best = move.bestSan?.takeIf { it != move.san }
    val bestHint = best?.let { " Best was $it." } ?: ""
    return when (move.moveClass) {
        MoveClass.BOOK -> "${move.san} is a book move." + (opening?.let { " ${it.name}." } ?: "")
        MoveClass.BRILLIANT -> "${move.san} is brilliant! A strong sacrifice."
        MoveClass.GREAT -> "${move.san} is a great move, the only good one here."
        MoveClass.BEST -> "${move.san} is the best move."
        MoveClass.EXCELLENT -> "${move.san} is excellent.$bestHint"
        MoveClass.GOOD -> "${move.san} is good.$bestHint"
        MoveClass.INACCURACY -> "${move.san} is an inaccuracy.$bestHint"
        MoveClass.MISTAKE -> "${move.san} is a mistake.$bestHint"
        MoveClass.MISS -> "${move.san} misses a chance to punish the last move.$bestHint"
        MoveClass.BLUNDER -> "${move.san} is a blunder.$bestHint"
    }
}

/**
 * Evaluation as players read it, from White's side: "+1.3", "-0.4", "M3" (White mates),
 * "-M2" (Black mates), "1-0"/"0-1" once mated.
 */
fun evalText(eval: PositionEval, whiteToMove: Boolean): String {
    val sign = if (whiteToMove) 1 else -1
    return when (val score = eval.score) {
        is EngineScore.Mate -> when {
            score.moves == 0 -> if (whiteToMove) "0-1" else "1-0"
            score.moves * sign > 0 -> "M${abs(score.moves)}"
            else -> "-M${abs(score.moves)}"
        }

        is EngineScore.Centipawns -> {
            val pawns = score.value * sign / 100.0
            when {
                score.value == 0 -> "0.0"
                pawns > 0 -> "+" + String.format(Locale.ROOT, "%.1f", pawns)
                else -> String.format(Locale.ROOT, "%.1f", pawns)
            }
        }
    }
}

/** Pawn advantage from which the bar drops decimals ("16" rather than "16.4"), so labels stay short. */
private const val WHOLE_PAWNS_FROM = 10.0

/**
 * Short label for the eval bar: the size of the advantage without a sign ("1.3", "16", "M2",
 * "1-0"), like other review apps; the bar's fill already shows who is ahead.
 */
fun evalBarText(eval: PositionEval, whiteToMove: Boolean): String {
    val score = eval.score
    if (score is EngineScore.Centipawns) {
        val pawns = abs(score.value) / 100.0
        if (pawns >= WHOLE_PAWNS_FROM) return pawns.toInt().toString()
    }
    return evalText(eval, whiteToMove).removePrefix("+").removePrefix("-")
}
