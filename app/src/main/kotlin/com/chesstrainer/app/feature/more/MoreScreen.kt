package com.chesstrainer.app.feature.more

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.settings.ThemeMode
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.MenuRow
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.SwitchRow
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.tabScreen
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.ui.board.BoardTheme

/** Current settings shown on the More screen, and how to change them. */
data class MoreSettings(
    val soundsEnabled: Boolean,
    val onSoundsChanged: (Boolean) -> Unit,
    val hapticsEnabled: Boolean,
    val onHapticsChanged: (Boolean) -> Unit,
    val themeMode: ThemeMode,
    val onThemeMode: (ThemeMode) -> Unit,
    val boardTheme: BoardTheme,
    val onBoardTheme: (BoardTheme) -> Unit,
)

/** Screens reachable from More. */
data class MoreLinks(
    val onOpenProfile: () -> Unit,
    val onOpenImport: () -> Unit,
    val onOpenAiCoach: () -> Unit,
    val onOpenAbout: () -> Unit,
)

@Composable
fun MoreScreen(settings: MoreSettings, links: MoreLinks) {
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("More")
        Column(Modifier.readableWidth()) {
            SectionTitle("Account")
            AppCard {
                MenuRow(
                    Icons.Filled.Person,
                    "Profile",
                    "Ratings, saved games and play style",
                    onClick = links.onOpenProfile,
                )
                MenuRow(
                    Icons.Filled.FileDownload,
                    "Import games",
                    "PGN file or chess.com username",
                    onClick = links.onOpenImport,
                )
            }
            SectionTitle("Appearance")
            AppCard { AppearanceControls(settings) }
            SectionTitle("Feel")
            AppCard {
                SwitchRow(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    "Sounds",
                    "Move, capture and check sounds",
                    settings.soundsEnabled,
                    settings.onSoundsChanged,
                )
                SwitchRow(
                    Icons.Filled.Vibration,
                    "Haptics",
                    "A light tick on every move",
                    settings.hapticsEnabled,
                    settings.onHapticsChanged,
                )
            }
            SectionTitle("App")
            AppCard {
                MenuRow(
                    Icons.Filled.AutoAwesome,
                    "AI coach",
                    "On-device model that explains tutor moments",
                    onClick = links.onOpenAiCoach,
                )
                MenuRow(Icons.Filled.Info, "About and licences", onClick = links.onOpenAbout)
            }
            Spacer(Modifier.height(Spacing.l))
        }
    }
}

@Composable
private fun AppearanceControls(settings: MoreSettings) {
    Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text("Theme", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = mode == settings.themeMode,
                    onClick = { settings.onThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                    label = { Text(mode.label, maxLines = 1) },
                )
            }
        }
        Text("Board", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = Spacing.s))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            BoardTheme.all.forEach { theme ->
                BoardSwatch(
                    theme,
                    selected = theme == settings.boardTheme,
                    onClick = { settings.onBoardTheme(theme) },
                    Modifier.weight(1f),
                )
            }
        }
    }
}

/** A 2x2 corner of the board in the theme's colours, with its name. */
@Composable
private fun BoardSwatch(theme: BoardTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val outline = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(3.dp, outline, MaterialTheme.shapes.small)
                .padding(3.dp)
                .clip(MaterialTheme.shapes.extraSmall),
        ) {
            val rows = listOf(theme.lightSquare to theme.darkSquare, theme.darkSquare to theme.lightSquare)
            rows.forEach { (left, right) ->
                Row(Modifier.weight(1f)) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(left))
                    Box(Modifier.weight(1f).fillMaxHeight().background(right))
                }
            }
        }
        Text(
            theme.name,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Spacing.xs),
        )
    }
}

/** Licence notices required by GPL v3 and the cburnett piece set. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fullScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("About", onBack = onBack)
        Column(Modifier.readableWidth()) {
            ABOUT_PARAGRAPHS.forEach { paragraph ->
                Text(
                    paragraph,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                )
            }
        }
    }
}

private val ABOUT_PARAGRAPHS = listOf(
    "Chess Trainer is free software, licensed under the GNU General Public License v3.",
    "Chess pieces: the \"cburnett\" set by Colin M.L. Burnett, licensed GPLv2 or later, as distributed by lichess.org.",
    "Chess engine: Stockfish 19 (stockfishchess.org), licensed GPLv3. Build recipe: scripts/build-stockfish.sh.",
    "Sounds: original, generated by scripts/generate-sounds.py, licensed GPLv3.",
    "Fonts: Manrope and Inter, licensed under the SIL Open Font License 1.1 (see licenses/).",
    "Opening names: lichess-org/chess-openings, public domain (CC0).",
    "AI coach runtime: LiteRT-LM by Google, licensed Apache 2.0. Models (downloaded on request): Qwen3 by the " +
        "Qwen team, licensed Apache 2.0, converted by litert-community on Hugging Face.",
    "This app is not affiliated with Chess.com or Lichess.",
)
