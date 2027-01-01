package com.chesstrainer.app.feature.importer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.ui.components.ChoiceRow
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.PrimaryButton
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SecondaryButton
import com.chesstrainer.app.ui.components.Section
import com.chesstrainer.app.ui.components.TextLink
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.theme.Spacing
import kotlinx.coroutines.launch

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
        Column(Modifier.readableWidth()) {
            ImportForm(
                state,
                viewModel,
                onPickFile = { pickFile.launch(PGN_MIME_TYPES) },
                onOpenGames = onOpenGames,
            )
        }
    }
}

/** The username shared by both ways to import, then chess.com and PGN files. */
@Composable
private fun ImportForm(
    state: ImportUiState,
    viewModel: ImportViewModel,
    onPickFile: () -> Unit,
    onOpenGames: () -> Unit,
) {
    UsernameSection(state, viewModel)
    ChessComSection(state, viewModel)
    StatusArea(state.status, onOpenGames)
    Section("From a PGN file") {
        SecondaryButton("Choose PGN file", onPickFile, Modifier.fillMaxWidth(), enabled = !state.isWorking)
        Hint("Exports from chess.com, lichess or any chess app. Files up to 10 MB.")
    }
    Section(title = null) {
        MutedText("Only your newest 100 games are kept on the phone; older ones are removed.")
    }
}

@Composable
private fun UsernameSection(state: ImportUiState, viewModel: ImportViewModel) {
    Section(title = null) {
        OutlinedTextField(
            value = state.username,
            onValueChange = viewModel::onUsernameChange,
            label = { Text("chess.com username or profile link") },
            singleLine = true,
            enabled = !state.isWorking,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { viewModel.importFromChessCom() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Hint("For example hikaru or chess.com/member/hikaru. In PGN files it shows which side you played.")
    }
}

@Composable
private fun ChessComSection(state: ImportUiState, viewModel: ImportViewModel) {
    Section("From chess.com", note = "Latest games") {
        ChoiceRow(
            ImportViewModel.COUNT_CHOICES,
            state.count,
            viewModel::onCountChange,
            label = { "$it" },
            enabled = !state.isWorking,
        )
        PrimaryButton(
            "Import from chess.com",
            viewModel::importFromChessCom,
            Modifier.fillMaxWidth().padding(top = Spacing.m),
            enabled = !state.isWorking && state.username.isNotBlank(),
        )
        Hint("Uses chess.com's public data: no password needed. Only standard chess is imported.")
    }
}

@Composable
private fun StatusArea(status: ImportStatus, onOpenGames: () -> Unit) {
    if (status == ImportStatus.Idle) return
    Section(title = null) {
        when (status) {
            ImportStatus.Idle -> Unit

            is ImportStatus.Working -> {
                Text(status.message, style = MaterialTheme.typography.bodyLarge)
                RookLoader(progress = null, modifier = Modifier.padding(top = Spacing.s))
            }

            is ImportStatus.Done -> {
                Text(status.summary, style = MaterialTheme.typography.bodyLarge)
                if (status.added > 0) TextLink("See your games", onOpenGames)
            }

            is ImportStatus.Failed -> Text(
                status.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun Hint(text: String) {
    MutedText(text, Modifier.padding(top = Spacing.s), MaterialTheme.typography.bodySmall)
}
