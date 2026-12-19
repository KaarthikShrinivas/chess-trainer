package com.chesstrainer.app.feature.board

import com.chesstrainer.app.feature.games.FinishedGameSaver
import com.chesstrainer.core.model.Square
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BoardSaveTest {

    private val savedTerminations = mutableListOf<String>()
    private val removed = mutableListOf<String>()
    private var failSaves = false
    private val saver = FinishedGameSaver { _, info, termination ->
        assertNull(info.userColor, "Analysis games have no user side")
        if (failSaves) {
            null
        } else {
            savedTerminations += termination
            "game-${savedTerminations.size}"
        }
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun BoardViewModel.move(from: String, to: String) {
        onSquareTap(Square.parse(from)!!)
        onSquareTap(Square.parse(to)!!)
    }

    @Test
    fun emptyBoardCannotBeSaved() = runTest {
        val vm = BoardViewModel(saver) { removed += it }
        assertFalse(vm.state.value.canSave)
        vm.save()
        assertTrue(savedTerminations.isEmpty())
    }

    @Test
    fun savingOffersReviewUntilTheBoardChanges() = runTest {
        val vm = BoardViewModel(saver) { removed += it }
        vm.move("e2", "e4")
        vm.save()
        assertEquals(listOf("Analysis"), savedTerminations)
        assertTrue(vm.state.value.isSavedUpToDate)
        assertFalse(vm.state.value.canSave)
        vm.move("e7", "e5")
        assertTrue(vm.state.value.canSave, "New moves can be saved again")
    }

    @Test
    fun savingAgainReplacesTheEarlierCopy() = runTest {
        val vm = BoardViewModel(saver) { removed += it }
        vm.move("e2", "e4")
        vm.save()
        vm.move("e7", "e5")
        vm.save()
        assertEquals(listOf("game-1"), removed)
        assertEquals("game-2", vm.state.value.saved?.gameId)
    }

    @Test
    fun finishedGamesKeepTheirResultAndFailuresAreShown() = runTest {
        val vm = BoardViewModel(saver) { removed += it }
        vm.move("f2", "f3")
        vm.move("e7", "e5")
        vm.move("g2", "g4")
        vm.move("d8", "h4")
        failSaves = true
        vm.save()
        assertEquals("Could not save the game", vm.state.value.statusText)
        failSaves = false
        vm.save()
        assertEquals(listOf("Checkmate"), savedTerminations)
        assertFalse(vm.state.value.saveFailed)
    }
}
