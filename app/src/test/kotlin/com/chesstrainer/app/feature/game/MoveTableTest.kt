package com.chesstrainer.app.feature.game

import kotlin.test.Test
import kotlin.test.assertEquals

class MoveTableTest {

    @Test
    fun groupsMovesIntoNumberedRows() {
        val rows = moveRows(listOf("e4", "e5", "Nf3"))
        assertEquals(listOf(MoveRow(1, "e4", "e5", whitePly = 1), MoveRow(2, "Nf3", null, whitePly = 3)), rows)
        assertEquals(3, rows[1].whitePly)
        assertEquals(2, rows[0].blackPly)
        assertEquals(emptyList(), moveRows(emptyList()))
    }

    @Test
    fun gamesFromAPositionKeepTheirMoveNumbersAndColours() {
        val numbering = MoveNumbering(firstMoveNumber = 20, blackMovesFirst = true)
        val rows = moveRows(listOf("Kd7", "Rb1", "Kc6"), numbering)
        assertEquals(listOf(MoveRow(20, null, "Kd7", whitePly = 0), MoveRow(21, "Rb1", "Kc6", whitePly = 2)), rows)
        assertEquals("20...", numbering.prefix(1))
        assertEquals("21.", numbering.prefix(2))
        assertEquals(1, rowIndexOfPly(3, numbering))
        assertEquals(0, rowIndexOfPly(1, numbering))
    }

    @Test
    fun findsRowForPly() {
        assertEquals(0, rowIndexOfPly(0))
        assertEquals(0, rowIndexOfPly(2))
        assertEquals(1, rowIndexOfPly(3))
    }
}
