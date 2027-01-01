package com.chesstrainer.ui.board

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Colours used to draw the board. Every palette here is original to this app. */
@Immutable
data class BoardTheme(
    val id: String,
    val name: String,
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
        /** The green and buff of a club's roll-up board: the default. */
        val Forest = BoardTheme(
            id = "forest",
            name = "Forest",
            lightSquare = Color(0xFFE8E3D3),
            darkSquare = Color(0xFF64836D),
            lastMoveTint = Color(0x9ED9BF5B),
            selectedTint = Color(0x80F3DE6A),
            legalTargetDot = Color(0x4D0B1A12),
            checkTint = Color(0xF0E0533D),
            coordinateOnLight = Color(0xFF64836D),
            coordinateOnDark = Color(0xFFE8E3D3),
        )

        /** Warm maple and walnut wood. */
        val Walnut = BoardTheme(
            id = "walnut",
            name = "Walnut",
            lightSquare = Color(0xFFEBD6B4),
            darkSquare = Color(0xFFA6744D),
            lastMoveTint = Color(0x8CD9C04A),
            selectedTint = Color(0x80E8CF58),
            legalTargetDot = Color(0x4D2A160A),
            checkTint = Color(0xF0E0533D),
            coordinateOnLight = Color(0xFFA6744D),
            coordinateOnDark = Color(0xFFEBD6B4),
        )

        /** Slate blue and sand. */
        val Slate = BoardTheme(
            id = "slate",
            name = "Slate",
            lightSquare = Color(0xFFE8DFCC),
            darkSquare = Color(0xFF5F7E96),
            lastMoveTint = Color(0xA6F4D35A),
            selectedTint = Color(0x8862B6CB),
            legalTargetDot = Color(0x55101418),
            checkTint = Color(0xF0E0533D),
            coordinateOnLight = Color(0xFF5F7E96),
            coordinateOnDark = Color(0xFFE8DFCC),
        )

        val Default = Forest
        val all: List<BoardTheme> = listOf(Forest, Walnut, Slate)

        /** The theme with [id], or the default when the id is unknown (e.g. a removed theme). */
        fun byId(id: String?): BoardTheme = all.firstOrNull { it.id == id } ?: Default
    }
}
