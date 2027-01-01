package com.chesstrainer.app.feature.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.data.ReviewJob
import com.chesstrainer.app.data.ReviewQueue
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.feature.game.HistoryStep
import com.chesstrainer.app.feature.game.HistoryView
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.review.GameReview
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the review screen shows. */
sealed interface ReviewUiState {
    data object Loading : ReviewUiState

    /** Engine is working; [done] of [total] positions evaluated. */
    data class Analyzing(val done: Int, val total: Int) : ReviewUiState

    data class Failed(val message: String) : ReviewUiState

    data class Ready(
        val stored: StoredGame,
        val game: Game,
        val review: GameReview,
        val history: HistoryView = HistoryView(0),
        val orientation: Color = Color.WHITE,
        /** Draws an arrow for the engine's best move in the position on screen. */
        val showBestNow: Boolean = true,
    ) : ReviewUiState {
        val shownPly: Int get() = history.shownPly(game.ply)
    }
}

/**
 * Loads a saved game and its review. A review saved earlier is reused; otherwise the game is
 * handed to the [ReviewQueue], which keeps analysing even after this screen is closed, and this
 * screen follows its progress.
 */
class ReviewViewModel(
    private val gameId: String,
    private val store: GameStore,
    private val queue: ReviewQueue,
    private val reviews: SavedReviews,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow<ReviewUiState>(ReviewUiState.Loading)
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    fun onHistoryStep(step: HistoryStep) = updateReady { it.copy(history = it.history.step(step, it.game.ply)) }

    fun onGoToPly(ply: Int) = updateReady { it.copy(history = it.history.goTo(ply, it.game.ply)) }

    fun flipBoard() = updateReady { it.copy(orientation = it.orientation.opposite) }

    fun toggleBestNow() = updateReady { it.copy(showBestNow = !it.showBestNow) }

    private fun updateReady(change: (ReviewUiState.Ready) -> ReviewUiState.Ready) {
        _state.update { if (it is ReviewUiState.Ready) change(it) else it }
    }

    private fun load() {
        loadJob?.cancel()
        _state.value = ReviewUiState.Loading
        loadJob = viewModelScope.launch {
            _state.value = runCatchingCancellable { buildReady() }.getOrElse { ReviewUiState.Failed(it.userMessage) }
        }
    }

    private suspend fun buildReady(): ReviewUiState {
        val stored = withContext(io) { store.load(gameId) } ?: return ReviewUiState.Failed(
            "This game is no longer saved.",
        )
        val game = withContext(io) { reviews.gameOf(stored) } ?: return ReviewUiState.Failed(
            "This game could not be read.",
        )
        val review = withContext(io) { reviews.savedReview(gameId, game) }
            ?: awaitBackgroundReview(game.ply + 1)?.let { withContext(io) { reviews.savedReview(gameId, game) } }
            ?: return failedJob()
        return ReviewUiState.Ready(stored, game, review, orientation = stored.info.userColor ?: Color.WHITE)
    }

    /** Queues the review and mirrors its progress; returns Done, or null when the job failed. */
    private suspend fun awaitBackgroundReview(total: Int): ReviewJob.Done? {
        queue.request(gameId)
        val finished = queue.jobs
            .map { it[gameId] }
            .onEach { job -> progressOf(job, total)?.let { _state.value = it } }
            .first { it is ReviewJob.Done || it is ReviewJob.Failed }
        return finished as? ReviewJob.Done
    }

    private fun progressOf(job: ReviewJob?, total: Int): ReviewUiState? = when (job) {
        ReviewJob.Waiting, null -> ReviewUiState.Analyzing(0, total)
        is ReviewJob.Running -> ReviewUiState.Analyzing(job.done, job.total)
        ReviewJob.Done, is ReviewJob.Failed -> null
    }

    private fun failedJob(): ReviewUiState {
        val message = (queue.jobs.value[gameId] as? ReviewJob.Failed)?.message ?: "The review could not be saved."
        return ReviewUiState.Failed(message)
    }

    companion object {
        fun factory(
            gameId: String,
            store: GameStore,
            queue: ReviewQueue,
            reviews: SavedReviews,
        ): ViewModelProvider.Factory =
            viewModelFactory { initializer { ReviewViewModel(gameId, store, queue, reviews) } }
    }
}
