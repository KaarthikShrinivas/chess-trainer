package com.chesstrainer.app.feature.game

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.theme.Alpha

/**
 * Back and forward arrows for move history, shared by game and review screens.
 * Tap steps one move; a long press jumps to the start or the latest move.
 *
 * @param shownPly ply on screen; [lastPly] is the latest ply of the game.
 */
@Composable
fun HistoryArrows(shownPly: Int, lastPly: Int, onHistoryStep: (HistoryStep) -> Unit) {
    HistoryButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
        description = "Previous move. Hold for the start",
        enabled = shownPly > 0,
        onClick = { onHistoryStep(HistoryStep.BACK) },
        onLongClick = { onHistoryStep(HistoryStep.FIRST) },
    )
    HistoryButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        description = "Next move. Hold for the latest",
        enabled = shownPly < lastPly,
        onClick = { onHistoryStep(HistoryStep.FORWARD) },
        onLongClick = { onHistoryStep(HistoryStep.LAST) },
    )
}

@Composable
private fun HistoryButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(32.dp),
            tint = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = Alpha.DISABLED)
            },
        )
    }
}
