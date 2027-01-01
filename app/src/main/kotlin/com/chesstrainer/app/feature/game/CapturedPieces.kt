package com.chesstrainer.app.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.feature.review.color
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.position.MaterialBalance
import com.chesstrainer.ui.board.OutlinedPieceImage
import com.chesstrainer.ui.board.PieceImage
import kotlinx.coroutines.flow.map
import androidx.compose.ui.graphics.Color as UiColor

/** Pieces one player has taken, plus their material lead (0 when not ahead). */
data class CapturedInfo(val pieces: List<Piece>, val lead: Int) {
    companion object {
        val NONE = CapturedInfo(emptyList(), 0)

        /** What [player] has captured in [balance]: the opponent's pieces, and the lead if ahead. */
        fun of(balance: MaterialBalance, player: Color): CapturedInfo = CapturedInfo(
            pieces = balance.capturedBy(player).map { Piece(player.opposite, it) },
            lead = balance.leadFor(player).coerceAtLeast(0),
        )
    }
}

private val ICON_SIZE = 18.dp
private val OVERLAP = (-8).dp
private val GROUP_GAP = 4.dp

/** Soft light grey: visible on the dark bar without looking like a white piece. */
private val BLACK_PIECE_OUTLINE = UiColor(0xFFB8C0C8)

/** Piece images have a built-in side margin; shifting by it lines the first piece up with the name above. */
private val IMAGE_MARGIN = 2.dp

/**
 * Small captured-piece icons, grouped by type and overlapping within a group, then "+N".
 * Always takes its full height, so the board does not shift when the first capture happens.
 */
@Composable
fun CapturedPiecesRow(info: CapturedInfo, modifier: Modifier = Modifier) {
    Row(modifier.height(ICON_SIZE).offset(x = -IMAGE_MARGIN), verticalAlignment = Alignment.CenterVertically) {
        info.pieces.groupBy { it.type }.toSortedMap(compareBy<PieceType> { it.ordinal }).values.forEach { group ->
            Row(Modifier.padding(end = GROUP_GAP), horizontalArrangement = Arrangement.spacedBy(OVERLAP)) {
                group.forEach { piece -> CapturedPieceIcon(piece) }
            }
        }
        if (info.lead > 0) {
            Text(
                "+${info.lead}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** Black pieces get a light outline so they stand out on the dark player bar. */
@Composable
private fun CapturedPieceIcon(piece: Piece) {
    val modifier = Modifier.size(ICON_SIZE)
    if (piece.color == Color.BLACK) {
        OutlinedPieceImage(piece, outline = BLACK_PIECE_OUTLINE, modifier = modifier)
    } else {
        PieceImage(piece, contentDescription = null, modifier = modifier)
    }
}
