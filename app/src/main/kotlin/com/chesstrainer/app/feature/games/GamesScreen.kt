package com.chesstrainer.app.feature.games

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.data.ReviewJob
import com.chesstrainer.app.data.TutorJob
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.StatusPill
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.StoredGame
import java.text.DateFormat
import java.util.Date
import com.chesstrainer.core.model.Color as ChessColor

/** Outcome of a saved game from the user's side. */
enum class Outcome(val label: String, val color: Color) {
    WON("Won", ChessColors.Win),
    LOST("Lost", ChessColors.Loss),
    DRAW("Draw", ChessColors.Draw),
    UNFINISHED("Unfinished", ChessColors.Draw),
}

fun StoredGame.outcome(): Outcome {
    val user = info.userColor
    return when {
        result == GameResult.DRAW -> Outcome.DRAW
        result == GameResult.UNKNOWN || user == null -> Outcome.UNFINISHED
        result == GameResult.winFor(user) -> Outcome.WON
        else -> Outcome.LOST
    }
}

/** Saved games, newest first. Tap one to review it. */
@Composable
fun GamesScreen(
    viewModel: GamesViewModel,
    onBack: () -> Unit,
    onOpenGame: (id: String) -> Unit,
    onOpenImport: () -> Unit,
    jobs: GameJobs = GameJobs(),
) {
    val games by viewModel.games.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<StoredGame?>(null) }
    pendingDelete?.let { game ->
        DeleteDialog(
            gameTitle(game.info).text,
            onConfirm = { viewModel.delete(game.id) },
            onDismiss = { pendingDelete = null },
        )
    }
    LaunchedEffect(Unit) { viewModel.refresh() }
    Column(Modifier.fullScreen()) {
        ScreenTopBar("Game review", onBack = onBack) {
            TextButton(onClick = onOpenImport) { Text("Import") }
        }
        val list = games
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RookLoader(progress = null, modifier = Modifier.padding(horizontal = 48.dp))
            }

            list.isEmpty() -> EmptyGames(Modifier.readableWidth().padding(Spacing.l))

            else -> LazyColumn(Modifier.readableWidth()) {
                item {
                    Text(
                        "Your last ${viewModel.capacity} games are kept; older ones are removed automatically. " +
                            "Press and hold a game to delete it.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs),
                    )
                }
                items(list, key = { it.id }) { game ->
                    GameListItem(
                        game = game,
                        onClick = { onOpenGame(game.id) },
                        onLongClick = { pendingDelete = game },
                        reviewJob = jobs.review[game.id],
                        tutorJob = jobs.tutor[game.id],
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

/** Shown when no game is saved yet. */
@Composable
fun EmptyGames(modifier: Modifier = Modifier) {
    Text(
        "No games yet. Games you finish against bots, or import, are saved here for review.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier,
    )
}

/** One saved game: opponent, how it ended, and the result from the user's side. */
@Composable
fun GameListItem(
    game: StoredGame,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    reviewJob: ReviewJob? = null,
    tutorJob: TutorJob? = null,
) {
    val title = gameTitle(game.info)
    val outcome = game.outcome()
    val details = listOfNotNull(
        game.termination.takeIf { it.isNotBlank() },
        timeControlLabel(game.info.timeControl),
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(game.playedAtMillis)),
    ).joinToString(" · ")
    ListItem(
        modifier = modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
        headlineContent = {
            Text(
                title.text,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = { Text(details, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        leadingContent = { InitialAvatar(title.avatarName, size = 40.dp) },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(outcome.label, outcome.color)
                statusLabel(game, reviewJob, tutorJob)?.let { label ->
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

/** Row heading: "vs Bob" when the user's side is known, else "Alice vs Bob". */
internal data class GameTitle(val text: String, val avatarName: String)

internal fun gameTitle(info: GameInfo): GameTitle = when (info.userColor) {
    ChessColor.WHITE -> GameTitle("vs ${info.black}", info.black)
    ChessColor.BLACK -> GameTitle("vs ${info.white}", info.white)
    null -> GameTitle("${info.white} vs ${info.black}", info.white)
}

/** "3 | 2", "Daily", or "No timer"; unknown formats are shown as saved. */
internal fun timeControlLabel(raw: String?): String = raw?.let { TimeControl.parse(it)?.label ?: it } ?: "No timer"

@Composable
private fun DeleteDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete game?") },
        text = { Text("$title and its review will be removed from this phone.") },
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

/** "Reviewed · Tutor ready" and the like; null when nothing has been done to the game. */
internal fun statusLabel(game: StoredGame, reviewJob: ReviewJob?, tutorJob: TutorJob?): String? =
    listOfNotNull(reviewLabel(game.hasReview, reviewJob), tutorLabel(game.hasTutor, tutorJob))
        .joinToString(" · ")
        .ifEmpty { null }

internal fun tutorLabel(hasTutor: Boolean, job: TutorJob?): String? = when (job) {
    TutorJob.Waiting -> "Tutor queued"
    is TutorJob.Reviewing -> "Tutor waiting for review"
    is TutorJob.Studying -> "Preparing tutor ${job.done * PERCENT / job.total.coerceAtLeast(1)}%"
    is TutorJob.Failed -> "Tutor failed"
    TutorJob.Done -> "Tutor ready"
    null -> if (hasTutor) "Tutor ready" else null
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
