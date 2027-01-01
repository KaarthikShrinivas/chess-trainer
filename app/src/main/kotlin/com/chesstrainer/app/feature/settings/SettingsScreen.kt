package com.chesstrainer.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.settings.ThemeMode
import com.chesstrainer.app.ui.components.ChoiceRow
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.NavRow
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.Section
import com.chesstrainer.app.ui.components.SwitchRow
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.game.label
import com.chesstrainer.ui.board.BoardTheme

private val FRAME = 2.dp
private val FRAME_GAP = 4.dp

/** Current settings, and how to change them. */
data class SettingsState(
    val soundsEnabled: Boolean,
    val onSoundsChanged: (Boolean) -> Unit,
    val hapticsEnabled: Boolean,
    val onHapticsChanged: (Boolean) -> Unit,
    val themeMode: ThemeMode,
    val onThemeMode: (ThemeMode) -> Unit,
    val boardTheme: BoardTheme,
    val onBoardTheme: (BoardTheme) -> Unit,
)

@Composable
fun SettingsScreen(settings: SettingsState, onBack: () -> Unit, onOpenAbout: () -> Unit) {
    Column(Modifier.fullScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("Settings", onBack)
        Column(Modifier.readableWidth()) {
            Section("Theme") {
                ChoiceRow(ThemeMode.entries, settings.themeMode, settings.onThemeMode, label = { it.label })
            }
            Section("Board") {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    BoardTheme.all.forEach { theme ->
                        BoardSwatch(theme, theme == settings.boardTheme, Modifier.weight(1f)) {
                            settings.onBoardTheme(theme)
                        }
                    }
                }
            }
            Section(title = null) {
                SwitchRow("Sounds", "Move, capture and check", settings.soundsEnabled, settings.onSoundsChanged)
                SwitchRow("Haptics", "A light tick on every move", settings.hapticsEnabled, settings.onHapticsChanged)
                NavRow("About and licences", onOpenAbout)
            }
        }
    }
}

/** A 2 x 2 corner of the board in the theme's colours, with its name. */
@Composable
private fun BoardSwatch(theme: BoardTheme, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.selectable(selected, role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(FRAME, if (selected) colors.primary else Color.Transparent)
                .padding(FRAME_GAP),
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
            style = if (selected) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = FRAME + FRAME_GAP),
        )
    }
}

/** Licence notices required by GPL v3 and the cburnett piece set. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fullScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("About and licences", onBack)
        Column(
            Modifier.readableWidth().padding(horizontal = Spacing.edge),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) { ABOUT_PARAGRAPHS.forEach { MutedText(it) } }
    }
}

private val ABOUT_PARAGRAPHS = listOf(
    "Chess Trainer is free software, licensed under the GNU General Public License v3.",
    "Chess pieces: the \"cburnett\" set by Colin M.L. Burnett, recoloured, licensed GPLv2 or later, as distributed by lichess.org.",
    "Chess engine: Stockfish 19 (stockfishchess.org), licensed GPLv3. Build recipe: scripts/build-stockfish.sh.",
    "Sounds: original, generated by scripts/generate-sounds.py, licensed GPLv3.",
    "Fonts: Schibsted Grotesk and Newsreader, licensed under the SIL Open Font License 1.1 (see licenses/).",
    "Opening names: lichess-org/chess-openings, public domain (CC0).",
    "This app is not affiliated with Chess.com or Lichess.",
)
