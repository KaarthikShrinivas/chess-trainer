package com.chesstrainer.app.feature.learn

import androidx.compose.ui.unit.min
import com.chesstrainer.app.ui.components.BoardScene
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.lessons.Lesson
import com.chesstrainer.lessons.LessonCatalog
import com.chesstrainer.lessons.LessonStep
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.math.max

/** Most files or ranks a lesson picture should span. */
private const val MAX_PICTURE_SIDE = 5

/** The lesson to offer next: [preferredId] if it is still open, else the first open one; null when all are done. */
fun nextLesson(completed: Set<String>, preferredId: String? = null): Lesson? {
    val open = LessonCatalog.all.filter { it.id !in completed }
    return open.firstOrNull { it.id == preferredId } ?: open.firstOrNull()
}

/**
 * The picture that stands for this lesson: its first exercise, around the move to find and the
 * enemy pieces that move attacks.
 */
fun Lesson.scene(): BoardScene {
    val exercise = steps.firstNotNullOfOrNull { it as? LessonStep.FindMove }
    if (exercise != null) {
        val move = exercise.solution.first().mainMove
        return BoardScene(exercise.start, focusOf(exercise, move), exercise.orientation)
    }
    val step = steps.first()
    return BoardScene(step.start, piecesOf(step), step.orientation)
}

private fun focusOf(step: LessonStep, move: Move): Set<Square> {
    val enemyKing = step.start.kingSquare(step.start.sideToMove.opposite)
    val squares = setOf(move.from, move.to)
    val withKing = squares + setOfNotNull(enemyKing)
    return if (fitsPicture(withKing)) withKing else squares
}

/** Whether [squares] are close enough together to stay clear in a small picture. */
private fun fitsPicture(squares: Set<Square>): Boolean {
    val files = squares.map { it.file }
    val ranks = squares.map { it.rank }
    return files.max() - files.min() < MAX_PICTURE_SIDE && ranks.max() - ranks.min() < MAX_PICTURE_SIDE
}

/** Every piece that is not a pawn, for endgames where the kings and rooks are the lesson. */
private fun piecesOf(step: LessonStep): Set<Square> =
    step.start.pieces().filter { (_, piece) -> piece.type != PieceType.PAWN }.map { (square, _) -> square }.toSet()
