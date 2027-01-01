package com.chesstrainer.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.feature.bots.BotRecord
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.gamestore.GameStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What Home shows. [record] is null until the user has played a bot. */
data class HomeUiState(val story: HomeStory, val record: BotRecord?)

/** Reads the saved games for Home; the state is null while loading. */
class HomeViewModel(
    private val store: GameStore,
    private val storyteller: HomeStoryteller,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow<HomeUiState?>(null)
    val state: StateFlow<HomeUiState?> = _state.asStateFlow()

    /** Called each time Home shows, so a finished, imported or studied game appears at once. */
    fun refresh() {
        viewModelScope.launch {
            _state.value = withContext(io) {
                val games = runCatchingCancellable { store.list() }.getOrDefault(emptyList())
                // An unreadable game must not keep the user from the Play button.
                val story = runCatchingCancellable { storyteller.tell(games) }.getOrDefault(HomeStory.Welcome)
                HomeUiState(story, BotRecord.latest(games))
            }
        }
    }

    companion object {
        fun factory(store: GameStore, storyteller: HomeStoryteller): ViewModelProvider.Factory =
            viewModelFactory { initializer { HomeViewModel(store, storyteller) } }
    }
}
