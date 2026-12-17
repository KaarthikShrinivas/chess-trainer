package com.chesstrainer.app.feature.game

import kotlin.test.Test
import kotlin.test.assertEquals

class MoveTableTest {

    @Test
    fun groupsMovesIntoNumberedRows() {
        val rows = moveRows(listOf("e4", "e5", "Nf3"))
        assertEquals(listOf(MoveRow(1, "e4", "e5"), MoveRow(2, "Nf3", null)), rows)
        assertEquals(3, rows[1].whitePly)
        assertEquals(2, rows[0].blackPly)
        assertEquals(emptyList(), moveRows(emptyList()))
    }

    @Test
    fun findsRowForPly() {
        assertEquals(0, rowIndexOfPly(0))
        assertEquals(0, rowIndexOfPly(2))
        assertEquals(1, rowIndexOfPly(3))
    }
}
