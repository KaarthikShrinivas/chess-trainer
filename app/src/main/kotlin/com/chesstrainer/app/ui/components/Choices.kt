package com.chesstrainer.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.game.label

private val CHOICE_HEIGHT = 48.dp

/** One choice out of a few, all visible in one framed row; the chosen one is filled. */
@Composable
fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(MaterialTheme.shapes.medium)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), MaterialTheme.shapes.medium)
            .selectableGroup(),
    ) {
        options.forEach { option ->
            ChoiceCell(label(option), option == selected, enabled, Modifier.weight(1f).fillMaxHeight()) {
                onSelect(
                    option,
                )
            }
        }
    }
}

/** A single framed choice, for sets that wrap over several lines. */
@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val frame = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ChoiceCell(
        text,
        selected,
        enabled = true,
        Modifier.clip(MaterialTheme.shapes.medium).border(frame, MaterialTheme.shapes.medium),
        onClick,
    )
}

@Composable
private fun ChoiceCell(text: String, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .background(if (selected) colors.primary else Color.Transparent)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = CHOICE_HEIGHT)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onPrimary else colors.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}
