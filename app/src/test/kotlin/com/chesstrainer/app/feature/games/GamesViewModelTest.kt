package com.chesstrainer.app.feature.games

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.notation.Pgn
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.GameStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException
import java.nio.file.Files
import java.time.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class GamesViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private var now = 1_000L
    private val store = GameStore(Files.createTempDirectory("games").toFile()) { now++ }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun saveGames(count: Int) = repeat(count) {
        store.save(Game.new(), GameInfo("You", "Bot $it", Color.WHITE), "Abandoned")
    }

    @Test
    fun exportsOnlyTheNewestFiftyGames() = runTest(dispatcher) {
        saveGames(53)
        val viewModel = GamesViewModel(store, dispatcher)
        var written = ""

        viewModel.exportPgn { written = it }
        advanceUntilIdle()

        assertEquals(ExportStatus.Done(50), viewModel.export.value)
        assertEquals((52 downTo 3).map { "Bot $it" }, Pgn.parse(written).games.map { it.tags["Black"] })
    }

    @Test
    fun aFailedWriteIsReportedAndCanBeRetried() = runTest(dispatcher) {
        saveGames(1)
        val viewModel = GamesViewModel(store, dispatcher)

        viewModel.exportPgn { throw IOException("Disk full") }
        advanceUntilIdle()
        assertEquals(ExportStatus.Failed("Export failed: Disk full"), viewModel.export.value)

        viewModel.exportPgn { }
        advanceUntilIdle()
        assertEquals(ExportStatus.Done(1), viewModel.export.value)
    }

    @Test
    fun labelNamesHowManyGamesAreExported() {
        assertEquals("Export last 50 games as PGN", exportLabel(80))
        assertEquals("Export last 12 games as PGN", exportLabel(12))
        assertEquals("Export last 1 game as PGN", exportLabel(1))
        assertEquals("chess-trainer-games-2027-01-01.pgn", exportFileName(LocalDate.of(2027, 1, 1)))
    }
}
