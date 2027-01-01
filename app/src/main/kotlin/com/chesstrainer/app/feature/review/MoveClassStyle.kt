package com.chesstrainer.app.feature.review

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.review.MoveClass
import com.chesstrainer.review.MoveReview
import com.chesstrainer.review.Opening
import com.chesstrainer.review.PositionEval
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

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

/** Colour for words about a move; the class colours above are too light for text on a light screen. */
@Composable
fun MoveClass.textColor(): Color = when {
    isError -> MaterialTheme.colorScheme.error
    this == MoveClass.GOOD || this == MoveClass.BOOK -> MaterialTheme.colorScheme.onSurface
    else -> MaterialTheme.colorScheme.tertiary
}

/** Ends a sentence that starts with the move: "Nf6 is a blunder". */
val MoveClass.verdict: String
    get() = when (this) {
        MoveClass.BRILLIANT -> "is brilliant"
        MoveClass.GREAT -> "is a great move"
        MoveClass.BEST -> "is the best move"
        MoveClass.EXCELLENT -> "is excellent"
        MoveClass.GOOD -> "is good"
        MoveClass.BOOK -> "is a book move"
        MoveClass.INACCURACY -> "is an inaccuracy"
        MoveClass.MISTAKE -> "is a mistake"
        MoveClass.MISS -> "is a missed chance"
        MoveClass.BLUNDER -> "is a blunder"
    }

/** The line under the verdict: why, or what was better, and the move's accuracy. */
fun verdictDetail(move: MoveReview, opening: Opening?): String {
    val reason = when (move.moveClass) {
        MoveClass.BOOK -> opening?.name
        MoveClass.BRILLIANT -> "A strong sacrifice"
        MoveClass.GREAT -> "The only good move here"
        else -> move.bestSan?.takeIf { it != move.san }?.let { "Best was $it" }
    }
    return listOfNotNull(reason, "Accuracy ${move.accuracy.toInt()}").joinToString(". ")
}

/** Accuracy of a player as a whole number, or a dash when they made too few moves. */
fun accuracyText(accuracy: Double?): String = accuracy?.roundToInt()?.toString() ?: "–"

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
