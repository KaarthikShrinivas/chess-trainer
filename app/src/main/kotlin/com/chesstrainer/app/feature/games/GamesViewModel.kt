package com.chesstrainer.app.feature.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.gamestore.toPgnText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Saved games, newest first; null while loading. */
class GamesViewModel(private val store: GameStore, private val io: CoroutineDispatcher = Dispatchers.IO) :
    ViewModel() {

    private val _games = MutableStateFlow<List<StoredGame>?>(null)
    val games: StateFlow<List<StoredGame>?> = _games.asStateFlow()

    private val _export = MutableStateFlow<ExportStatus>(ExportStatus.Idle)
    val export: StateFlow<ExportStatus> = _export.asStateFlow()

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

    /** Exports the newest [EXPORT_LIMIT] games as one PGN text. [write] saves it; it runs on [io]. */
    fun exportPgn(write: (String) -> Unit) {
        if (_export.value == ExportStatus.Working) return
        _export.value = ExportStatus.Working
        viewModelScope.launch {
            _export.value = runCatchingCancellable { withContext(io) { writeNewest(write) } }
                .getOrElse { ExportStatus.Failed("Export failed: ${it.userMessage}") }
        }
    }

    private fun writeNewest(write: (String) -> Unit): ExportStatus.Done {
        val newest = store.list().take(EXPORT_LIMIT)
        write(newest.toPgnText())
        return ExportStatus.Done(newest.size)
    }

    companion object {
        const val EXPORT_LIMIT = 50

        fun factory(store: GameStore): ViewModelProvider.Factory =
            viewModelFactory { initializer { GamesViewModel(store) } }
    }
}
