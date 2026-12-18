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
) {
    companion object {
        /** Slate blue and sand: the app's own default board. */
        val Default = BoardTheme(
            lightSquare = Color(0xFFE8DFCC),
            darkSquare = Color(0xFF5F7E96),
            lastMoveTint = Color(0xA6F4D35A),
            selectedTint = Color(0x8862B6CB),
            legalTargetDot = Color(0x55101418),
            checkTint = Color(0xF0E0533D),
            coordinateOnLight = Color(0xFF5F7E96),
            coordinateOnDark = Color(0xFFE8DFCC),
        )
    }
}
