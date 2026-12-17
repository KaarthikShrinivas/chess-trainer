package com.chesstrainer.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position

/** Default time for a piece to glide to its new square. */
const val DEFAULT_MOVE_ANIMATION_MS = 220

/** One piece gliding from [from] to [to]. */
data class PieceSlide(val piece: Piece, val from: Square, val to: Square)

/**
 * Pieces that move when [move] turns [before] into [after]: the mover, plus the rook when castling.
 * Returns an empty list when [after] is not the result of [move] (new game, undo, jump in history),
 * so only real moves are animated.
 */
fun slidesFor(before: Position, after: Position, move: Move): List<PieceSlide> {
    if (!before.isLegal(move) || before.play(move) != after) return emptyList()
    val mover = before.pieceAt(move.from) ?: return emptyList()
    val slides = mutableListOf(PieceSlide(mover, move.from, move.to))
    if (before.isCastling(move)) {
        val kingSide = move.to.file > move.from.file
        val rookFrom = Square.of(if (kingSide) 7 else 0, move.from.rank)
        val rookTo = Square.of(if (kingSide) 5 else 3, move.from.rank)
        before.pieceAt(rookFrom)?.let { slides += PieceSlide(it, rookFrom, rookTo) }
    }
    return slides
}

/** Slides in progress; [progress] is read at draw time so only the canvas redraws each frame. */
internal class MoveAnimationState(val slides: List<PieceSlide>, val progress: () -> Float) {
    val movingTo: Set<Square> = slides.map { it.to }.toSet()

    val isRunning: Boolean get() = slides.isNotEmpty() && progress() < 1f
}

/** Holds the position drawn last time, to compare against the next one. */
private class PreviousPosition(var value: Position? = null)

/** Starts a glide animation whenever [position] changes by exactly [lastMove]. */
@Composable
internal fun rememberMoveAnimation(position: Position, lastMove: Move?, durationMs: Int): MoveAnimationState {
    val previous = remember { PreviousPosition() }
    val slides = remember(position) {
        val before = previous.value
        previous.value = position
        if (before == null || lastMove == null || durationMs <= 0) emptyList() else slidesFor(before, position, lastMove)
    }
    val progress = remember(position) { Animatable(if (slides.isEmpty()) 1f else 0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(durationMillis = durationMs, easing = FastOutSlowInEasing))
    }
    return remember(slides, progress) { MoveAnimationState(slides) { progress.value } }
}
