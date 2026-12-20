package com.chesstrainer.app.data

import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.review.GameAnalyzer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where one game's background review stands. */
sealed interface ReviewJob {
    /** Waiting for an earlier game's review to finish. */
    data object Waiting : ReviewJob

    /** The engine is on position [done] of [total]. */
    data class Running(val done: Int, val total: Int) : ReviewJob

    /** Analysed and saved next to the game. */
    data object Done : ReviewJob

    data class Failed(val message: String) : ReviewJob
}

/**
 * Reviews saved games in the background, one at a time, independent of any screen: the player
 * can leave the review screen and come back later. Jobs live as long as the app process.
 *
 * Progress is saved after each position and unfinished jobs are listed in [journal], so
 * [resumeUnfinished] continues them after Android closes the app.
 *
 * @param scope a process-wide scope; the queue's worker runs in it.
 */
class ReviewQueue(
    private val store: GameStore,
    private val reviews: SavedReviews,
    private val analyzer: GameAnalyzer,
    scope: CoroutineScope,
    private val journal: JobJournal? = null,
) {
    private val _jobs = MutableStateFlow<Map<String, ReviewJob>>(emptyMap())

    /** Jobs by game id. Games never queued (or reviewed before this run) are absent. */
    val jobs: StateFlow<Map<String, ReviewJob>> = _jobs.asStateFlow()

    private val pending = Channel<String>(Channel.UNLIMITED)

    init {
        scope.launch { for (gameId in pending) run(gameId) }
    }

    /**
     * Queues [gameId] unless it is already queued, running or reviewed. A failed job is queued
     * again. Safe to call from any thread.
     */
    fun request(gameId: String) {
        var added = false
        _jobs.update { jobs ->
            when (jobs[gameId]) {
                ReviewJob.Waiting, is ReviewJob.Running, ReviewJob.Done -> jobs
                is ReviewJob.Failed, null -> jobs.plus(gameId to ReviewJob.Waiting).also { added = true }
            }
        }
        if (added) {
            journal?.add(gameId)
            pending.trySend(gameId)
        }
    }

    /** Queues the jobs that were unfinished when the app last closed. Blocks on disk IO. */
    fun resumeUnfinished() = journal?.entries().orEmpty().forEach(::request)

    private suspend fun run(gameId: String) {
        val outcome = runCatchingCancellable { analyse(gameId) }
        setJob(gameId, outcome.fold(onSuccess = { it }, onFailure = { ReviewJob.Failed(it.userMessage) }))
        journal?.remove(gameId)
    }

    private suspend fun analyse(gameId: String): ReviewJob {
        val stored = store.load(gameId) ?: return ReviewJob.Failed("This game is no longer saved.")
        val game = reviews.gameOf(stored) ?: return ReviewJob.Failed("This game could not be read.")
        if (reviews.savedReview(gameId, game) != null) return ReviewJob.Done
        setJob(gameId, ReviewJob.Running(0, game.ply + 1))
        reviews.analyse(gameId, game, analyzer, resumable = true) { done, total ->
            setJob(
                gameId,
                ReviewJob.Running(done, total),
            )
        }
        return ReviewJob.Done
    }

    private fun setJob(gameId: String, job: ReviewJob) = _jobs.update { it + (gameId to job) }
}
