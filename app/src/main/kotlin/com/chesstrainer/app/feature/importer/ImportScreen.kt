package com.chesstrainer.app.feature.importer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth

/** File types offered in the picker; many apps save PGN as plain text, so allow that too. */

private val PGN_MIME_TYPES = arrayOf(
    "application/x-chess-pgn",
    "application/vnd.chess-pgn",
    "text/plain",
    "application/octet-stream",
)

/**
 * Import games from chess.com (public games, no login) or a PGN file.
 * @param readDocument reads a picked file's text; called off the main thread.
 */
@Composable
fun ImportScreen(
    viewModel: ImportViewModel,
    readDocument: (Uri) -> String,
    onBack: () -> Unit,
    onOpenGames: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importPgn { readDocument(it) } }
    }
    Column(Modifier.fullScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("Import games", onBack = onBack)
        Column(
            Modifier.readableWidth(),
        ) { ImportForm(state, viewModel, onPickFile = { pickFile.launch(PGN_MIME_TYPES) }, onOpenGames = onOpenGames) }
    }
}

/** The form itself; kept to a readable width on tablets and in landscape. */
@Composable
private fun ImportForm(
    state: ImportUiState,
    viewModel: ImportViewModel,
    onPickFile: () -> Unit,
    onOpenGames: () -> Unit,
) {
    Column {
        UsernameCard(state, viewModel)
        Spacer(Modifier.height(12.dp))
        ChessComCard(state, viewModel)
        Spacer(Modifier.height(12.dp))
        PgnCard(enabled = !state.isWorking, onPick = onPickFile)
        StatusArea(state.status, onOpenGames)
    }
}

@Composable
private fun UsernameCard(state: ImportUiState, viewModel: ImportViewModel) {
    AppCard {
        Column(Modifier.padding(12.dp)) {
            OutlinedTextField(
                value = state.username,
                onValueChange = viewModel::onUsernameChange,
                label = { Text("chess.com username or profile link") },
                singleLine = true,
                enabled = !state.isWorking,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.importFromChessCom() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Hint("For example hikaru or chess.com/member/hikaru. In PGN files it shows which side you played.")
        }
    }
}

@Composable
private fun ChessComCard(state: ImportUiState, viewModel: ImportViewModel) {
    SectionTitle("From chess.com")
    AppCard {
        Column(Modifier.padding(12.dp)) {
            Text("Latest games", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ImportViewModel.COUNT_CHOICES.forEach { count ->
                    FilterChip(
                        selected = state.count == count,
                        onClick = { viewModel.onCountChange(count) },
                        enabled = !state.isWorking,
                        label = { Text("$count") },
                        colors = FilterChipDefaults.filterChipColors(
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
            Button(
                onClick = viewModel::importFromChessCom,
                enabled = !state.isWorking && state.username.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("Import from chess.com") }
            Hint("Uses chess.com's public data: no password needed. Only standard chess is imported.")
        }
    }
}

@Composable
private fun PgnCard(enabled: Boolean, onPick: () -> Unit) {
    SectionTitle("From a PGN file")
    AppCard {
        Column(Modifier.padding(12.dp)) {
            OutlinedButton(onClick = onPick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Choose PGN file",
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(
                            alpha = 0.38f,
                        )
                    },
                )
            }
            Hint("Exports from chess.com, lichess or any chess app. Files up to 10 MB.")
        }
    }
}

@Composable
private fun StatusArea(status: ImportStatus, onOpenGames: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        when (status) {
            ImportStatus.Idle -> Hint("Only your newest 100 games are kept on the phone; older ones are removed.")

            is ImportStatus.Working -> {
                Text(status.message, color = MaterialTheme.colorScheme.onSurface)
                RookLoader(progress = null, modifier = Modifier.padding(top = 8.dp))
            }

            is ImportStatus.Done -> {
                Text(status.summary, color = MaterialTheme.colorScheme.onSurface)
                if (status.added > 0) {
                    TextButton(onClick = onOpenGames) {
                        Text(
                            "Review your games",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            is ImportStatus.Failed -> Text(status.message, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 6.dp),
    )
}
