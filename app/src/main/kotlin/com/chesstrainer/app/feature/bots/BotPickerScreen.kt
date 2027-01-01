package com.chesstrainer.app.feature.bots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.Hairline
import com.chesstrainer.app.ui.components.PieceTile
import com.chesstrainer.app.ui.components.PrimaryButton
import com.chesstrainer.app.ui.components.TabTitle
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.tabScreen
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.bots.BotProfile
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.game.label
import kotlinx.coroutines.flow.first
import com.chesstrainer.core.model.Color as Side

private val TILE = 58.dp
private val SETUP_WIDTH = 320.dp

/** Rows shown above the chosen bot when the list opens. */
private const val ROWS_ABOVE_SELECTION = 4

/** Strongest first, so the list climbs like the ranks of a board. */
private val LADDER: List<BotProfile> = BotCatalog.all.sortedByDescending { it.rating }

/** What the user is about to play; starts as the last bot game was set up. */
private data class GameSetup(val botId: String, val timeControl: TimeControl?, val color: ColorChoice) {
    val bot: BotProfile get() = BotCatalog.byId(botId) ?: BotCatalog.all.first()
}

/** The Play tab: choose an opponent, a time control and a side. */
@Composable
fun BotPickerScreen(last: BotRecord?, onPlay: (botId: String, userColor: Side, timeControl: TimeControl?) -> Unit) {
    // Saved as ids so the choice survives rotation; a null time control means untimed.
    var botId by rememberSaveable { mutableStateOf((last?.bot ?: BotCatalog.all.first()).id) }
    var timeControlId by rememberSaveable { mutableStateOf(last?.timeControl?.id) }
    var color by rememberSaveable { mutableStateOf(last?.userColor?.let(ColorChoice::of) ?: ColorChoice.WHITE) }
    val setup = GameSetup(botId, timeControlId?.let(TimeControl::parse), color)

    val panel: @Composable (Modifier) -> Unit = { modifier ->
        SetupPanel(
            setup,
            onTimeControl = { timeControlId = it?.id },
            onColor = { color = it },
            onPlay = { onPlay(setup.bot.id, setup.color.resolve(), setup.timeControl) },
            modifier,
        )
    }
    BoxWithConstraints(Modifier.tabScreen()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                BotLadder(botId, onSelect = { botId = it }, Modifier.weight(1f))
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.width(SETUP_WIDTH).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    panel(Modifier)
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.readableWidth()) { TabTitle("Choose an opponent") }
                BotLadder(botId, onSelect = { botId = it }, Modifier.weight(1f).readableWidth())
                Hairline()
                panel(Modifier.readableWidth())
            }
        }
    }
}

/** One file of a chess board with a bot on every square. */
@Composable
private fun BotLadder(selectedId: String, onSelect: (String) -> Unit, modifier: Modifier) {
    val start = remember { (LADDER.indexOfFirst { it.id == selectedId } - ROWS_ABOVE_SELECTION).coerceAtLeast(0) }
    LazyColumn(modifier, state = rememberLazyListState(initialFirstVisibleItemIndex = start)) {
        itemsIndexed(LADDER, key = { _, bot -> bot.id }) { index, bot ->
            BotRow(bot, isDarkSquare = index % 2 == 1, isSelected = bot.id == selectedId) { onSelect(bot.id) }
        }
    }
}

@Composable
private fun BotRow(bot: BotProfile, isDarkSquare: Boolean, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ink = if (isSelected) colors.onPrimary else colors.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick),
    ) {
        // The square grows with the row at large font sizes, so the file stays unbroken.
        PieceTile(bot.emblem, isDarkSquare, size = TILE, Modifier.width(TILE).fillMaxHeight())
        Column(Modifier.weight(1f).background(if (isSelected) colors.primary else Color.Transparent)) {
            Row(
                Modifier.weight(1f).heightIn(min = TILE).padding(
                    start = Spacing.l,
                    end = Spacing.edge,
                    top = Spacing.s,
                    bottom = Spacing.s,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(bot.name, style = MaterialTheme.typography.titleSmall, color = ink)
                    Text(
                        bot.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) ink else colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    "${bot.rating}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ink,
                    modifier = Modifier.padding(start = Spacing.s),
                )
            }
            if (!isSelected) Hairline()
        }
    }
}

/** Time, side and the Play button. */
@Composable
private fun SetupPanel(
    setup: GameSetup,
    onTimeControl: (TimeControl?) -> Unit,
    onColor: (ColorChoice) -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier.padding(horizontal = Spacing.edge, vertical = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TimeControlSetting(setup.timeControl, onTimeControl)
            ColorSetting(setup.color, onColor)
        }
        PrimaryButton("Play ${setup.bot.name}", onPlay, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ColorSetting(selected: ColorChoice, onSelect: (ColorChoice) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        SettingButton("You play", selected.label) { isOpen = true }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            ColorChoice.entries.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.label, style = MaterialTheme.typography.bodyLarge) },
                    onClick = {
                        onSelect(choice)
                        isOpen = false
                    },
                )
            }
        }
    }
}
