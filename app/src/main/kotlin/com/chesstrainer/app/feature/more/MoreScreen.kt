package com.chesstrainer.app.feature.more

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.MenuRow
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.tabScreen
import com.chesstrainer.app.ui.theme.AppColors

@Composable
fun MoreScreen(onOpenProfile: () -> Unit, onOpenAbout: () -> Unit) {
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("More")
        SectionTitle("ACCOUNT")
        AppCard {
            MenuRow(Icons.Filled.Person, "Profile", onClick = onOpenProfile)
            MenuRow(Icons.Filled.Add, "Import games", "PGN file or chess.com username", enabled = false)
        }
        SectionTitle("APP")
        AppCard {
            MenuRow(Icons.Filled.Settings, "Settings", "Board theme, sounds, engine strength", enabled = false)
            MenuRow(Icons.Filled.Info, "About and licences", onClick = onOpenAbout)
        }
    }
}

/** Licence notices required by GPL v3 and the cburnett piece set. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fullScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("About", onBack = onBack)
        ABOUT_PARAGRAPHS.forEach { paragraph ->
            Text(paragraph, color = AppColors.TextSecondary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

private val ABOUT_PARAGRAPHS = listOf(
    "Chess Trainer is free software, licensed under the GNU General Public License v3.",
    "Chess pieces: the \"cburnett\" set by Colin M.L. Burnett, licensed GPLv2 or later, as distributed by lichess.org.",
    "Chess engine: Stockfish 19 (stockfishchess.org), licensed GPLv3. Build recipe: scripts/build-stockfish.sh.",
    "This app is not affiliated with Chess.com or Lichess.",
)
