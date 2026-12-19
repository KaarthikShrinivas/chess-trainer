package com.chesstrainer.app.feature.review

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.panelBoardSize

/** Width of the evaluation bar beside the board. */
val EVAL_BAR_WIDTH = 24.dp

/** Gap between the bar and the board, and between the board and the screen edges. */
val REVIEW_GAP = 4.dp

/**
 * Board size for the review screen on a [width] x [height] area. The board, eval bar and gaps
 * always fit inside the area, on any phone, tablet, orientation or display size.
 */
fun reviewBoardSize(width: Dp, height: Dp): Dp =
    panelBoardSize(width, height, horizontalChrome = EVAL_BAR_WIDTH + REVIEW_GAP * 3, verticalChrome = REVIEW_GAP * 2)
