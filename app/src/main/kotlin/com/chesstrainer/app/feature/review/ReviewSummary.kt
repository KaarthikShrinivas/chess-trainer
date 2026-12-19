package com.chesstrainer.app.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.rememberCountUp
import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.MoveClass
import com.chesstrainer.ui.board.MoveMarkIcon
import java.util.Locale
import androidx.compose.ui.graphics.Color as UiColor

/** Accuracy for both players and how many moves of each class they played. */
@Composable
fun ReviewSummary(review: GameReview, info: GameInfo, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        review.opening?.let {
            Text(
                "${it.eco} · ${it.name}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("", modifier = Modifier.weight(1f))
            PlayerHeader(info.white)
            PlayerHeader(info.black)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Accuracy",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            AccuracyBox(review.accuracy(Color.WHITE), background = WHITE_SIDE, text = BLACK_SIDE)
            AccuracyBox(review.accuracy(Color.BLACK), background = BLACK_SIDE, text = WHITE_SIDE)
        }
        MoveClass.entries.forEach { moveClass -> ClassRow(review, moveClass) }
    }
}

private val COLUMN = 72.dp

@Composable
private fun PlayerHeader(name: String) {
    Text(
        name,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(COLUMN),
    )
}

@Composable
private fun AccuracyBox(accuracy: Double?, background: UiColor, text: UiColor) {
    val shown = rememberCountUp(accuracy?.toFloat() ?: 0f)
    Box(Modifier.width(COLUMN), contentAlignment = Alignment.Center) {
        Text(
            text = accuracy?.let { String.format(Locale.ROOT, "%.1f", shown) } ?: "-",
            color = text,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .background(background, MaterialTheme.shapes.extraSmall)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun ClassRow(review: GameReview, moveClass: MoveClass) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            moveClass.label,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        CountCell(review.count(Color.WHITE, moveClass), moveClass)
        CountCell(review.count(Color.BLACK, moveClass), moveClass)
    }
}

@Composable
private fun CountCell(count: Int, moveClass: MoveClass) {
    Row(
        Modifier.width(COLUMN),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "$count",
            color = if (count > 0) moveClass.color else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
        )
        ClassIcon(moveClass, Modifier.padding(start = 6.dp))
    }
}

/** Round icon with the class symbol, matching the board badge. */
@Composable
fun ClassIcon(moveClass: MoveClass, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    MoveMarkIcon(moveClass.symbol, moveClass.color, modifier, size)
}
