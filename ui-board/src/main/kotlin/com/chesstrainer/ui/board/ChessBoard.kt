package com.chesstrainer.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.core.model.Color as Side

private const val FILES = 8
private const val COORD_SCALE = 0.2f
private const val DOT_RADIUS = 0.16f
private const val CAPTURE_RING_WIDTH = 0.08f
private const val PIECE_SHADOW_OFFSET = 0.025f
private const val PIECE_SHADOW_ALPHA = 0.28f
private val PIECE_SHADOW = ColorFilter.tint(Color.Black)

/**
 * Stateless chess board. The caller owns the selection and reacts to taps.
 *
 * @param orientation colour shown at the bottom.
 * @param lastMove squares highlighted as the last move.
 * @param animationMs how long pieces take to glide to a new position (a move, undo or history
 *   jump); 0 turns animation off.
 * @param arrows drawn over the pieces, e.g. the engine's best move in a review.
 * @param badge a mark on one square, e.g. the class of the last move in a review.
 */
@Composable
fun ChessBoard(
    position: Position,
    onSquareTap: (Square) -> Unit,
    modifier: Modifier = Modifier,
    orientation: Side = Side.WHITE,
    selected: Square? = null,
    legalTargets: Set<Square> = emptySet(),
    lastMove: Move? = null,
    theme: BoardTheme = BoardTheme.Default,
    showCoordinates: Boolean = true,
    animationMs: Int = DEFAULT_MOVE_ANIMATION_MS,
    arrows: List<BoardArrow> = emptyList(),
    badge: SquareBadge? = null,
) {
    val animation = rememberMoveAnimation(position, animationMs)
    val textMeasurer = rememberTextMeasurer()
    val piecePainters = rememberPiecePainters()
    val currentOnTap = rememberUpdatedState(onSquareTap)
    val currentOrientation = rememberUpdatedState(orientation)
    val checkedKing = if (position.isInCheck()) position.kingSquare(position.sideToMove) else null
    val checkGlow = rememberCheckGlow(checkedKing)
    val badgeScale = rememberPopScale(badge)

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription = "Chess board" }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    squareAt(offset, size.width.toFloat(), currentOrientation.value)?.let(currentOnTap.value)
                }
            },
    ) {
        val geometry = BoardGeometry(size.width / FILES, orientation)
        drawSquares(geometry, theme)
        drawHighlights(geometry, theme, selected, lastMove)
        checkedKing?.let { drawCheckGlow(geometry.center(it), geometry.cell, theme.checkTint, checkGlow) }
        if (showCoordinates) drawCoordinates(geometry, theme, textMeasurer)
        drawPieces(geometry, position, piecePainters, animation)
        drawLegalTargets(geometry, theme, position, legalTargets)
        arrows.forEach { drawArrow(geometry.center(it.from), geometry.center(it.to), geometry.cell, it.color) }
        badge?.let { drawBadge(geometry.topLeft(it.square), geometry.cell, it, badgeScale) }
    }
}

/** Maps between squares and pixel positions for one orientation. */
private class BoardGeometry(val cell: Float, private val orientation: Side) {
    fun column(square: Square): Int = if (orientation == Side.WHITE) square.file else FILES - 1 - square.file
    fun row(square: Square): Int = if (orientation == Side.WHITE) FILES - 1 - square.rank else square.rank
    fun topLeft(square: Square): Offset = Offset(column(square) * cell, row(square) * cell)
    fun center(square: Square): Offset = topLeft(square) + Offset(cell / 2, cell / 2)
}

private fun squareAt(offset: Offset, boardWidth: Float, orientation: Side): Square? {
    if (boardWidth <= 0f) return null
    val cell = boardWidth / FILES
    val column = (offset.x / cell).toInt()
    val row = (offset.y / cell).toInt()
    if (column !in 0 until FILES || row !in 0 until FILES) return null
    val file = if (orientation == Side.WHITE) column else FILES - 1 - column
    val rank = if (orientation == Side.WHITE) FILES - 1 - row else row
    return Square.of(file, rank)
}

private fun DrawScope.drawSquares(geometry: BoardGeometry, theme: BoardTheme) {
    Square.ALL.forEach { square ->
        val color = if (square.isDark) theme.darkSquare else theme.lightSquare
        drawRect(color, geometry.topLeft(square), Size(geometry.cell, geometry.cell))
    }
}

private fun DrawScope.drawHighlights(geometry: BoardGeometry, theme: BoardTheme, selected: Square?, lastMove: Move?) {
    val cellSize = Size(geometry.cell, geometry.cell)
    lastMove?.let {
        drawRect(theme.lastMoveTint, geometry.topLeft(it.from), cellSize)
        drawRect(theme.lastMoveTint, geometry.topLeft(it.to), cellSize)
    }
    selected?.let { drawRect(theme.selectedTint, geometry.topLeft(it), cellSize) }
}

private fun DrawScope.drawLegalTargets(
    geometry: BoardGeometry,
    theme: BoardTheme,
    position: Position,
    targets: Set<Square>,
) {
    targets.forEach { square ->
        val center = geometry.center(square)
        if (position.pieceAt(square) != null) {
            val width = geometry.cell * CAPTURE_RING_WIDTH
            drawCircle(theme.legalTargetDot, geometry.cell / 2 - width / 2, center, style = Stroke(width))
        } else {
            drawCircle(theme.legalTargetDot, geometry.cell * DOT_RADIUS, center)
        }
    }
}

private fun DrawScope.drawCoordinates(geometry: BoardGeometry, theme: BoardTheme, measurer: TextMeasurer) {
    val style = TextStyle(fontSize = (geometry.cell * COORD_SCALE).toSp(), fontWeight = FontWeight.SemiBold)
    val pad = geometry.cell * 0.06f
    Square.ALL.forEach { square ->
        val color = if (square.isDark) theme.coordinateOnDark else theme.coordinateOnLight
        val topLeft = geometry.topLeft(square)
        if (geometry.column(square) == 0) {
            drawText(measurer, "${square.rank + 1}", topLeft + Offset(pad, pad), style.copy(color = color))
        }
        if (geometry.row(square) == FILES - 1) {
            val label = measurer.measure("${'a' + square.file}", style)
            val offset = Offset(geometry.cell - label.size.width - pad, geometry.cell - label.size.height - pad / 2)
            drawText(label, color, topLeft + offset)
        }
    }
}

/** Draws resting pieces, then fading and gliding pieces on top so they pass over the others. */
private fun DrawScope.drawPieces(
    geometry: BoardGeometry,
    position: Position,
    painters: Map<Piece, Painter>,
    animation: MoveAnimationState,
) {
    val isAnimating = animation.isRunning
    position.pieces().forEach { (square, piece) ->
        if (isAnimating && square in animation.animatedSquares) return@forEach
        drawPiece(painters[piece], geometry.topLeft(square), geometry.cell)
    }
    if (!isAnimating) return
    val t = animation.progress()
    val transition = animation.transition
    transition.fadeOuts.forEach {
        drawPiece(
            painters[it.piece],
            geometry.topLeft(it.square),
            geometry.cell,
            alpha = 1f - t,
        )
    }
    transition.fadeIns.forEach { drawPiece(painters[it.piece], geometry.topLeft(it.square), geometry.cell, alpha = t) }
    transition.slides.forEach { slide ->
        val topLeft = lerp(geometry.topLeft(slide.from), geometry.topLeft(slide.to), t)
        drawPiece(painters[slide.piece], topLeft, geometry.cell)
    }
}

/** Draws a piece over a soft offset shadow, so pieces sit on the board instead of floating flat. */
private fun DrawScope.drawPiece(painter: Painter?, topLeft: Offset, cell: Float, alpha: Float = 1f) {
    if (painter == null) return
    val shown = alpha.coerceIn(0f, 1f)
    val shadowOffset = cell * PIECE_SHADOW_OFFSET
    translate(topLeft.x + shadowOffset, topLeft.y + shadowOffset) {
        with(painter) { draw(Size(cell, cell), alpha = shown * PIECE_SHADOW_ALPHA, colorFilter = PIECE_SHADOW) }
    }
    translate(topLeft.x, topLeft.y) {
        with(painter) { draw(Size(cell, cell), alpha = shown) }
    }
}
