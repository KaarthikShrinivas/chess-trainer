package com.chesstrainer.tutor

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Square

/**
 * The exchange in progress at a point of a game: material is judged from before it began, so
 * taking back a piece the opponent just captured is a recapture, not a win of material.
 *
 * @property baselineWhite White's material lead before the run of captures leading to this point.
 * @property recaptureSquare where the opponent just captured, when the last move was a capture.
 */
data class Exchange(val baselineWhite: Int, val recaptureSquare: Square?) {

    /** [baselineWhite] from [color]'s side. */
    fun baseline(color: Color): Int = if (color == Color.WHITE) baselineWhite else -baselineWhite

    companion object {
        /** Longest run of captures looked back over. */
        private const val MAX_PLIES_BACK = 6

        /** The exchange in progress after [ply] moves of [game]. */
        fun at(game: Game, ply: Int): Exchange {
            var start = ply
            while (start > 0 && ply - start < MAX_PLIES_BACK && game.positionAt(start - 1).isCapture(
                    game.moves[start - 1],
                )
            ) {
                start--
            }
            val lastWasCapture = start < ply
            return Exchange(
                baselineWhite = BoardVision.materialLead(game.positionAt(start), Color.WHITE),
                recaptureSquare = if (lastWasCapture) game.moves[ply - 1].to else null,
            )
        }
    }
}
