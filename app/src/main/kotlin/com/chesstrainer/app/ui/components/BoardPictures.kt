package com.chesstrainer.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.ui.board.BoardDiagram
import com.chesstrainer.ui.board.BoardWindow
import com.chesstrainer.ui.board.PieceImage

private const val HERO_FILES = 5
private const val HERO_RANKS = 4
private const val THUMBNAIL_SQUARES = 4

/** The squares of a position a picture is about, seen from one side. */
data class BoardScene(val position: Position, val focus: Set<Square>, val orientation: Color = Color.WHITE)

/** The large board picture that opens a screen: the part of the board around the scene's focus. */
@Composable
fun BoardHero(scene: BoardScene, description: String, modifier: Modifier = Modifier) {
    BoardDiagram(
        scene.position,
        BoardWindow.around(scene.focus, HERO_FILES, HERO_RANKS),
        description,
        modifier.fillMaxWidth(),
        scene.orientation,
        LocalBoardTheme.current,
    )
}

/** Small square board picture at the start of a row. */
@Composable
fun BoardThumbnail(scene: BoardScene, modifier: Modifier = Modifier) {
    val window = BoardWindow.around(scene.focus, THUMBNAIL_SQUARES, THUMBNAIL_SQUARES)
    // Keep the picture square when the focus is longer one way than the other.
    val side = maxOf(window.files, window.ranks)
    BoardDiagram(
        scene.position,
        BoardWindow.around(scene.focus, side, side),
        description = null,
        modifier,
        scene.orientation,
        LocalBoardTheme.current,
    )
}

/** One board square with a piece on it: how players are shown. */
@Composable
fun PieceTile(piece: Piece, isDark: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val theme = LocalBoardTheme.current
    Box(
        modifier.background(if (isDark) theme.darkSquare else theme.lightSquare),
        contentAlignment = Alignment.Center,
    ) { PieceImage(piece, contentDescription = null, modifier = Modifier.size(size)) }
}
