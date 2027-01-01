package com.chesstrainer.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.chesstrainer.app.ui.theme.CoachType

/** Something the coach says to the player. The book face is kept for this. */
@Composable
fun CoachText(text: String, modifier: Modifier = Modifier, style: TextStyle = CoachType.body) {
    Text(text, modifier, style = style)
}

/** Secondary text: details, notes and hints about how the app works. */
@Composable
fun MutedText(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyMedium) {
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = style)
}
