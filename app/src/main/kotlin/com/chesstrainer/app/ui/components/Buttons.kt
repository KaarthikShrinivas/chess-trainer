package com.chesstrainer.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.theme.Alpha
import com.chesstrainer.app.ui.theme.Spacing

private val BUTTON_HEIGHT = 50.dp
private val BUTTON_PADDING = PaddingValues(horizontal = Spacing.edge, vertical = Spacing.s)

/** The one main action of a screen. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = BUTTON_HEIGHT),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        contentPadding = BUTTON_PADDING,
    ) { ButtonLabel(text) }
}

/** An action next to or instead of the main one. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = BUTTON_HEIGHT),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
        border = BorderStroke(1.dp, if (enabled) colors.outline else colors.outline.copy(alpha = Alpha.DISABLED)),
        contentPadding = BUTTON_PADDING,
    ) { ButtonLabel(text) }
}

/** An underlined action inside text or a row. */
@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(vertical = Spacing.s),
    ) { Text(text, style = MaterialTheme.typography.labelLarge, textDecoration = TextDecoration.Underline) }
}

@Composable
private fun ButtonLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
}
