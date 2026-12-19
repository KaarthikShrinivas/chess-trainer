package com.chesstrainer.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import kotlin.math.abs

/** Default time for pieces to glide to their new squares. */
const val DEFAULT_MOVE_ANIMATION_MS = 220

/** One piece gliding from [from] to [to]. */
data class PieceSlide(val piece: Piece, val from: Square, val to: Square)

/** A piece fading in or out on one square (captures, promotions, pieces coming back on undo). */
data class PieceFade(val piece: Piece, val square: Square)

/** Everything that changes between two positions. */
data class PositionTransition(
    val slides: List<PieceSlide>,
    val fadeIns: List<PieceFade>,
    val fadeOuts: List<PieceFade>,
) {
    val isEmpty: Boolean get() = slides.isEmpty() && fadeIns.isEmpty() && fadeOuts.isEmpty()

    companion object {
        val NONE = PositionTransition(emptyList(), emptyList(), emptyList())
    }
}

/**
 * Works out how to animate from [before] to [after], for any two positions: one move forward,
 * one move back, or a jump across many moves.
 *
 * Pieces that left a square are paired with identical pieces that arrived elsewhere, nearest
 * first, and glide; anything unpaired fades out (gone) or fades in (new). This covers castling,
 * en passant, promotion and captured pieces reappearing when stepping back.
 */
fun transitionBetween(before: Position, after: Position): PositionTransition {
    if (before == after) return PositionTransition.NONE
    val left = Square.ALL.mapNotNull { sq -> before.pieceAt(sq)?.takeIf { it != after.pieceAt(sq) }?.let { sq to it } }
    val arrived = Square.ALL.mapNotNull { sq ->
        after.pieceAt(sq)?.takeIf { it != before.pieceAt(sq) }?.let { sq to it }
    }

    val slides = mutableListOf<PieceSlide>()
    val unmatchedArrivals = arrived.toMutableList()
    val fadeOuts = mutableListOf<PieceFade>()
    left.sortedBy { (from, piece) -> nearestDistance(from, piece, arrived) }.forEach { (from, piece) ->
        val target = unmatchedArrivals.filter { it.second == piece }.minByOrNull { distance(from, it.first) }
        if (target == null) {
            fadeOuts += PieceFade(piece, from)
        } else {
            unmatchedArrivals.remove(target)
            slides += PieceSlide(piece, from, target.first)
        }
    }
    val fadeIns = unmatchedArrivals.map { (square, piece) -> PieceFade(piece, square) }
    return PositionTransition(slides, fadeIns, fadeOuts)
}

private fun distance(a: Square, b: Square): Int = abs(a.file - b.file) + abs(a.rank - b.rank)

private fun nearestDistance(from: Square, piece: Piece, arrived: List<Pair<Square, Piece>>): Int =
    arrived.filter { it.second == piece }.minOfOrNull { distance(from, it.first) } ?: Int.MAX_VALUE

/** A running transition; [progress] is read at draw time so only the canvas redraws each frame. */
internal class MoveAnimationState(val transition: PositionTransition, val progress: () -> Float) {
    /** Squares of the new position that the animation draws itself. */
    val animatedSquares: Set<Square> =
        (transition.slides.map { it.to } + transition.fadeIns.map { it.square }).toSet()

    val isRunning: Boolean get() = !transition.isEmpty && progress() < 1f
}

/** Holds the position drawn last time, to compare against the next one. */
private class PreviousPosition(var value: Position? = null)

/** Animates every change of [position]: moves, undo, and jumps through the move history. */
@Composable
internal fun rememberMoveAnimation(position: Position, durationMs: Int): MoveAnimationState {
    val previous = remember { PreviousPosition() }
    val transition = remember(position) {
        val before = previous.value
        previous.value = position
        if (before == null || durationMs <= 0) PositionTransition.NONE else transitionBetween(before, position)
    }
    val progress = remember(position) { Animatable(if (transition.isEmpty) 1f else 0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(durationMillis = durationMs, easing = FastOutSlowInEasing))
    }
    return remember(transition, progress) { MoveAnimationState(transition) { progress.value } }
}
