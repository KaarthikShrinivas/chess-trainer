package com.chesstrainer.ui.board

import com.chesstrainer.core.model.PieceType

/**
 * Piece shapes drawn from Unicode chess symbols. The solid set is used for both colours and
 * tinted when drawn. U+FE0E asks for text (not emoji) presentation.
 * A licensed vector piece set can replace this later without touching callers.
 */
internal object PieceGlyphs {

    private const val TEXT_PRESENTATION = "︎"

    fun glyph(type: PieceType): String = when (type) {
        PieceType.KING -> "♚"
        PieceType.QUEEN -> "♛"
        PieceType.ROOK -> "♜"
        PieceType.BISHOP -> "♝"
        PieceType.KNIGHT -> "♞"
        PieceType.PAWN -> "♟"
    } + TEXT_PRESENTATION
}
