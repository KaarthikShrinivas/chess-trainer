package com.chesstrainer.app.feature.bots

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesstrainer.app.ui.theme.AppColors
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.clock.TimeControls

private const val UNTIMED_LABEL = "No timer"

/** Label for an optional time control. */
fun TimeControl?.displayLabel(): String = this?.let { "${it.category.label} · ${it.label}" } ?: UNTIMED_LABEL

/** Row showing the chosen time control; tapping it opens a picker grouped by Bullet, Blitz and Rapid. */
@Composable
fun TimeControlSelector(selected: TimeControl?, onSelect: (TimeControl?) -> Unit, modifier: Modifier = Modifier) {
    var showDialog by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .background(AppColors.SurfaceRaised, RoundedCornerShape(12.dp))
            .clickable { showDialog = true }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Time", color = AppColors.TextSecondary, modifier = Modifier.weight(1f))
        Text(selected.displayLabel(), color = AppColors.TextPrimary, fontWeight = FontWeight.SemiBold)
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
        Text(title, color = AppColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (control, label) ->
                FilterChip(
                    selected = control == selected,
                    onClick = { onSelect(control) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppColors.Accent,
                        selectedLabelColor = AppColors.OnAccent,
                        labelColor = AppColors.TextPrimary,
                    ),
                )
            }
        }
    }
}
