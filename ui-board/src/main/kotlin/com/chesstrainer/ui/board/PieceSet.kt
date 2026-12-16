package com.chesstrainer.ui.board

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType

/**
 * The "cburnett" piece set by Colin M.L. Burnett, licensed GPLv2 or later
 * (https://en.wikipedia.org/wiki/User:Cburnett), as distributed with lichess.
 */
internal object CburnettPieces {

    @DrawableRes
    fun drawable(piece: Piece): Int = if (piece.color == Color.WHITE) white(piece.type) else black(piece.type)

    private fun white(type: PieceType): Int = when (type) {
        PieceType.KING -> R.drawable.piece_cburnett_wk
        PieceType.QUEEN -> R.drawable.piece_cburnett_wq
        PieceType.ROOK -> R.drawable.piece_cburnett_wr
        PieceType.BISHOP -> R.drawable.piece_cburnett_wb
        PieceType.KNIGHT -> R.drawable.piece_cburnett_wn
        PieceType.PAWN -> R.drawable.piece_cburnett_wp
    }

    private fun black(type: PieceType): Int = when (type) {
        PieceType.KING -> R.drawable.piece_cburnett_bk
        PieceType.QUEEN -> R.drawable.piece_cburnett_bq
        PieceType.ROOK -> R.drawable.piece_cburnett_br
        PieceType.BISHOP -> R.drawable.piece_cburnett_bb
        PieceType.KNIGHT -> R.drawable.piece_cburnett_bn
        PieceType.PAWN -> R.drawable.piece_cburnett_bp
    }
}

private val ALL_PIECES: List<Piece> =
    Color.entries.flatMap { color -> PieceType.entries.map { type -> Piece(color, type) } }

/** Painters for all 12 pieces, loaded once per composition. */
@Composable
internal fun rememberPiecePainters(): Map<Piece, Painter> =
    ALL_PIECES.associateWith { painterResource(CburnettPieces.drawable(it)) }

/** A single piece image, for UI outside the board (promotion picker, captured pieces). */
@Composable
fun PieceImage(piece: Piece, contentDescription: String?, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(CburnettPieces.drawable(piece)),
        contentDescription = contentDescription,
        modifier = modifier,
    )
}
