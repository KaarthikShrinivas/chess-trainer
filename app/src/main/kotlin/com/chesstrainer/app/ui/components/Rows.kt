package com.chesstrainer.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.theme.Spacing

private val ROW_HEIGHT = 56.dp

/** The thin line that separates rows and sections; the app has no cards. */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, color = MaterialTheme.colorScheme.outlineVariant)
}

/** A titled part of a screen with the standard side margins. */
@Composable
fun Section(
    title: String?,
    modifier: Modifier = Modifier,
    note: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = Spacing.edge, vertical = Spacing.m)) {
        if (title != null) {
            Row(Modifier.padding(bottom = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                note?.let { MutedText(it) }
            }
        }
        content()
    }
}

/**
 * A row that opens something: text on the left, an optional value, and an arrow. A hairline above
 * it separates it from what comes before.
 */
@Composable
fun NavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Hairline()
        Row(
            Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).padding(vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.let { Box(Modifier.padding(end = Spacing.m + 2.dp)) { it() } }
            Column(Modifier.weight(1f)) {
                // A row with a second line needs a stronger first one; a plain menu row does not.
                val style = MaterialTheme.typography
                Text(title, style = if (subtitle == null) style.bodyLarge else style.titleSmall)
                subtitle?.let { MutedText(it) }
            }
            value?.let {
                MutedText(it, Modifier.padding(start = Spacing.s))
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A row with an on/off switch; the whole row toggles. */
@Composable
fun SwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Column(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
    ) {
        Hairline()
        Row(
            Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).padding(vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = Spacing.m)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                MutedText(subtitle)
            }
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

/** A number over its label, e.g. "28" over "Won". */
@Composable
fun Figure(value: String, label: String, modifier: Modifier = Modifier, isQuiet: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium,
            color = if (isQuiet) colors.onSurfaceVariant else colors.onSurface,
        )
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
