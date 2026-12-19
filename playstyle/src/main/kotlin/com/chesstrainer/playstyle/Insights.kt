package com.chesstrainer.playstyle

import kotlin.math.roundToInt

/** Plain-language strengths, weaknesses and training tips drawn from the metrics. */
internal data class Insights(val strengths: List<String>, val weaknesses: List<String>, val tips: List<String>) {

    companion object {
        private const val STRONG = 65
        private const val WEAK = 40
        private const val MIN_OPENING_GAMES = 3
        private const val GOOD_OPENING_PERCENT = 60
        private const val BAD_OPENING_PERCENT = 35
        private const val MIN_ERRORS_FOR_PHASE = 5
        private const val NOTABLE_QUICK_LOSS_SHARE = 0.3

        fun of(metrics: StyleMetrics, traits: List<TraitScore>): Insights {
            val strong = traits.filter { (it.score ?: 0) >= STRONG }.map { it.kind }
            val weak = traits.filter { it.score != null && it.score <= WEAK }.map { it.kind }
            return Insights(
                strengths = strong.map(::strengthText) + bestOpening(metrics),
                weaknesses = weak.map(::weaknessText) + errorPhase(metrics) + quickLosses(metrics) + worstOpening(
                    metrics,
                ),
                tips = weak.map(::tipText).ifEmpty { listOf(GENERAL_TIP) },
            )
        }

        private fun strengthText(kind: TraitKind): String = when (kind) {
            TraitKind.AGGRESSION -> "You play actively: many checks, captures and attacks on the king."
            TraitKind.TACTICS -> "Your middlegame calculation is accurate, and you find great moves."
            TraitKind.SOLIDITY -> "You rarely blunder and are hard to beat quickly."
            TraitKind.ENDGAME -> "You convert endgames well."
            TraitKind.OPENING -> "You come out of the opening with accurate play."
        }

        private fun weaknessText(kind: TraitKind): String = when (kind) {
            TraitKind.AGGRESSION -> "Your play is passive: few checks, captures or attacks."
            TraitKind.TACTICS -> "Middlegame accuracy is low; tactics slip past you."
            TraitKind.SOLIDITY -> "Blunders and quick losses cost you many games."
            TraitKind.ENDGAME -> "Endgames are a weak spot: good positions don't always become wins."
            TraitKind.OPENING -> "You lose ground early, in the opening."
        }

        private fun tipText(kind: TraitKind): String = when (kind) {
            TraitKind.AGGRESSION -> "Look for checks, captures and threats every move, and play against a bot with the Attacker style."
            TraitKind.TACTICS -> "Solve a few tactics puzzles daily and review your games' Mistake and Blunder moves."
            TraitKind.SOLIDITY -> "Before each move, ask what your opponent's last move threatens."
            TraitKind.ENDGAME -> "Practise basic endgames (king and pawn, rook endgames) against a bot from equal positions."
            TraitKind.OPENING -> "Pick one opening for White and one defence for Black, and learn their first 6 to 8 moves."
        }

        private const val GENERAL_TIP = "Keep reviewing your games: the biggest gains come from fixing your own repeated mistakes."

        private fun bestOpening(m: StyleMetrics): List<String> =
            (m.openingsAsWhite + m.openingsAsBlack).filter { it.games >= MIN_OPENING_GAMES }
                .maxByOrNull { it.scorePercent }
                ?.takeIf { it.scorePercent >= GOOD_OPENING_PERCENT }
                ?.let { listOf("Your best opening is the ${it.name}: ${it.scorePercent}% score in ${it.games} games.") }
                .orEmpty()

        private fun worstOpening(m: StyleMetrics): List<String> =
            (m.openingsAsWhite + m.openingsAsBlack).filter { it.games >= MIN_OPENING_GAMES }
                .minByOrNull { it.scorePercent }
                ?.takeIf { it.scorePercent <= BAD_OPENING_PERCENT }
                ?.let { listOf("The ${it.name} is going badly: ${it.scorePercent}% score in ${it.games} games.") }
                .orEmpty()

        private fun errorPhase(m: StyleMetrics): List<String> {
            val total = m.errorsByPhase.values.sum()
            if (total < MIN_ERRORS_FOR_PHASE) return emptyList()
            val (phase, count) = m.errorsByPhase.maxBy { it.value }
            val percent = (count * 100.0 / total).roundToInt()
            return listOf("Most of your mistakes ($percent%) happen in the ${phase.label.lowercase()}.")
        }

        private fun quickLosses(m: StyleMetrics): List<String> {
            if (m.losses == 0 || m.quickLossShare < NOTABLE_QUICK_LOSS_SHARE) return emptyList()
            val percent = (m.quickLossShare * 100).roundToInt()
            return listOf("$percent% of your losses end within ${StyleMetrics.QUICK_LOSS_MOVES} moves.")
        }
    }
}
