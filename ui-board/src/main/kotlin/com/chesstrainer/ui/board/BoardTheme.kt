package com.chesstrainer.ui.board

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Colours used to draw the board. The default palette is original to this app. */
@Immutable
data class BoardTheme(
    val lightSquare: Color,
    val darkSquare: Color,
    val lastMoveTint: Color,
    val selectedTint: Color,
    val legalTargetDot: Color,
    val checkTint: Color,
    val coordinateOnLight: Color,
    val coordinateOnDark: Color,
    val whitePieceFill: Color,
    val whitePieceOutline: Color,
    val blackPieceFill: Color,
    val blackPieceOutline: Color,
) {
    companion object {
        /** Slate blue and sand: the app's own default board. */
        val Default = BoardTheme(
            lightSquare = Color(0xFFE8DFCC),
            darkSquare = Color(0xFF5F7E96),
            lastMoveTint = Color(0x66F2C14E),
            selectedTint = Color(0x8862B6CB),
            legalTargetDot = Color(0x55101418),
            checkTint = Color(0xAAE0533D),
            coordinateOnLight = Color(0xFF5F7E96),
            coordinateOnDark = Color(0xFFE8DFCC),
            whitePieceFill = Color(0xFFFAFAF7),
            whitePieceOutline = Color(0xFF1B1F23),
            blackPieceFill = Color(0xFF1B1F23),
            blackPieceOutline = Color(0xFFBFC5CA),
        )
    }
}
