package com.chesstrainer.playstyle

import com.chesstrainer.review.OpeningBook

/** The user's play style: personality, trait scores, the numbers behind them, and advice. */
data class PlayStyleReport(
    val archetype: Archetype,
    val traits: List<TraitScore>,
    val metrics: StyleMetrics,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val tips: List<String>,
)

/** Builds a [PlayStyleReport] from the user's games. Pure: no engine, no IO. */
object PlayStyleAnalyzer {

    /** Fewer games than this: the profile would be guesswork, so none is made. */
    const val MIN_GAMES = 10

    /** Traits closer together than this make the player an all-rounder. */
    private const val ALL_ROUNDER_SPREAD = 12

    /** Returns null when there are fewer than [MIN_GAMES] games. */
    fun analyze(samples: List<GameSample>, book: OpeningBook): PlayStyleReport? {
        if (samples.size < MIN_GAMES) return null
        val metrics = StyleMetrics.of(samples.map { GameFactsExtractor.extract(it, book) })
        val traits = listOf(
            TraitScore(TraitKind.AGGRESSION, TraitScoring.aggression(metrics)),
            TraitScore(TraitKind.TACTICS, TraitScoring.tactics(metrics)),
            TraitScore(TraitKind.SOLIDITY, TraitScoring.solidity(metrics)),
            TraitScore(TraitKind.ENDGAME, TraitScoring.endgame(metrics)),
            TraitScore(TraitKind.OPENING, TraitScoring.opening(metrics)),
        )
        val insights = Insights.of(metrics, traits)
        return PlayStyleReport(
            archetypeOf(traits),
            traits,
            metrics,
            insights.strengths,
            insights.weaknesses,
            insights.tips,
        )
    }

    internal fun archetypeOf(traits: List<TraitScore>): Archetype {
        val scored = traits.mapNotNull { trait -> trait.score?.let { trait.kind to it } }
        val (bestKind, bestScore) = scored.maxByOrNull { it.second } ?: return Archetype.ALL_ROUNDER
        val spread = bestScore - scored.minOf { it.second }
        return if (scored.size > 1 && spread < ALL_ROUNDER_SPREAD) {
            Archetype.ALL_ROUNDER
        } else {
            Archetype.forTrait(
                bestKind,
            )
        }
    }
}
