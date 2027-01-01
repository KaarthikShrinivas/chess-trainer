package com.chesstrainer.app.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.ui.board.PieceImage

private val PROMOTION_CHOICES = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
private val CHOICE_SIZE = 44.dp

/** Asks which piece a pawn of [color] promotes to. */
@Composable
fun PromotionDialog(color: Color, onChosen: (PieceType) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Promote to", style = MaterialTheme.typography.titleLarge) },
        text = {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                PROMOTION_CHOICES.forEach { type ->
                    TextButton(onClick = { onChosen(type) }) {
                        PieceImage(
                            Piece(color, type),
                            contentDescription = type.name.lowercase(),
                            modifier = Modifier.size(CHOICE_SIZE),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
