package com.chesstrainer.app.ui.components

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardSizingTest {

    private val chrome = 6.dp

    /** Screen areas from a small phone to a tablet, both orientations. */
    private val screens = listOf(
        320.dp to 480.dp,
        360.dp to 640.dp,
        393.dp to 780.dp,
        800.dp to 1200.dp,
    ).flatMap { (width, height) -> listOf(width to height, height to width) }

    @Test
    fun boardAndWhatIsUnderItAlwaysFitTheScreen() {
        screens.forEach { (width, height) ->
            val board = panelBoardSize(width, height, chrome)
            assertTrue(board <= width, "board $board wider than $width")
            assertTrue(board + chrome <= height, "board $board taller than $height")
        }
    }

    @Test
    fun boardRunsFromEdgeToEdgeOnAPhone() = assertEquals(393.dp, panelBoardSize(393.dp, 780.dp, chrome))

    @Test
    fun portraitBoardLeavesRoomBelowInAShortWindow() {
        assertTrue(panelBoardSize(412.dp, 600.dp) <= 600.dp * 0.62f)
    }
}
