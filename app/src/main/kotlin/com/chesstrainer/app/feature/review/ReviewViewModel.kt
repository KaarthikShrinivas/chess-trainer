package com.chesstrainer.app.feature.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.feature.game.HistoryStep
import com.chesstrainer.app.feature.game.HistoryView
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.notation.Pgn
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.review.GameAnalyzer
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.OpeningBook
import com.chesstrainer.review.PositionEval
import com.chesstrainer.review.ReviewBuilder
import com.chesstrainer.review.ReviewCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    ) : ReviewUiState {
        val shownPly: Int get() = history.shownPly(game.ply)
    }
}

/**
 * Loads a saved game and its review. A review saved earlier is reused; otherwise the engine
 * analyses the game once and the result is stored next to the game.
 */
class ReviewViewModel(
    private val gameId: String,
    private val store: GameStore,
    private val analyzer: GameAnalyzer,
    private val openingBook: () -> OpeningBook,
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

    private fun updateReady(change: (ReviewUiState.Ready) -> ReviewUiState.Ready) {
        _state.update { if (it is ReviewUiState.Ready) change(it) else it }
    }

    private fun load() {
        loadJob?.cancel()
        _state.value = ReviewUiState.Loading
        loadJob = viewModelScope.launch {
            _state.value = try {
                buildReady()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ReviewUiState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    private suspend fun buildReady(): ReviewUiState {
        val stored = withContext(io) { store.load(gameId) } ?: return ReviewUiState.Failed("This game is no longer saved.")
        val game = withContext(io) { Pgn.parse(stored.pgn).games.firstOrNull()?.toGame() }
            ?: return ReviewUiState.Failed("This game could not be read.")
        val evals = savedEvals(game) ?: analyse(game)
        val review = withContext(io) { ReviewBuilder.build(game, evals, openingBook()) }
        return ReviewUiState.Ready(stored, game, review, orientation = stored.info.userColor ?: Color.WHITE)
    }

    private suspend fun savedEvals(game: Game): List<PositionEval>? = withContext(io) {
        store.loadReview(gameId)?.let { ReviewCodec.decode(it, game.ply + 1) }
    }

    private suspend fun analyse(game: Game): List<PositionEval> {
        _state.value = ReviewUiState.Analyzing(0, game.ply + 1)
        val evals = withContext(io) {
            analyzer.evaluate(game) { done, total -> _state.value = ReviewUiState.Analyzing(done, total) }
        }
        withContext(io) { store.saveReview(gameId, ReviewCodec.encode(evals)) }
        return evals
    }

    companion object {
        fun factory(
            gameId: String,
            store: GameStore,
            analyzer: GameAnalyzer,
            openingBook: () -> OpeningBook,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ReviewViewModel(gameId, store, analyzer, openingBook) }
        }
    }
}
