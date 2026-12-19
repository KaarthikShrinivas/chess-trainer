package com.chesstrainer.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.feature.games.EmptyGames
import com.chesstrainer.app.feature.games.GameListItem
import com.chesstrainer.app.feature.games.gameTitle
import com.chesstrainer.app.feature.games.outcome
import com.chesstrainer.app.feature.profile.LocalProfile
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.IconBadge
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.StatusPill
import com.chesstrainer.app.ui.components.boardFrame
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.tabScreen
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.core.position.Position
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.ui.board.ChessBoard
import java.time.LocalTime

/** Most recent games shown on Home. */
const val HOME_RECENT_GAMES = 3

private val PREVIEW_BOARD = 96.dp

/** Where Home can take the user. */
data class HomeActions(
    val openProfile: () -> Unit,
    val openBots: () -> Unit,
    val openBoard: () -> Unit,
    val openGames: () -> Unit,
    val openImport: () -> Unit,
    val openStyle: () -> Unit,
    val openGame: (id: String) -> Unit,
)

/**
 * Home: a greeting, one big Play card, the user's next step, their numbers, training shortcuts
 * and latest games. [games] are all saved games, newest first.
 */
@Composable
fun HomeScreen(games: List<StoredGame>, actions: HomeActions, now: LocalTime = LocalTime.now()) {
    val stats = remember(games) { HomeStats.of(games) }
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        Column(Modifier.readableWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Greeting(greetingFor(now), actions.openProfile)
            PlayCard(actions.openBots)
            NextStepCard(games.firstOrNull(), actions)
            StatsStrip(stats)
            SectionTitle("Train")
            TrainingTiles(actions)
            SectionTitle("Recent games", actionLabel = "See all", onAction = actions.openGames)
            RecentGames(games.take(HOME_RECENT_GAMES), actions.openGame)
            Spacer(Modifier.height(Spacing.l))
        }
    }
}

// ---- Header and play -----------------------------------------------------------------------------

@Composable
private fun Greeting(greeting: String, onOpenProfile: () -> Unit) {
    val profile = LocalProfile.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(
            start = Spacing.xl,
            end = Spacing.l,
            top = Spacing.l,
            bottom = Spacing.s,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                greeting,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                profile.displayName,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Card(onClick = onOpenProfile, shape = MaterialTheme.shapes.medium) {
            InitialAvatar(
                profile.displayName,
                size = 48.dp,
            )
        }
    }
}

/** The main call to action: a rich card with a board preview, like the best chess apps. */
@Composable
private fun PlayCard(onOpenBots: () -> Unit) {
    val ratings = BotCatalog.all.map { it.rating }
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onOpenBots,
        modifier = Modifier.padding(horizontal = Spacing.l).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
        ),
    ) {
        Column(
            Modifier
                .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.surfaceContainerHigh)))
                .padding(Spacing.xl),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = Spacing.l)) {
                    Text("Play", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "${ratings.size} bots from ${ratings.min()} to ${ratings.max()}, each with its own style",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                ChessBoard(
                    position = Position.START,
                    onSquareTap = {},
                    modifier = Modifier.size(PREVIEW_BOARD).boardFrame(),
                    theme = LocalBoardTheme.current,
                    showCoordinates = false,
                    animationMs = 0,
                )
            }
            Button(
                onClick = onOpenBots,
                modifier = Modifier.padding(top = Spacing.xl).fillMaxWidth().heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            ) {
                Text("Play a bot", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

// ---- Next step and stats -------------------------------------------------------------------------

/** What to do next: review the latest game, or bring games in when there are none. */
@Composable
private fun NextStepCard(latest: StoredGame?, actions: HomeActions) {
    AppCard {
        Row(Modifier.padding(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = Spacing.m)) {
                if (latest == null) NoGamesYet() else LatestGame(latest)
            }
            if (latest == null) {
                FilledTonalButton(onClick = actions.openImport) { Text("Import") }
            } else {
                FilledTonalButton(onClick = { actions.openGame(latest.id) }) {
                    Text(
                        if (latest.hasReview) "Open" else "Review",
                    )
                }
            }
        }
    }
}

@Composable
private fun NoGamesYet() {
    Text("Bring your games", style = MaterialTheme.typography.titleMedium)
    Text(
        "Import from chess.com to see your mistakes and play style.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun LatestGame(game: StoredGame) {
    val outcome = game.outcome()
    Text(if (game.hasReview) "Last game" else "Review your last game", style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = Spacing.xs)) {
        StatusPill(outcome.label, outcome.color)
        Text(
            gameTitle(game.info).text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = Spacing.s),
        )
    }
}

@Composable
private fun StatsStrip(stats: HomeStats) {
    AppCard {
        Row(Modifier.padding(vertical = Spacing.l)) {
            Stat("${stats.games}", "Games", Modifier.weight(1f))
            Stat(stats.winRatePercent?.let { "$it%" } ?: "--", "Win rate", Modifier.weight(1f))
            Stat("${stats.reviewed}", "Reviewed", Modifier.weight(1f))
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---- Training tiles ------------------------------------------------------------------------------

private data class Tile(val icon: ImageVector, val title: String, val subtitle: String, val onClick: () -> Unit)

@Composable
private fun TrainingTiles(actions: HomeActions) {
    val tiles = listOf(
        Tile(Icons.Filled.GridOn, "Analysis board", "Move both sides freely", actions.openBoard),
        Tile(Icons.Filled.Insights, "Game review", "Accuracy and best moves", actions.openGames),
        Tile(Icons.Filled.FileDownload, "Import games", "PGN or chess.com", actions.openImport),
        Tile(Icons.Filled.Psychology, "Play style", "Your chess personality", actions.openStyle),
    )
    Column(Modifier.padding(horizontal = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        tiles.chunked(2).forEach { row ->
            // Equal heights even when one subtitle wraps at large font sizes.
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                row.forEach { tile -> TrainingTile(tile, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun TrainingTile(tile: Tile, modifier: Modifier) {
    Card(
        onClick = tile.onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(Spacing.l)) {
            IconBadge(tile.icon)
            Text(tile.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = Spacing.m))
            Text(
                tile.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---- Recent games --------------------------------------------------------------------------------

@Composable
private fun RecentGames(games: List<StoredGame>, onOpenGame: (String) -> Unit) {
    AppCard {
        if (games.isEmpty()) {
            EmptyGames(Modifier.padding(Spacing.l))
        } else {
            games.forEach { game -> GameListItem(game, onClick = { onOpenGame(game.id) }) }
        }
    }
}
