package com.chesstrainer.app.feature.style

import androidx.compose.foundation.layout.size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.core.game.Game
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.playstyle.GameSample
import com.chesstrainer.playstyle.PlayStyleAnalyzer
import com.chesstrainer.playstyle.PlayStyleReport
import com.chesstrainer.review.GameAnalyzer
import com.chesstrainer.review.OpeningBook
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Batch analysis progress: game [game] of [games], [positionsDone] of [positions] in that game. */
data class BatchProgress(val game: Int, val games: Int, val positionsDone: Int, val positions: Int)

sealed interface PlayStyleUiState {
    data object Loading : PlayStyleUiState

    /** Not enough games with a known side to build a profile. */
    data class NotEnoughGames(val have: Int, val need: Int) : PlayStyleUiState

    data class Ready(
        val report: PlayStyleReport,
        /** Games without an engine review; analysing them adds accuracy-based traits. */
        val unreviewed: Int,
        val batch: BatchProgress? = null,
        val batchError: String? = null,
    ) : PlayStyleUiState

    data class Failed(val message: String) : PlayStyleUiState
}

/**
 * Builds the play style profile from saved games where the user's side is known.
 * Can analyse the games that have no review yet, one at a time, with quicker engine settings.
 */
class PlayStyleViewModel(
    private val store: GameStore,
    private val reviews: SavedReviews,
    private val quickAnalyzer: GameAnalyzer,
    private val openingBook: () -> OpeningBook,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow<PlayStyleUiState>(PlayStyleUiState.Loading)
    val state: StateFlow<PlayStyleUiState> = _state.asStateFlow()

    private var batchJob: Job? = null

    /** A saved game with its side known, parsed once per load. */
    private data class UserGame(val stored: StoredGame, val game: Game, val sample: GameSample)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { _state.value = buildState() }
    }

    /** Analyses every unreviewed game in turn, then rebuilds the profile. Cancel with [stopAnalysis]. */
    fun analyseUnreviewed() {
        if (batchJob?.isActive == true) return
        batchJob = viewModelScope.launch {
            val error = runCatchingCancellable { runBatch() }.exceptionOrNull()?.userMessage
            _state.value = buildState(batchError = error)
        }
    }

    fun stopAnalysis() {
        batchJob?.cancel()
        batchJob = null
        refresh()
    }

    private suspend fun runBatch() {
        val pending = withContext(io) { userGames() }.filter { it.sample.review == null }
        pending.forEachIndexed { index, item ->
            showBatch(BatchProgress(index + 1, pending.size, 0, item.game.ply + 1))
            withContext(io) {
                reviews.analyseQuick(item.stored.id, item.game, quickAnalyzer) { done, total ->
                    showBatch(BatchProgress(index + 1, pending.size, done, total))
                }
            }
        }
    }

    private fun showBatch(progress: BatchProgress) {
        _state.update { if (it is PlayStyleUiState.Ready) it.copy(batch = progress, batchError = null) else it }
    }

    private suspend fun buildState(batchError: String? = null): PlayStyleUiState = runCatchingCancellable {
        withContext(io) {
            val games = userGames()
            val report = PlayStyleAnalyzer.analyze(games.map { it.sample }, openingBook())
            if (report == null) {
                PlayStyleUiState.NotEnoughGames(games.size, PlayStyleAnalyzer.MIN_GAMES)
            } else {
                PlayStyleUiState.Ready(
                    report,
                    unreviewed = games.count { it.sample.review == null },
                    batchError = batchError,
                )
            }
        }
    }.getOrElse { PlayStyleUiState.Failed(it.userMessage) }

    /** Saved games where the user's side is known; unreadable games are skipped. */
    private fun userGames(): List<UserGame> = store.list().mapNotNull { stored ->
        val color = stored.info.userColor ?: return@mapNotNull null
        val game = reviews.gameOf(stored) ?: return@mapNotNull null
        UserGame(stored, game, GameSample(game, color, reviews.reviewForStyle(stored.id, game)))
    }

    companion object {
        fun factory(
            store: GameStore,
            reviews: SavedReviews,
            quickAnalyzer: GameAnalyzer,
            openingBook: () -> OpeningBook,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { PlayStyleViewModel(store, reviews, quickAnalyzer, openingBook) }
        }
    }
}
