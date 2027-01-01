package com.chesstrainer.ui.board

import com.chesstrainer.core.model.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardWindowTest {
    private fun squares(vararg names: String) = names.map { Square.parse(it)!! }

    @Test
    fun staysOnTheBoardWhenTheFocusIsInACorner() {
        assertEquals(BoardWindow(0, 4, 5, 4), BoardWindow.around(squares("a8"), 5, 4))
        assertEquals(BoardWindow(3, 0, 5, 4), BoardWindow.around(squares("h1"), 5, 4))
    }

    @Test
    fun growsToHoldADistantFocus() {
        val focus = squares("a1", "h8")
        assertEquals(BoardWindow.FULL, BoardWindow.around(focus, 5, 4))
    }

    @Test
    fun holdsEverySquareOfTheFocus() {
        Square.ALL.forEach { from ->
            Square.ALL.forEach { to ->
                val window = BoardWindow.around(listOf(from, to), 4, 4)
                assertTrue(from in window && to in window, "$from $to not in $window")
            }
        }
    }

    @Test
    fun showsTheWholeBoardWithoutAFocus() {
        assertEquals(BoardWindow.FULL, BoardWindow.around(emptyList(), 5, 4))
    }
}
