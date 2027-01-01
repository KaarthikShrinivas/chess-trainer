package com.chesstrainer.app.feature.bots

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.ChoiceChip
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.clock.TimeControls
import com.chesstrainer.core.game.label
import kotlinx.coroutines.flow.map

private const val UNTIMED_LABEL = "No timer"

/** Label for an optional time control. */
fun TimeControl?.displayLabel(): String = this?.label ?: UNTIMED_LABEL

/** A setting shown as its name and value; tapping it opens the choices. */
@Composable
internal fun SettingButton(name: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        MutedText(name, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

/** The chosen time control; tapping it opens a picker grouped by Bullet, Blitz and Rapid. */
@Composable
internal fun TimeControlSetting(selected: TimeControl?, onSelect: (TimeControl?) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    SettingButton("Time", selected.displayLabel()) { showDialog = true }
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
        title = { Text("Time control", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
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
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        MutedText(title)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            options.forEach { (control, label) -> ChoiceChip(label, control == selected) { onSelect(control) } }
        }
    }
}
