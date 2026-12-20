package com.chesstrainer.app.data

import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.ExtraFile
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.review.GameReview
import com.chesstrainer.tutor.MomentLines
import com.chesstrainer.tutor.TutorAnalyzer
import com.chesstrainer.tutor.TutorCodec
import com.chesstrainer.tutor.TutorSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where one game's background tutor preparation stands. */
sealed interface TutorJob {
    /** Waiting for an earlier game to finish. */
    data object Waiting : TutorJob

    /** The game is being reviewed first: position [done] of [total]. */
    data class Reviewing(val done: Int, val total: Int) : TutorJob

    /** The coach is studying key moment [done] of [total]. */
    data class Studying(val done: Int, val total: Int) : TutorJob

    /** Prepared and saved next to the game. */
    data object Done : TutorJob

    data class Failed(val message: String) : TutorJob
}

/**
 * Prepares post-game tutor sessions in the background, one game at a time: reviews the game
 * (through [reviewQueue]) if needed, studies its key moments, and saves the engine lines next to
 * the game. The player can leave the tutor and come back later. Progress is saved after each moment
 * and unfinished jobs are listed in [journal], so [resumeUnfinished] continues them after Android
 * closes the app.
 */
class TutorQueue(
    private val store: GameStore,
    private val reviews: SavedReviews,
    private val reviewQueue: ReviewQueue,
    private val analyzer: TutorAnalyzer,
    scope: CoroutineScope,
    private val journal: JobJournal? = null,
) {
    private val _jobs = MutableStateFlow<Map<String, TutorJob>>(emptyMap())

    /** Jobs by game id. Games never queued in this run are absent. */
    val jobs: StateFlow<Map<String, TutorJob>> = _jobs.asStateFlow()

    private val pending = Channel<Pair<String, Color>>(Channel.UNLIMITED)

    init {
        scope.launch { for ((gameId, color) in pending) run(gameId, color) }
    }

    /** The saved session for [gameId], or null when there is none (or it cannot be read). Blocks on disk IO. */
    fun saved(gameId: String): TutorSession? = store.loadTutor(gameId)?.let(TutorCodec::decode)

    /**
     * Queues [gameId], coached from [userColor]'s side, unless it is already queued or running.
     * A finished job is re-run only when it was for the other side. Safe to call from any thread.
     */
    fun request(gameId: String, userColor: Color) {
        var added = false
        _jobs.update { jobs ->
            when (jobs[gameId]) {
                TutorJob.Waiting, is TutorJob.Reviewing, is TutorJob.Studying -> jobs
                else -> jobs.plus(gameId to TutorJob.Waiting).also { added = true }
            }
        }
        if (added) {
            journal?.add(journalEntry(gameId, userColor))
            pending.trySend(gameId to userColor)
        }
    }

    /** Queues the jobs that were unfinished when the app last closed. Blocks on disk IO. */
    fun resumeUnfinished() {
        journal?.entries().orEmpty().forEach { entry ->
            val (gameId, colorName) = entry.split(JOURNAL_SEPARATOR).takeIf { it.size == 2 } ?: return@forEach
            Color.entries.firstOrNull { it.name == colorName }?.let { request(gameId, it) }
        }
    }

    private fun journalEntry(gameId: String, userColor: Color) = "$gameId$JOURNAL_SEPARATOR${userColor.name}"

    private suspend fun run(gameId: String, userColor: Color) {
        val outcome = runCatchingCancellable { prepare(gameId, userColor) }
        setJob(gameId, outcome.fold(onSuccess = { it }, onFailure = { TutorJob.Failed(it.userMessage) }))
        journal?.remove(journalEntry(gameId, userColor))
    }

    private suspend fun prepare(gameId: String, userColor: Color): TutorJob {
        if (saved(gameId)?.userColor == userColor) return TutorJob.Done
        val stored = store.load(gameId) ?: return TutorJob.Failed("This game is no longer saved.")
        val game = reviews.gameOf(stored) ?: return TutorJob.Failed("This game could not be read.")
        val review = reviews.savedReview(gameId, game) ?: awaitReview(gameId, game)
        setJob(gameId, TutorJob.Studying(0, 1))
        val lines = analyzer.searchLines(
            game,
            review,
            userColor,
            resumeFrom = savedProgress(gameId, userColor),
            onCheckpoint = {
                store.saveExtra(
                    gameId,
                    ExtraFile.TUTOR_PROGRESS,
                    TutorCodec.encode(TutorSession(userColor, it)),
                )
            },
            onProgress = { done, total -> setJob(gameId, TutorJob.Studying(done, total)) },
        )
        val saved = store.saveTutor(gameId, TutorCodec.encode(TutorSession(userColor, lines)))
        store.deleteExtra(gameId, ExtraFile.TUTOR_PROGRESS)
        return if (saved) TutorJob.Done else TutorJob.Failed("This game is no longer saved.")
    }

    /** Moments searched before the app was closed, when they were for the same side. */
    private fun savedProgress(gameId: String, userColor: Color): List<MomentLines> =
        store.loadExtra(gameId, ExtraFile.TUTOR_PROGRESS)
            ?.let(TutorCodec::decode)
            ?.takeIf { it.userColor == userColor }
            ?.moments
            .orEmpty()

    /** Hands the game to the review queue and mirrors its progress until the review is saved. */
    private suspend fun awaitReview(gameId: String, game: Game): GameReview {
        reviewQueue.request(gameId)
        val finished = reviewQueue.jobs
            .map { it[gameId] }
            .onEach { job ->
                val running = job as? ReviewJob.Running
                setJob(gameId, TutorJob.Reviewing(running?.done ?: 0, running?.total ?: (game.ply + 1)))
            }
            .first { it is ReviewJob.Done || it is ReviewJob.Failed }
        if (finished is ReviewJob.Failed) error(finished.message)
        return reviews.savedReview(gameId, game) ?: error("The review could not be saved.")
    }

    private fun setJob(gameId: String, job: TutorJob) = _jobs.update { it + (gameId to job) }

    private companion object {
        const val JOURNAL_SEPARATOR = "\t"
    }
}
