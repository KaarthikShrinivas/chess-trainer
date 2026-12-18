package com.chesstrainer.app.data

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.notation.Pgn
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.review.GameAnalyzer
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.OpeningBook
import com.chesstrainer.review.PositionEval
import com.chesstrainer.review.ReviewBuilder
import com.chesstrainer.review.ReviewCodec

/**
 * Saved games with their engine reviews: reads a game, reuses a saved review, or analyses the game
 * once and saves the result. Shared by the review and play style screens. Blocking disk work and
 * engine calls: use off the main thread.
 */
class SavedReviews(private val store: GameStore, private val openingBook: () -> OpeningBook) {

    /** The moves of a saved game; null when its PGN can't be read. */
    fun gameOf(stored: StoredGame): Game? = Pgn.parse(stored.pgn).games.firstOrNull()?.toGame()

    /** The review saved for [gameId], or null when there is none (or it doesn't match [game]). */
    fun savedReview(gameId: String, game: Game): GameReview? =
        savedEvals(gameId, game)?.let { ReviewBuilder.build(game, it, openingBook()) }

    /** Analyses [game] with [analyzer], saves the evaluations, and returns the review. */
    suspend fun analyse(
        gameId: String,
        game: Game,
        analyzer: GameAnalyzer,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): GameReview {
        val evals = analyzer.evaluate(game, onProgress)
        store.saveReview(gameId, ReviewCodec.encode(evals))
        return ReviewBuilder.build(game, evals, openingBook())
    }

    private fun savedEvals(gameId: String, game: Game): List<PositionEval>? =
        store.loadReview(gameId)?.let { ReviewCodec.decode(it, game.ply + 1) }
}
