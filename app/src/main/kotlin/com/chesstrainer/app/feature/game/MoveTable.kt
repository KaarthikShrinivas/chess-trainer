package com.chesstrainer.app.feature.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.ui.board.MoveMarkIcon

/**
 * One numbered row of the move table. [white] is null only in the first row of a game where Black
 * moved first. [whitePly] is the ply of White's move (0 when there is none); Black's is the next ply.
 */
data class MoveRow(val number: Int, val white: String?, val black: String?, val whitePly: Int) {
    val blackPly: Int get() = whitePly + 1
}

/** A small round mark shown after a move, e.g. the review verdict "??" in red. */
data class MoveTag(val symbol: String, val color: Color)

/** Groups SAN moves into numbered rows: ["e4", "e5", "Nf3"] -> 1. e4 e5, 2. Nf3. */
fun moveRows(moves: List<String>, numbering: MoveNumbering = MoveNumbering.STANDARD): List<MoveRow> {
    // With Black first, a blank White cell (ply 0) keeps every row aligned.
    val padded: List<String?> = if (numbering.blackMovesFirst) listOf(null) + moves else moves
    val firstPly = if (numbering.blackMovesFirst) 0 else 1
    return padded.chunked(2).mapIndexed { index, pair ->
        MoveRow(numbering.firstMoveNumber + index, pair[0], pair.getOrNull(1), whitePly = firstPly + index * 2)
    }
}

/** Row that holds [ply], for scrolling; 0 (start position) maps to the first row. */
fun rowIndexOfPly(ply: Int, numbering: MoveNumbering = MoveNumbering.STANDARD): Int =
    if (ply <= 0) 0 else numbering.moveNumber(ply) - numbering.firstMoveNumber

/**
 * Vertical move list: number, White, Black per row, scrolling to the move on screen.
 * Tapping a move shows the position after it.
 */
@Composable
fun MoveTable(
    moves: List<String>,
    shownPly: Int,
    onGoToPly: (Int) -> Unit,
    modifier: Modifier = Modifier,
    numbering: MoveNumbering = MoveNumbering.STANDARD,
) {
    val rows = moveRows(moves, numbering)
    val listState = rememberLazyListState()
    LaunchedEffect(shownPly, rows.size) {
        if (rows.isNotEmpty()) listState.animateScrollToItem(rowIndexOfPly(shownPly, numbering))
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
    ) {
        items(rows, key = { it.number }) { row ->
            MoveTableRow(row, shownPly, onGoToPly)
        }
    }
}

@Composable
private fun MoveTableRow(row: MoveRow, shownPly: Int, onGoToPly: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.edge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${row.number}.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(40.dp),
        )
        Box(Modifier.weight(1f)) {
            val white = row.white
            if (white != null) {
                MoveCell(white, row.whitePly, shownPly, onGoToPly, tag = null)
            } else {
                Text(
                    "...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.s),
                )
            }
        }
        Box(Modifier.weight(1f)) {
            row.black?.let { MoveCell(it, row.blackPly, shownPly, onGoToPly, tag = null) }
        }
    }
}

/**
 * Moves on one scrolling line ("1. e4 e5 2. Nf3 ..."), each with an optional mark, kept
 * scrolled so the move on screen is visible. Height follows the font size, so it fits any screen.
 */
@Composable
fun MoveStrip(
    moves: List<String>,
    shownPly: Int,
    onGoToPly: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tagOf: (ply: Int) -> MoveTag? = { null },
    numbering: MoveNumbering = MoveNumbering.STANDARD,
) {
    val first = (shownPly - STRIP_LEAD_IN).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = first)
    LaunchedEffect(first, moves.size) {
        if (moves.isNotEmpty()) listState.animateScrollToItem(first)
    }
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth().heightIn(min = STRIP_HEIGHT),
        contentPadding = PaddingValues(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(moves) { index, san ->
            val ply = index + 1
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (ply == 1 || numbering.isWhiteMove(ply)) {
                    Text(
                        numbering.prefix(ply),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = Spacing.s),
                    )
                }
                MoveCell(san, ply, shownPly, onGoToPly, tagOf(ply))
            }
        }
    }
}

private val STRIP_HEIGHT = 48.dp

/** Moves kept visible before the current one when the strip scrolls. */
private const val STRIP_LEAD_IN = 2

@Composable
private fun MoveCell(
    san: String,
    ply: Int,
    shownPly: Int,
    onGoToPly: (Int) -> Unit,
    tag: MoveTag?,
    modifier: Modifier = Modifier,
) {
    val isShown = ply == shownPly
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = san,
            color = if (isShown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isShown) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier
                .clickable { onGoToPly(ply) }
                .padding(horizontal = Spacing.s, vertical = MOVE_PADDING),
        )
        tag?.let { MoveMarkIcon(it.symbol, it.color, size = TAG_SIZE) }
    }
}

/** Above and below a move, so it is easy to tap. */
private val MOVE_PADDING = 10.dp

private val TAG_SIZE = 14.dp
