package com.chesstrainer.app.feature.bots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.clock.TimeControls

private const val UNTIMED_LABEL = "No timer"

/** Label for an optional time control. */
fun TimeControl?.displayLabel(): String = this?.let { "${it.category.label} · ${it.label}" } ?: UNTIMED_LABEL

/** Row showing the chosen time control; tapping it opens a picker grouped by Bullet, Blitz and Rapid. */
@Composable
fun TimeControlSelector(selected: TimeControl?, onSelect: (TimeControl?) -> Unit, modifier: Modifier = Modifier) {
    var showDialog by remember { mutableStateOf(false) }
    OutlinedCard(
        onClick = { showDialog = true },
        modifier = modifier.padding(horizontal = Spacing.l).fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                "Time",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Spacing.m).weight(1f),
            )
            Text(selected.displayLabel(), style = MaterialTheme.typography.titleSmall)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
    }
    if (showDialog) {
        TimeControlDialog(
            selected = selected,
            onSelect = { choice ->
                onSelect(choice)
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }
}

@Composable
private fun TimeControlDialog(selected: TimeControl?, onSelect: (TimeControl?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Time control") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeControls.byCategory.forEach { (category, controls) ->
                    ChipGroup(category.label, controls.map { it to it.label }, selected, onSelect)
                }
                ChipGroup("Casual", listOf(null to UNTIMED_LABEL), selected, onSelect)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun ChipGroup(
    title: String,
    options: List<Pair<TimeControl?, String>>,
    selected: TimeControl?,
    onSelect: (TimeControl?) -> Unit,
) {
    Column {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            options.forEach { (control, label) ->
                FilterChip(
                    selected = control == selected,
                    onClick = { onSelect(control) },
                    label = { Text(label) },
                )
            }
        }
    }
}
