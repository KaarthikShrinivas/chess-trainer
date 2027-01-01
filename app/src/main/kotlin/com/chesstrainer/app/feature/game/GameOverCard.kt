package com.chesstrainer.app.feature.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.PrimaryButton
import com.chesstrainer.app.ui.components.SecondaryButton
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.game.label

/** Result card content: e.g. "You won" / "by checkmate", with Review and Rematch buttons. */
data class GameOverInfo(
    val title: String,
    val reason: String,
    /** First action is the main one (filled button); the rest are outlined. */
    val actions: List<GameAction>,
    /** Identifies the finished game, so closing the card for one game doesn't hide it for the next. */
    val gameKey: Int,
)

private const val ENTER_SCALE = 0.94f
private val CARD_MAX_WIDTH = 280.dp

/**
 * Fades in over the game when a game ends, like a result screen; the close button hides it so the
 * final position can be studied. Shown again for the next game ([info] changes).
 */
@Composable
fun GameOverCard(info: GameOverInfo?, modifier: Modifier = Modifier) {
    var dismissedFor by remember { mutableStateOf<Int?>(null) }
    val key = info?.gameKey
    // Keeps the last card on screen while it animates out.
    val last = remember { mutableStateOf(info) }
    if (info != null) last.value = info
    AnimatedVisibility(
        visible = info != null && dismissedFor != key,
        modifier = modifier,
        enter = fadeIn() + scaleIn(initialScale = ENTER_SCALE),
        exit = fadeOut() + scaleOut(targetScale = ENTER_SCALE),
    ) {
        last.value?.let { shown -> CardContent(shown, onClose = { dismissedFor = key }) }
    }
}

@Composable
private fun CardContent(info: GameOverInfo, onClose: () -> Unit) {
    Column(
        Modifier
            .widthIn(max = CARD_MAX_WIDTH)
            .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            // Taller than a short screen with very large text.
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.edge, end = Spacing.edge, bottom = Spacing.edge),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(top = Spacing.l, bottom = Spacing.s)) {
                Text(info.title, style = MaterialTheme.typography.headlineMedium)
                if (info.reason.isNotEmpty()) MutedText(info.reason)
            }
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close") }
        }
        info.actions.forEachIndexed { index, action ->
            val fullWidth = Modifier.fillMaxWidth()
            if (index == 0) {
                PrimaryButton(action.label, action.onClick, fullWidth, action.enabled)
            } else {
                SecondaryButton(action.label, action.onClick, fullWidth, action.enabled)
            }
        }
    }
}
