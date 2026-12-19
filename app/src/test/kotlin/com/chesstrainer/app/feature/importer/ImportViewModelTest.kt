package com.chesstrainer.app.feature.importer

import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.gamestore.ImportOutcome
import com.chesstrainer.importer.ChessComClient
import com.chesstrainer.importer.HttpFetcher
import com.chesstrainer.importer.HttpResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ImportViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val store = GameStore(Files.createTempDirectory("import").toFile())
    private val memory = object : UsernameMemory {
        override var username = "saved"
    }
    private val offline = ChessComClient(HttpFetcher { HttpResponse(404, "") })

    private val pgn = """
        [White "Me"]
        [Black "Bot"]
        [Result "0-1"]

        1. f3 e5 2. g4 Qh4# 0-1
    """.trimIndent()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = ImportViewModel(store, offline, memory, io = dispatcher)

    @Test
    fun startsWithRememberedUsername() {
        assertEquals("saved", viewModel().state.value.username)
    }

    @Test
    fun importsPgnAndRemembersName(): Unit = runTest(dispatcher) {
        val vm = viewModel()
        vm.onUsernameChange("me")
        vm.importPgn { pgn }
        advanceUntilIdle()
        val status = assertIs<ImportStatus.Done>(vm.state.value.status)
        assertEquals(1, status.added)
        assertEquals("me", memory.username)
        assertEquals(Color.WHITE, store.list().single().info.userColor)
    }

    @Test
    fun showsFriendlyErrors(): Unit = runTest(dispatcher) {
        val vm = viewModel()
        vm.onUsernameChange("nobody")
        vm.importFromChessCom()
        advanceUntilIdle()
        assertTrue(assertIs<ImportStatus.Failed>(vm.state.value.status).message.contains("No chess.com player"))

        vm.importPgn { "not a pgn" }
        advanceUntilIdle()
        assertIs<ImportStatus.Failed>(vm.state.value.status)
    }

    @Test
    fun summaryMentionsEverySkippedKind() {
        val done = ImportViewModel.summary(
            ImportOutcome(added = 1, alreadySaved = 2, tooOld = 3),
            skipped = 4,
            capacity = 100,
        )
        assertEquals(
            "Imported 1 game. 2 games already saved. 3 games older than your last 100, so not kept. " +
                "4 games skipped (unreadable or not standard chess).",
            done.summary,
        )
    }
}
