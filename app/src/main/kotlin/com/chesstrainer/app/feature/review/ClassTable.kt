package com.chesstrainer.app.feature.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.game.label
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.MoveClass
import com.chesstrainer.ui.board.MoveMarkIcon
import com.chesstrainer.core.model.Color as ChessColor

private val COLUMN = 76.dp

/** How many moves of each class both players made. */
@Composable
fun ClassTable(review: GameReview, info: GameInfo) {
    Column(
        Modifier.fillMaxWidth().padding(start = Spacing.edge, end = Spacing.edge, bottom = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MutedText(review.opening?.let { "${it.eco} ${it.name}" }.orEmpty(), Modifier.weight(1f))
            PlayerHeader(info.white)
            PlayerHeader(info.black)
        }
        MoveClass.entries.forEach { moveClass -> ClassRow(review, moveClass) }
    }
}

@Composable
private fun PlayerHeader(name: String) {
    Text(
        name,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.End,
        modifier = Modifier.width(COLUMN).padding(start = Spacing.s),
    )
}

@Composable
private fun ClassRow(review: GameReview, moveClass: MoveClass) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MoveMarkIcon(moveClass.symbol, moveClass.color, Modifier.padding(end = Spacing.m))
        Text(moveClass.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        CountCell(review.count(ChessColor.WHITE, moveClass))
        CountCell(review.count(ChessColor.BLACK, moveClass))
    }
}

@Composable
private fun CountCell(count: Int) {
    val colors = MaterialTheme.colorScheme
    Text(
        "$count",
        color = if (count > 0) colors.onSurface else colors.onSurfaceVariant,
        style = MaterialTheme.typography.titleSmall,
        textAlign = TextAlign.End,
        modifier = Modifier.width(COLUMN),
    )
}
