package com.chesstrainer.tutor

import com.chesstrainer.core.model.Square

/** The idea behind a strong move, as the tutor names it. Ordered roughly from most to least forcing. */
enum class Motif {
    BACK_RANK_MATE,
    MATE,
    FORK,
    DISCOVERED_ATTACK,
    PIN,
    SKEWER,
    FREE_PIECE,
    PROMOTION,
    WINS_MATERIAL,
    POSITIONAL,
    ;

    /** True for patterns that win by force (mate or material), as opposed to a quiet improvement. */
    val isTactical: Boolean get() = this != POSITIONAL
}

/**
 * Where a [motif] appears in a line of moves.
 *
 * @property moveIndex index in the line of the move that creates the pattern (0 = the first move).
 * @property square the key piece after that move: the forking, pinning or capturing piece.
 * @property targets the pieces it hits, most important first.
 * @property mateIn moves to mate when the motif is a mate; null otherwise.
 * @property materialGain pawns won within the line (0 when nothing is won).
 */
data class MotifHit(
    val motif: Motif,
    val moveIndex: Int = 0,
    val square: Square? = null,
    val targets: List<Square> = emptyList(),
    val mateIn: Int? = null,
    val materialGain: Int = 0,
)
