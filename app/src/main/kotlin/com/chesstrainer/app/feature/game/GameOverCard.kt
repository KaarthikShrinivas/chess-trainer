package com.chesstrainer.app.feature.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.theme.ChessColors

/** How the game ended for the user; picks the card's accent colour. */
enum class GameOverTone(val color: Color) {
    WIN(ChessColors.Win),
    LOSS(ChessColors.Loss),
    DRAW(ChessColors.Draw),
}

/** Result card content: e.g. "You won!" / "by checkmate", with Review and Rematch buttons. */
data class GameOverInfo(
    val title: String,
    val reason: String,
    val tone: GameOverTone,
    /** First action is the main one (filled button); the rest are outlined. */
    val actions: List<GameAction>,
    /** Identifies the finished game, so closing the card for one game doesn't hide it for the next. */
    val gameKey: Int,
)

private const val ENTER_SCALE = 0.6f
private val CARD_MAX_WIDTH = 280.dp

/**
 * Pops in over the board when a game ends, like a result screen; the close button hides it so the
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
        enter = fadeIn() + scaleIn(
            spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
            initialScale = ENTER_SCALE,
        ),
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
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth().background(info.tone.color, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                info.title,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).padding(start = 48.dp, top = 12.dp, bottom = 12.dp),
            )
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White) }
        }
        Text(info.reason, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            info.actions.forEachIndexed { index, action ->
                if (index == 0) {
                    Button(
                        onClick = action.onClick,
                        enabled = action.enabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(action.label) }
                } else {
                    OutlinedButton(
                        onClick = action.onClick,
                        enabled = action.enabled,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(action.label, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
