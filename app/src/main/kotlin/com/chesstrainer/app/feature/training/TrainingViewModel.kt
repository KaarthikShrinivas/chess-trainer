package com.chesstrainer.app.feature.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.data.TutorQueue
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.lessons.Lesson
import com.chesstrainer.tutor.TrainingBuilder
import com.chesstrainer.tutor.TutorBuilder
import com.chesstrainer.tutor.TutorMoment
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the training screen shows while the lesson is put together. */
sealed interface TrainingUiState {
    data object Loading : TrainingUiState

    data class Ready(val lesson: Lesson) : TrainingUiState

    data class Failed(val message: String) : TrainingUiState
}

/**
 * Builds the in-depth training lesson for one tutor moment: the moment from this game, plus moments
 * with the same idea from the player's other recent games. Uses only saved engine lines: no search.
 */
class TrainingViewModel(
    private val gameId: String,
    private val momentIndex: Int,
    private val store: GameStore,
    private val reviews: SavedReviews,
    private val queue: TutorQueue,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow<TrainingUiState>(TrainingUiState.Loading)
    val state: StateFlow<TrainingUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = runCatchingCancellable { withContext(io) { buildLesson() } }
                .getOrElse { TrainingUiState.Failed(it.userMessage) }
        }
    }

    private fun buildLesson(): TrainingUiState {
        val moment = momentsOf(gameId).getOrNull(momentIndex)
            ?: return TrainingUiState.Failed("This moment could not be found. Open the tutor again.")
        val others = store.list()
            .asSequence()
            .filter { it.id != gameId && it.hasTutor }
            .take(GAMES_SEARCHED)
            .flatMap { momentsOf(it.id) }
            .toList()
        return TrainingUiState.Ready(TrainingBuilder.build("training-$gameId-$momentIndex", moment, others))
    }

    /** The tutor moments of a saved game, rebuilt from its saved engine lines; empty when anything is missing. */
    private fun momentsOf(id: String): List<TutorMoment> {
        val stored = store.load(id) ?: return emptyList()
        val game = reviews.gameOf(stored) ?: return emptyList()
        val review = reviews.savedReview(id, game) ?: return emptyList()
        val session = queue.saved(id) ?: return emptyList()
        return TutorBuilder.build(game, review, session.moments)
    }

    companion object {
        /** Recent games searched for drills; each is a few small files and no engine work. */
        const val GAMES_SEARCHED = 30

        fun factory(
            gameId: String,
            momentIndex: Int,
            store: GameStore,
            reviews: SavedReviews,
            queue: TutorQueue,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { TrainingViewModel(gameId, momentIndex, store, reviews, queue) }
        }
    }
}
