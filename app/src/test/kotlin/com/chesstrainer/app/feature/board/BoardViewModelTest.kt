package com.chesstrainer.app.feature.board

import com.chesstrainer.app.feature.game.HistoryStep
import com.chesstrainer.app.feature.game.HistoryView
import com.chesstrainer.core.game.GameStatus
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BoardViewModelTest {

    private fun sq(name: String) = Square.parse(name)!!

    private fun BoardViewModel.move(from: String, to: String) {
        onSquareTap(sq(from))
        onSquareTap(sq(to))
    }

    @Test
    fun playsMovesByTapping() {
        val vm = BoardViewModel()
        vm.move("e2", "e4")
        assertEquals(listOf("e4"), vm.state.value.game.sanMoves)
        assertEquals("Black to move", vm.state.value.statusText)
    }

    @Test
    fun reportsCheckmateAndBlocksFurtherInput() {
        val vm = BoardViewModel()
        vm.move("f2", "f3")
        vm.move("e7", "e5")
        vm.move("g2", "g4")
        vm.move("d8", "h4")
        assertEquals(GameStatus.CHECKMATE, vm.state.value.game.status)
        assertEquals("Checkmate. Black wins", vm.state.value.statusText)
        vm.onSquareTap(sq("a2"))
        assertNull(vm.state.value.input.selected)
    }

    @Test
    fun undoFlipAndNewGame() {
        val vm = BoardViewModel()
        vm.move("e2", "e4")
        vm.undo()
        assertEquals(0, vm.state.value.game.ply)
        vm.flipBoard()
        assertEquals(Color.BLACK, vm.state.value.orientation)
        vm.move("d2", "d4")
        vm.newGame()
        assertEquals(0, vm.state.value.game.ply)
        assertEquals(Color.BLACK, vm.state.value.orientation)
    }

    @Test
    fun promotionWaitsForChoice() {
        val vm = BoardViewModel()
        listOf(
            "h2" to "h4",
            "g7" to "g5",
            "h4" to "g5",
            "h7" to "h6",
            "g5" to "h6",
            "f8" to "g7",
            "h6" to "g7",
            "e7" to "e6",
        )
            .forEach { (from, to) -> vm.move(from, to) }
        vm.move("g7", "h8")
        assertNotNull(vm.state.value.input.pendingPromotion)
        vm.onPromotionChosen(PieceType.KNIGHT)
        assertEquals("gxh8=N", vm.state.value.game.sanMoves.last())
        assertNull(vm.state.value.input.pendingPromotion)
    }

    @Test
    fun browsingHistoryAndPlayingFromEarlierPositionReplacesLaterMoves() {
        val vm = BoardViewModel()
        vm.move("e2", "e4")
        vm.move("e7", "e5")
        vm.move("g1", "f3")
        vm.onHistoryStep(HistoryStep.BACK)
        vm.onHistoryStep(HistoryStep.BACK)
        assertEquals(1, vm.state.value.shownGame.ply)
        vm.move("c7", "c5") // Sicilian instead of 1...e5
        assertEquals(listOf("e4", "c5"), vm.state.value.game.sanMoves)
        assertEquals(HistoryView.LIVE, vm.state.value.history)
    }
}
