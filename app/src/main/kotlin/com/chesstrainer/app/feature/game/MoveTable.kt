package com.chesstrainer.app.feature.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesstrainer.app.ui.theme.AppColors

/** One numbered row of the move table: White's move and, if played, Black's reply. */
data class MoveRow(val number: Int, val white: String, val black: String?) {
    /** Ply reached after White's move in this row; Black's move is the next ply. */
    val whitePly: Int get() = number * 2 - 1
    val blackPly: Int get() = number * 2
}

/** Groups SAN moves into numbered rows: ["e4", "e5", "Nf3"] -> 1. e4 e5, 2. Nf3. */
fun moveRows(moves: List<String>): List<MoveRow> =
    moves.chunked(2).mapIndexed { index, pair -> MoveRow(index + 1, pair[0], pair.getOrNull(1)) }

/** Row that holds [ply], for scrolling; 0 (start position) maps to the first row. */
fun rowIndexOfPly(ply: Int): Int = ((ply - 1) / 2).coerceAtLeast(0)

/**
 * Vertical move list: number, White, Black per row, striped, scrolling to the move on screen.
 * Tapping a move shows the position after it.
 */
@Composable
fun MoveTable(moves: List<String>, shownPly: Int, onGoToPly: (Int) -> Unit, modifier: Modifier = Modifier) {
    val rows = moveRows(moves)
    val listState = rememberLazyListState()
    LaunchedEffect(shownPly, rows.size) {
        if (rows.isNotEmpty()) listState.animateScrollToItem(rowIndexOfPly(shownPly))
    }
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.Surface),
    ) {
        itemsIndexed(rows, key = { _, row -> row.number }) { index, row ->
            MoveTableRow(row, isStriped = index % 2 == 1, shownPly = shownPly, onGoToPly = onGoToPly)
        }
    }
}

@Composable
private fun MoveTableRow(row: MoveRow, isStriped: Boolean, shownPly: Int, onGoToPly: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isStriped) AppColors.SurfaceRaised.copy(alpha = 0.5f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${row.number}.", color = AppColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.width(40.dp))
        MoveCell(row.white, row.whitePly, shownPly, onGoToPly, Modifier.weight(1f))
        Box(Modifier.weight(1f)) {
            row.black?.let { MoveCell(it, row.blackPly, shownPly, onGoToPly) }
        }
    }
}

@Composable
private fun MoveCell(san: String, ply: Int, shownPly: Int, onGoToPly: (Int) -> Unit, modifier: Modifier = Modifier) {
    val isShown = ply == shownPly
    Box(modifier) {
        Text(
            text = san,
            color = if (isShown) AppColors.TextPrimary else AppColors.TextSecondary,
            fontSize = 15.sp,
            fontWeight = if (isShown) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier
                .background(if (isShown) AppColors.SurfaceRaised else Color.Transparent, RoundedCornerShape(4.dp))
                .clickable { onGoToPly(ply) }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
