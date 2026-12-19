package com.chesstrainer.playstyle

/** A side of the user's play, scored 0..100. */
enum class TraitKind(val label: String) {
    AGGRESSION("Aggression"),
    TACTICS("Tactics"),
    SOLIDITY("Solidity"),
    ENDGAME("Endgame"),
    OPENING("Opening"),
}

/** [score] is null when the games don't show enough of this side yet (e.g. no reviews). */
data class TraitScore(val kind: TraitKind, val score: Int?)

/** The personality the profile shows, picked from the strongest trait. */
enum class Archetype(val title: String, val summary: String) {
    ATTACKER(
        "The Attacker",
        "You go after the king: lots of checks, captures and pawn storms, and you aren't afraid to give material.",
    ),
    TACTICIAN("The Tactician", "You spot combinations and find strong moves in sharp middlegames."),
    ROCK("The Rock", "Solid and hard to beat: you rarely blunder and seldom lose quickly."),
    GRINDER("The Grinder", "You shine in long games and endgames, squeezing points out of small edges."),
    THEORIST("The Theorist", "You know your openings and come out of them with good positions."),
    ALL_ROUNDER("The All-Rounder", "A balanced player with no single trait standing out."),
    ;

    companion object {
        fun forTrait(kind: TraitKind): Archetype = when (kind) {
            TraitKind.AGGRESSION -> ATTACKER
            TraitKind.TACTICS -> TACTICIAN
            TraitKind.SOLIDITY -> ROCK
            TraitKind.ENDGAME -> GRINDER
            TraitKind.OPENING -> THEORIST
        }
    }
}

/**
 * Turns raw rates into 0..100 trait scores. The reference ranges are the app's own estimates of
 * club-level play (weak end to strong end); they are not taken from any rating site.
 */
internal object TraitScoring {

    /** Fewer reviewed moves than this in a phase: that phase's accuracy is not trusted. */
    const val MIN_PHASE_MOVES = 20
    const val MIN_REVIEWED_GAMES = 3
    const val MIN_ENDGAME_GAMES = 3

    fun aggression(m: StyleMetrics): Int = weighted(
        ACTIVE_MOVES.of(m.activeMoveRate) to ACTIVITY_WEIGHT,
        SACRIFICES.of(m.sacrificesPerGame) to SACRIFICE_WEIGHT,
        PAWN_STORMS.of(m.pawnStormsPerGame) to STORM_WEIGHT,
    )

    fun tactics(m: StyleMetrics): Int? {
        if (m.reviewedGames < MIN_REVIEWED_GAMES) return null
        val middlegame = m.phaseAccuracy[GamePhase.MIDDLEGAME] ?: return null
        return weighted(
            PHASE_ACCURACY.of(middlegame) to TACTICS_ACCURACY_WEIGHT,
            GREAT_MOVES.of(m.greatMovesPerGame) to GREAT_MOVE_WEIGHT,
        )
    }

    fun solidity(m: StyleMetrics): Int {
        val quickLosses = QUICK_LOSSES.of(m.quickLossShare)
        val blunders =
            m.blundersPerGame?.takeIf { m.reviewedGames >= MIN_REVIEWED_GAMES } ?: return quickLosses.toScore()
        return weighted(BLUNDERS.of(blunders) to BLUNDER_WEIGHT, quickLosses to QUICK_LOSS_WEIGHT)
    }

    fun endgame(m: StyleMetrics): Int? {
        val conversion = m.endgameScore?.takeIf { m.endgameGames >= MIN_ENDGAME_GAMES }?.let(ENDGAME_SCORE::of)
        val accuracy = m.phaseAccuracy[GamePhase.ENDGAME]?.let(PHASE_ACCURACY::of)
        return when {
            accuracy != null && conversion != null -> weighted(
                accuracy to ENDGAME_ACCURACY_WEIGHT,
                conversion to CONVERSION_WEIGHT,
            )

            accuracy != null -> accuracy.toScore()

            conversion != null -> conversion.toScore()

            else -> null
        }
    }

    fun opening(m: StyleMetrics): Int? {
        if (m.reviewedGames < MIN_REVIEWED_GAMES) return null
        return m.phaseAccuracy[GamePhase.OPENING]?.let { OPENING_ACCURACY.of(it).toScore() }
    }

    /** A reference range from the weak end to the strong end; either end may be the larger number. */
    private class ReferenceRange(val weak: Double, val strong: Double) {
        /** Maps [value] onto 0..1 (0 = weak end, 1 = strong end), clamped. */
        fun of(value: Double): Double = ((value - weak) / (strong - weak)).coerceIn(0.0, 1.0)
    }

    private val ACTIVE_MOVES = ReferenceRange(weak = 0.12, strong = 0.35)
    private val SACRIFICES = ReferenceRange(weak = 0.0, strong = 0.5)
    private val PAWN_STORMS = ReferenceRange(weak = 0.0, strong = 3.0)
    private val PHASE_ACCURACY = ReferenceRange(weak = 60.0, strong = 95.0)
    private val OPENING_ACCURACY = ReferenceRange(weak = 70.0, strong = 98.0)
    private val GREAT_MOVES = ReferenceRange(weak = 0.0, strong = 1.0)
    private val QUICK_LOSSES = ReferenceRange(weak = 0.4, strong = 0.0)
    private val BLUNDERS = ReferenceRange(weak = 2.0, strong = 0.0)
    private val ENDGAME_SCORE = ReferenceRange(weak = 0.0, strong = 1.0)
    private const val MAX_SCORE = 100

    // Relative weights of the parts of each trait.
    private const val ACTIVITY_WEIGHT = 0.6
    private const val SACRIFICE_WEIGHT = 0.2
    private const val STORM_WEIGHT = 0.2
    private const val TACTICS_ACCURACY_WEIGHT = 0.7
    private const val GREAT_MOVE_WEIGHT = 0.3
    private const val BLUNDER_WEIGHT = 0.6
    private const val QUICK_LOSS_WEIGHT = 0.4
    private const val ENDGAME_ACCURACY_WEIGHT = 0.6
    private const val CONVERSION_WEIGHT = 0.4

    private fun weighted(vararg parts: Pair<Double, Double>): Int =
        (parts.sumOf { (value, weight) -> value * weight } / parts.sumOf { it.second }).toScore()

    private fun Double.toScore(): Int = (this * MAX_SCORE).toInt().coerceIn(0, MAX_SCORE)
}
