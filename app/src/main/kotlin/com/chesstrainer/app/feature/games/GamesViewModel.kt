package com.chesstrainer.app.feature.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.gamestore.StoredGame
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Saved games, newest first; null while loading. */
class GamesViewModel(
    private val store: GameStore,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _games = MutableStateFlow<List<StoredGame>?>(null)
    val games: StateFlow<List<StoredGame>?> = _games.asStateFlow()

    val capacity: Int get() = store.capacity

    /** Reloads the list, e.g. when returning from a review that saved its analysis. */
    fun refresh() {
        viewModelScope.launch { _games.value = withContext(io) { store.list() } }
    }

    /** Deletes a saved game and its review, then reloads the list. */
    fun delete(id: String) {
        viewModelScope.launch {
            _games.value = withContext(io) {
                store.delete(id)
                store.list()
            }
        }
    }

    companion object {
        fun factory(store: GameStore): ViewModelProvider.Factory =
            viewModelFactory { initializer { GamesViewModel(store) } }
    }
}
