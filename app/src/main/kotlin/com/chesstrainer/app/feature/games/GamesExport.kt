package com.chesstrainer.app.feature.games

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.TextLink
import java.time.LocalDate

private const val PGN_MIME_TYPE = "application/x-chess-pgn"

/** Where an export of saved games stands. */
sealed interface ExportStatus {
    data object Idle : ExportStatus
    data object Working : ExportStatus
    data class Done(val games: Int) : ExportStatus
    data class Failed(val message: String) : ExportStatus
}

/**
 * Opens Android's file picker to choose where the export goes, then calls [onChosen].
 * Call it at screen level, not in a list item, so the answer still arrives if the screen is rebuilt meanwhile.
 */
@Composable
internal fun rememberExportPicker(onChosen: (Uri) -> Unit): () -> Unit {
    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PGN_MIME_TYPE)) { uri ->
        uri?.let(onChosen)
    }
    return { createFile.launch(exportFileName(LocalDate.now())) }
}

/** The export action and, below it, how the last export went. */
@Composable
internal fun ExportGames(savedGames: Int, status: ExportStatus, onExport: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        TextLink(
            exportLabel(savedGames),
            onClick = onExport,
            enabled = status != ExportStatus.Working,
        )
        ExportResult(status)
    }
}

@Composable
private fun ExportResult(status: ExportStatus) {
    val style = MaterialTheme.typography.bodySmall
    when (status) {
        ExportStatus.Idle -> Unit
        ExportStatus.Working -> MutedText("Exporting...", style = style)
        is ExportStatus.Done -> MutedText("Exported ${gameCount(status.games)}.", style = style)
        is ExportStatus.Failed -> Text(status.message, color = MaterialTheme.colorScheme.error, style = style)
    }
}

/** "Export last 50 games as PGN", or the number saved when there are fewer. */
internal fun exportLabel(savedGames: Int): String =
    "Export last ${gameCount(savedGames.coerceAtMost(GamesViewModel.EXPORT_LIMIT))} as PGN"

internal fun exportFileName(date: LocalDate): String = "chess-trainer-games-$date.pgn"

private fun gameCount(count: Int): String = if (count == 1) "1 game" else "$count games"
