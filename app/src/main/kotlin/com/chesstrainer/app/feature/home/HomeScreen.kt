package com.chesstrainer.app.feature.home

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.feature.games.EmptyGames
import com.chesstrainer.app.feature.games.GameListItem
import com.chesstrainer.app.feature.profile.LocalProfile
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.IconBadge
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.tabScreen
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.gamestore.StoredGame

/** Most recent games shown on Home. */
const val HOME_RECENT_GAMES = 3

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

/** Home: who you are, one big Play card, training shortcuts and your latest games. */
@Composable
fun HomeScreen(recentGames: List<StoredGame>, actions: HomeActions) {
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        Column(Modifier.readableWidth()) {
            ProfileHeader(actions.openProfile)
            PlayCard(actions.openBots)
            SectionTitle("Train")
            TrainingTiles(actions)
            SectionTitle("Recent games", actionLabel = "See all", onAction = actions.openGames)
            RecentGames(recentGames.take(HOME_RECENT_GAMES), actions.openGame)
            Spacer(Modifier.height(Spacing.l))
        }
    }
}

// ---- Header and play -----------------------------------------------------------------------------

@Composable
private fun ProfileHeader(onOpenProfile: () -> Unit) {
    val profile = LocalProfile.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProfile)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialAvatar(profile.displayName, size = 44.dp)
        Column(Modifier.padding(start = Spacing.m)) {
            Text(profile.displayName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("View profile", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The main call to action, like the big Play button of online chess apps. */
@Composable
private fun PlayCard(onOpenBots: () -> Unit) {
    val ratings = BotCatalog.all.map { it.rating }
    Card(
        onClick = onOpenBots,
        modifier = Modifier.padding(horizontal = Spacing.l).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(Modifier.padding(Spacing.xl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(36.dp))
                Column(Modifier.padding(start = Spacing.l).weight(1f)) {
                    Text("Play vs bots", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${ratings.size} bots, rated ${ratings.min()} to ${ratings.max()}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Button(
                onClick = onOpenBots,
                modifier = Modifier.padding(top = Spacing.l).fillMaxWidth().heightIn(min = 52.dp),
            ) {
                Text("Play", style = MaterialTheme.typography.titleMedium)
            }
        }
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
            Text(tile.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
