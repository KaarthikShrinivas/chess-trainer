package com.chesstrainer.playstyle

import com.chesstrainer.core.model.Color
import com.chesstrainer.review.MoveClass

/** Opening family with how often it was played and the user's score in it (0..100%). */
data class OpeningStat(val name: String, val games: Int, val scorePercent: Int)

/** Totals over many [GameFacts]; every rate is per game or per user move. */
data class StyleMetrics(
    val games: Int,
    val reviewedGames: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val averageLength: Double,
    /** Share of the user's moves that capture or give check. */
    val activeMoveRate: Double,
    val sacrificesPerGame: Double,
    val pawnStormsPerGame: Double,
    /** Share of losses that ended within [QUICK_LOSS_MOVES] moves. */
    val quickLossShare: Double,
    val blundersPerGame: Double?,
    val greatMovesPerGame: Double,
    val phaseAccuracy: Map<GamePhase, Double>,
    val errorsByPhase: Map<GamePhase, Int>,
    val endgameGames: Int,
    /** Average score (0..1) in games that reached an endgame. */
    val endgameScore: Double?,
    val openingsAsWhite: List<OpeningStat>,
    val openingsAsBlack: List<OpeningStat>,
    val favouriteFirstMove: String?,
) {
    companion object {
        const val QUICK_LOSS_MOVES = 25
        private const val TOP_OPENINGS = 3
        private const val PERCENT = 100
        private const val DRAW_SCORE = 0.5

        fun of(facts: List<GameFacts>): StyleMetrics {
            require(facts.isNotEmpty()) { "Need at least one game" }
            val reviewed = facts.filter { it.isReviewed }
            val losses = facts.filter { it.outcome == Outcome.LOSS }
            val endgames = facts.filter { it.reachedEndgame && it.outcome != null }
            val userMoves = facts.sumOf { it.userMoves }.coerceAtLeast(1)
            return StyleMetrics(
                games = facts.size,
                reviewedGames = reviewed.size,
                wins = facts.count { it.outcome == Outcome.WIN },
                draws = facts.count { it.outcome == Outcome.DRAW },
                losses = losses.size,
                averageLength = facts.map { (it.plies + 1) / 2 }.average(),
                activeMoveRate = facts.sumOf { it.captures + it.checks }.toDouble() / userMoves,
                sacrificesPerGame = facts.sumOf { it.sacrifices }.toDouble() / facts.size,
                pawnStormsPerGame = facts.sumOf { it.pawnStorms }.toDouble() / facts.size,
                quickLossShare = share(losses) { (it.plies + 1) / 2 <= QUICK_LOSS_MOVES },
                blundersPerGame = perGame(reviewed) { it.count(MoveClass.BLUNDER) },
                greatMovesPerGame =
                perGame(reviewed) { it.count(MoveClass.GREAT) + it.count(MoveClass.BRILLIANT) } ?: 0.0,
                phaseAccuracy = phaseAccuracy(reviewed),
                errorsByPhase = reviewed.flatMap { it.errorPhases }.groupingBy { it }.eachCount(),
                endgameGames = endgames.size,
                endgameScore = endgames.takeIf { it.isNotEmpty() }?.map { score(it.outcome) }?.average(),
                openingsAsWhite = openings(facts.filter { it.color == Color.WHITE }),
                openingsAsBlack = openings(facts.filter { it.color == Color.BLACK }),
                favouriteFirstMove = facts.mapNotNull { it.firstMove }.groupingBy { it }.eachCount().maxByOrNull {
                    it.value
                }?.key,
            )
        }

        /** Average of [count] over [games]; null when there are no games. */
        private fun perGame(games: List<GameFacts>, count: (GameFacts) -> Int): Double? =
            if (games.isEmpty()) null else games.sumOf(count).toDouble() / games.size

        /** Share (0..1) of [games] matching [test]; 0 when there are none. */
        private fun share(games: List<GameFacts>, test: (GameFacts) -> Boolean): Double =
            if (games.isEmpty()) 0.0 else games.count(test).toDouble() / games.size

        private fun phaseAccuracy(reviewed: List<GameFacts>): Map<GamePhase, Double> =
            GamePhase.entries.mapNotNull { phase ->
                val moves = reviewed.flatMap { it.accuracyByPhase[phase].orEmpty() }
                if (moves.size < TraitScoring.MIN_PHASE_MOVES) null else phase to moves.average()
            }.toMap()

        private fun openings(facts: List<GameFacts>): List<OpeningStat> = facts.filter { it.outcome != null }
            .mapNotNull { fact -> fact.openingFamily?.let { it to fact } }
            .groupBy({ it.first }, { it.second })
            .map { (name, games) ->
                OpeningStat(
                    name,
                    games.size,
                    (games.map { score(it.outcome) }.average() * PERCENT).toInt(),
                )
            }
            .sortedByDescending { it.games }
            .take(TOP_OPENINGS)

        private fun score(outcome: Outcome?): Double = when (outcome) {
            Outcome.WIN -> 1.0
            Outcome.DRAW -> DRAW_SCORE
            Outcome.LOSS, null -> 0.0
        }
    }
}
