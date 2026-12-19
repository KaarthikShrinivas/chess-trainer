package com.chesstrainer.app.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

/** Smallest board that still shows pieces clearly. */
private val MIN_BOARD = 120.dp

/** In portrait the board takes at most this share of the height, so the panel below stays visible. */
private const val PORTRAIT_MAX_HEIGHT_SHARE = 0.62f

/** In landscape the board column takes at most this share of the width; the panel gets the rest. */
private const val LANDSCAPE_MAX_WIDTH_SHARE = 0.55f

/**
 * Board size for a screen with the board above (portrait) or beside (landscape) a panel, on a
 * [width] x [height] area. [horizontalChrome] and [verticalChrome] are the fixed widths and heights
 * next to the board in its row or column (margins, an eval bar). The board and chrome always fit.
 */
fun panelBoardSize(width: Dp, height: Dp, horizontalChrome: Dp, verticalChrome: Dp): Dp {
    val fit = if (width > height) {
        min(height - verticalChrome, width * LANDSCAPE_MAX_WIDTH_SHARE - horizontalChrome)
    } else {
        min(width - horizontalChrome, height * PORTRAIT_MAX_HEIGHT_SHARE)
    }
    return fit.coerceAtLeast(MIN_BOARD)
}
