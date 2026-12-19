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
        scale(m.activeMoveRate, 0.12, 0.35) to 0.6,
        scale(m.sacrificesPerGame, 0.0, 0.5) to 0.2,
        scale(m.pawnStormsPerGame, 0.0, 3.0) to 0.2,
    )

    fun tactics(m: StyleMetrics): Int? {
        if (m.reviewedGames < MIN_REVIEWED_GAMES) return null
        val middlegame = m.phaseAccuracy[GamePhase.MIDDLEGAME] ?: return null
        return weighted(scale(middlegame, 60.0, 95.0) to 0.7, scale(m.greatMovesPerGame, 0.0, 1.0) to 0.3)
    }

    fun solidity(m: StyleMetrics): Int {
        val quickLosses = scale(m.quickLossShare, 0.4, 0.0)
        val blunders =
            m.blundersPerGame?.takeIf { m.reviewedGames >= MIN_REVIEWED_GAMES } ?: return quickLosses.toScore()
        return weighted(scale(blunders, 2.0, 0.0) to 0.6, quickLosses to 0.4)
    }

    fun endgame(m: StyleMetrics): Int? {
        val conversion = m.endgameScore?.takeIf { m.endgameGames >= MIN_ENDGAME_GAMES }?.let { scale(it, 0.0, 1.0) }
        val accuracy = m.phaseAccuracy[GamePhase.ENDGAME]?.let { scale(it, 60.0, 95.0) }
        return when {
            accuracy != null && conversion != null -> weighted(accuracy to 0.6, conversion to 0.4)
            accuracy != null -> accuracy.toScore()
            conversion != null -> conversion.toScore()
            else -> null
        }
    }

    fun opening(m: StyleMetrics): Int? {
        if (m.reviewedGames < MIN_REVIEWED_GAMES) return null
        return m.phaseAccuracy[GamePhase.OPENING]?.let { scale(it, 70.0, 98.0).toScore() }
    }

    /** Maps [value] from [from]..[to] onto 0..1 (either direction), clamped. */
    private fun scale(value: Double, from: Double, to: Double): Double = ((value - from) / (to - from)).coerceIn(
        0.0,
        1.0,
    )

    private fun weighted(vararg parts: Pair<Double, Double>): Int =
        (parts.sumOf { (value, weight) -> value * weight } / parts.sumOf { it.second }).toScore()

    private fun Double.toScore(): Int = (this * 100).toInt().coerceIn(0, 100)
}
