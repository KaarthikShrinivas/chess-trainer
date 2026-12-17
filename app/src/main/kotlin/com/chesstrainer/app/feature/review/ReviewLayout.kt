package com.chesstrainer.app.feature.review

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

/** Width of the evaluation bar beside the board. */
val EVAL_BAR_WIDTH = 24.dp

/** Gap between the bar and the board, and between the board and the screen edges. */
val REVIEW_GAP = 4.dp

/** Smallest board that still shows pieces clearly. */
private val MIN_BOARD = 120.dp

/** In portrait the board takes at most this share of the height, so the verdict stays visible. */
private const val PORTRAIT_MAX_HEIGHT_SHARE = 0.62f

/** In landscape the board column takes at most this share of the width; the panel gets the rest. */
private const val LANDSCAPE_MAX_WIDTH_SHARE = 0.55f

/**
 * Board size for the review screen on a [width] x [height] area. The board, eval bar and gaps
 * always fit inside the area, on any phone, tablet, orientation or display size.
 */
fun reviewBoardSize(width: Dp, height: Dp): Dp {
    val chrome = EVAL_BAR_WIDTH + REVIEW_GAP * 3 // edge, bar, gap, board, edge
    val fit = if (width > height) {
        min(height - REVIEW_GAP * 2, width * LANDSCAPE_MAX_WIDTH_SHARE - chrome)
    } else {
        min(width - chrome, height * PORTRAIT_MAX_HEIGHT_SHARE)
    }
    return fit.coerceAtLeast(MIN_BOARD)
}
