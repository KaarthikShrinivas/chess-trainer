package com.chesstrainer.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.core.model.Color as Side

/**
 * A still picture of part of the board, like a diagram in a chess book. Not interactive; use
 * [ChessBoard] to play moves.
 *
 * @param window the squares shown; the picture takes its shape.
 * @param description read by screen readers; null when the text beside it says the same.
 */
@Composable
fun BoardDiagram(
    position: Position,
    window: BoardWindow,
    description: String?,
    modifier: Modifier = Modifier,
    orientation: Side = Side.WHITE,
    theme: BoardTheme = BoardTheme.Default,
) {
    val painters = rememberPiecePainters()
    val labelled = if (description == null) Modifier else Modifier.semantics { contentDescription = description }
    Canvas(modifier.aspectRatio(window.files.toFloat() / window.ranks).then(labelled)) {
        val cell = size.width / window.files
        Square.ALL.filter { it in window }.forEach { square ->
            val column = square.file - window.firstFile
            val row = square.rank - window.firstRank
            val topLeft = when (orientation) {
                Side.WHITE -> Offset(column * cell, (window.ranks - 1 - row) * cell)
                Side.BLACK -> Offset((window.files - 1 - column) * cell, row * cell)
            }
            drawRect(if (square.isDark) theme.darkSquare else theme.lightSquare, topLeft, Size(cell, cell))
            val painter = position.pieceAt(square)?.let(painters::get) ?: return@forEach
            translate(topLeft.x, topLeft.y) { with(painter) { draw(Size(cell, cell)) } }
        }
    }
}
