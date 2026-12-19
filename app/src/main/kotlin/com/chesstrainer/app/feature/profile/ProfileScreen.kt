package com.chesstrainer.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.MenuRow
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.playstyle.PlayStyleAnalyzer

/** Profile: header, linked account, ratings per category, play style, recent games. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenStyle: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenImport: () -> Unit,
    profile: UserProfile = LocalProfile.current,
) {
    Column(Modifier.fullScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("Profile", onBack = onBack)
        Column(Modifier.readableWidth()) {
            ProfileHeader(profile, onOpenImport)
            SectionTitle("Stats")
            RatingsGrid(profile)
            SectionTitle("Play style")
            AppCard {
                val remaining = (PlayStyleAnalyzer.MIN_GAMES - profile.gamesCount).coerceAtLeast(0)
                MenuRow(
                    Icons.Filled.Psychology,
                    "Personality and style",
                    if (remaining ==
                        0
                    ) {
                        "Your traits, openings and what to work on"
                    } else {
                        "Play or import $remaining more games to unlock"
                    },
                    onClick = onOpenStyle,
                )
            }
            SectionTitle("Recent games")
            AppCard {
                MenuRow(
                    Icons.Filled.Insights,
                    "Saved games",
                    "${profile.gamesCount} games with your side known",
                    onClick = onOpenGames,
                )
            }
            Spacer(Modifier.height(Spacing.l))
        }
    }
}

@Composable
private fun ProfileHeader(profile: UserProfile, onOpenImport: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
        InitialAvatar(profile.displayName, size = 72.dp)
        Column(Modifier.padding(start = Spacing.l)) {
            Text(profile.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                profile.chessComUsername?.let { "chess.com: $it" } ?: "No chess.com username yet",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            FilledTonalButton(onClick = onOpenImport, modifier = Modifier.padding(top = Spacing.s)) {
                Text(if (profile.chessComUsername == null) "Import chess.com games" else "Import more games")
            }
        }
    }
}

@Composable
private fun RatingsGrid(profile: UserProfile) {
    Column(Modifier.padding(horizontal = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        RatingCategory.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                row.forEach { category ->
                    RatingTile(category.label, profile.ratings[category], Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RatingTile(label: String, rating: Int?, modifier: Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.large)
            .padding(Spacing.l),
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        Text(rating?.toString() ?: "--", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}
