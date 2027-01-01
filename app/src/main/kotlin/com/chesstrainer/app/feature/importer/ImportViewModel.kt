package com.chesstrainer.app.feature.importer

import androidx.compose.foundation.layout.size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.gamestore.ImportOutcome
import com.chesstrainer.importer.ChessComClient
import com.chesstrainer.importer.ImportException
import com.chesstrainer.importer.PgnImporter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where an import stands. */
sealed interface ImportStatus {
    data object Idle : ImportStatus
    data class Working(val message: String) : ImportStatus
    data class Done(val summary: String, val added: Int) : ImportStatus
    data class Failed(val message: String) : ImportStatus
}

data class ImportUiState(
    /** The user's name: chess.com account, and how their side is found in PGN files. */
    val username: String = "",
    val count: Int = ImportViewModel.DEFAULT_COUNT,
    val status: ImportStatus = ImportStatus.Idle,
) {
    val isWorking: Boolean get() = status is ImportStatus.Working
}

/**
 * Imports games from chess.com or a PGN file into the game store.
 * One import runs at a time; network and disk work run on [io].
 */
class ImportViewModel(
    private val store: GameStore,
    private val chessCom: ChessComClient,
    private val memory: UsernameMemory,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow(ImportUiState(username = memory.username))
    val state: StateFlow<ImportUiState> = _state.asStateFlow()

    fun onUsernameChange(value: String) = _state.update { it.copy(username = value.take(MAX_USERNAME_LENGTH)) }

    fun onCountChange(value: Int) = _state.update { it.copy(count = value) }

    fun importFromChessCom() {
        val name = ChessComClient.usernameFrom(_state.value.username)
        runImport("Contacting chess.com...") {
            val games = chessCom.recentGames(name, _state.value.count) { progress ->
                setStatus(ImportStatus.Working("Found ${progress.games} games in ${progress.months} months..."))
            }
            if (games.isEmpty()) throw ImportException("No standard chess games found for \"$name\".")
            setStatus(ImportStatus.Working("Saving ${games.size} games..."))
            summary(store.saveAll(games), skipped = 0, capacity = store.capacity)
        }
    }

    /** [readText] reads the chosen file; it runs on [io]. */
    fun importPgn(readText: () -> String) {
        runImport("Reading file...") {
            val batch = PgnImporter.read(readText(), _state.value.username)
            if (batch.games.isEmpty()) throw ImportException("No standard chess games found in that file.")
            setStatus(ImportStatus.Working("Saving ${batch.games.size} games..."))
            summary(
                store.saveAll(batch.games),
                skipped = batch.unreadable + batch.notStandard,
                capacity = store.capacity,
            )
        }
    }

    private fun runImport(startMessage: String, work: () -> ImportStatus.Done) {
        if (_state.value.isWorking) return
        normaliseUsername()
        setStatus(ImportStatus.Working(startMessage))
        viewModelScope.launch {
            val result = runCatchingCancellable { withContext(io) { work() } }.getOrElse { e ->
                if (e is ImportException) {
                    ImportStatus.Failed(e.message ?: "Import failed.")
                } else {
                    ImportStatus.Failed(
                        "Import failed: ${e.userMessage}",
                    )
                }
            }
            setStatus(result)
        }
    }

    /** A pasted profile link becomes the bare name, so it also matches the players in PGN files. */
    private fun normaliseUsername() {
        val name = ChessComClient.usernameFrom(_state.value.username)
        _state.update { it.copy(username = name) }
        memory.username = name
    }

    private fun setStatus(status: ImportStatus) = _state.update { it.copy(status = status) }

    companion object {
        const val DEFAULT_COUNT = 50
        val COUNT_CHOICES = listOf(25, 50, 100)
        private const val MAX_USERNAME_LENGTH = 120

        /** "Imported 40 games. 3 were already saved. 2 were skipped." */
        internal fun summary(outcome: ImportOutcome, skipped: Int, capacity: Int): ImportStatus.Done {
            val parts = buildList {
                add("Imported ${plural(outcome.added, "game")}.")
                if (outcome.alreadySaved > 0) add("${plural(outcome.alreadySaved, "game")} already saved.")
                if (outcome.tooOld > 0) {
                    add(
                        "${plural(outcome.tooOld, "game")} older than your last $capacity, so not kept.",
                    )
                }
                if (skipped > 0) add("${plural(skipped, "game")} skipped (unreadable or not standard chess).")
            }
            return ImportStatus.Done(parts.joinToString(" "), outcome.added)
        }

        private fun plural(count: Int, noun: String) = if (count == 1) "1 $noun" else "$count ${noun}s"

        fun factory(store: GameStore, chessCom: ChessComClient, memory: UsernameMemory): ViewModelProvider.Factory =
            viewModelFactory { initializer { ImportViewModel(store, chessCom, memory) } }
    }
}
