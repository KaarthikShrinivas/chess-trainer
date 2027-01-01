package com.chesstrainer.app.feature.games

import android.net.Uri
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.data.ReviewJob
import com.chesstrainer.app.data.TutorJob
import com.chesstrainer.app.feature.bots.botNamed
import com.chesstrainer.app.feature.bots.emblem
import com.chesstrainer.app.feature.review.color
import com.chesstrainer.app.ui.components.CoachText
import com.chesstrainer.app.ui.components.Hairline
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.PieceTile
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.TextLink
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.game.label
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.StoredGame
import java.text.DateFormat
import java.util.Date
import com.chesstrainer.core.model.Color as ChessColor

/**
 * Saved games, newest first. Tap one to review it.
 * @param writeDocument saves text to a file the user chose; called off the main thread.
 */
@Composable
fun GamesScreen(
    viewModel: GamesViewModel,
    onBack: () -> Unit,
    onOpenGame: (id: String) -> Unit,
    onOpenImport: () -> Unit,
    writeDocument: (Uri, String) -> Unit,
    jobs: GameJobs = GameJobs(),
) {
    val games by viewModel.games.collectAsStateWithLifecycle()
    val exportStatus by viewModel.export.collectAsStateWithLifecycle()
    val pickExportFile = rememberExportPicker { uri ->
        viewModel.exportPgn { text -> writeDocument(uri, text) }
    }
    var pendingDelete by remember { mutableStateOf<StoredGame?>(null) }
    pendingDelete?.let { game ->
        DeleteDialog(
            gameTitle(game.info),
            onConfirm = { viewModel.delete(game.id) },
            onDismiss = { pendingDelete = null },
        )
    }
    LaunchedEffect(Unit) { viewModel.refresh() }
    Column(Modifier.fullScreen()) {
        ScreenTopBar("Your games", onBack = onBack) {
            TextLink("Import", onOpenImport)
        }
        val list = games
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RookLoader(progress = null, modifier = Modifier.padding(horizontal = 48.dp))
            }

            list.isEmpty() -> EmptyGames(Modifier.readableWidth().padding(horizontal = Spacing.edge))

            else -> LazyColumn(Modifier.readableWidth()) {
                item {
                    MutedText(
                        "Your last ${viewModel.capacity} games are kept; older ones are removed automatically. " +
                            "Press and hold a game to delete it.",
                        Modifier.padding(start = Spacing.edge, end = Spacing.edge),
                    )
                    ExportGames(
                        savedGames = list.size,
                        status = exportStatus,
                        onExport = pickExportFile,
                        modifier = Modifier.padding(start = Spacing.edge, end = Spacing.edge, bottom = Spacing.m),
                    )
                }
                items(list, key = { it.id }) { game ->
                    GameRow(
                        game = game,
                        onClick = { onOpenGame(game.id) },
                        onLongClick = { pendingDelete = game },
                        status = statusLabel(game, jobs.review[game.id], jobs.tutor[game.id]),
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

/** Shown when no game is saved yet. */
@Composable
private fun EmptyGames(modifier: Modifier = Modifier) {
    CoachText("No games yet. Every game you finish or import is kept here, ready to go through.", modifier)
}

/** One saved game: opponent, how it ended, and the result from the user's side. */
@Composable
private fun GameRow(
    game: StoredGame,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    status: String?,
    modifier: Modifier = Modifier,
) {
    val outcome = game.outcome()
    val details = listOfNotNull(
        game.termination.takeIf { it.isNotBlank() },
        timeControlLabel(game.info.timeControl),
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(game.playedAtMillis)),
    ).joinToString(", ")
    Column(
        modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = "Delete")
            .padding(horizontal = Spacing.edge),
    ) {
        Hairline()
        Row(Modifier.padding(vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
            OpponentTile(game.info)
            Column(Modifier.weight(1f).padding(horizontal = Spacing.m)) {
                Text(
                    gameTitle(game.info),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                MutedText(details, style = MaterialTheme.typography.bodySmall)
                status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            Text(
                outcome.label,
                style = MaterialTheme.typography.titleSmall,
                color = if (outcome == Outcome.WON) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

/** The bot's piece, or a pawn of the opponent's colour for a person. */
@Composable
private fun OpponentTile(info: GameInfo) {
    val side = info.userColor?.opposite ?: ChessColor.WHITE
    val name = if (side == ChessColor.WHITE) info.white else info.black
    val piece = botNamed(name)?.emblem ?: Piece(side, PieceType.PAWN)
    PieceTile(piece, isDark = piece.color == ChessColor.BLACK, size = TILE)
}

private val TILE = 44.dp

/** Row heading: the opponent's name when the user's side is known, else "Alice and Bob". */
internal fun gameTitle(info: GameInfo): String =
    info.userColor?.let(info::opponentName) ?: "${info.white} and ${info.black}"

/** "3 | 2", "Daily", or "No timer"; unknown formats are shown as saved. */
internal fun timeControlLabel(raw: String?): String = raw?.let { TimeControl.parse(it)?.label ?: it } ?: "No timer"

@Composable
private fun DeleteDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete game?") },
        text = { Text("The game against $title and its review will be removed from this phone.") },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) {
                Text(
                    "Delete",
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Background work on saved games, by game id. */
data class GameJobs(val review: Map<String, ReviewJob> = emptyMap(), val tutor: Map<String, TutorJob> = emptyMap())

/** "Reviewed, Coach ready" and the like; null when nothing has been done to the game. */
internal fun statusLabel(game: StoredGame, reviewJob: ReviewJob?, tutorJob: TutorJob?): String? =
    listOfNotNull(reviewLabel(game.hasReview, reviewJob), tutorLabel(game.hasTutor, tutorJob))
        .joinToString(", ")
        .ifEmpty { null }

internal fun tutorLabel(hasTutor: Boolean, job: TutorJob?): String? = when (job) {
    TutorJob.Waiting -> "Coach queued"
    is TutorJob.Reviewing -> "Coach waiting for review"
    is TutorJob.Studying -> "Coach is studying ${job.done * PERCENT / job.total.coerceAtLeast(1)}%"
    is TutorJob.Failed -> "Coach failed"
    TutorJob.Done -> "Coach ready"
    null -> if (hasTutor) "Coach ready" else null
}

/** Review status under the result: background progress first, then "Reviewed"; null when not reviewed. */
internal fun reviewLabel(hasReview: Boolean, job: ReviewJob?): String? = when (job) {
    ReviewJob.Waiting -> "Review queued"
    is ReviewJob.Running -> "Reviewing ${job.done * PERCENT / job.total.coerceAtLeast(1)}%"
    is ReviewJob.Failed -> "Review failed"
    ReviewJob.Done -> "Reviewed"
    null -> if (hasReview) "Reviewed" else null
}

private const val PERCENT = 100
