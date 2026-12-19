package com.chesstrainer.app.feature.bots

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.bots.BotProfile
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.model.Color as Side

/** Choose a bot, a colour and a time control, then start the game. */
@Composable
fun BotPickerScreen(onBack: () -> Unit, onPlay: (botId: String, userColor: Side, timeControl: TimeControl?) -> Unit) {
    var selectedId by rememberSaveable { mutableStateOf(BotCatalog.all.first().id) }
    var colorChoice by rememberSaveable { mutableStateOf(ColorChoice.WHITE) }
    // Saved as its id so it survives rotation; null means untimed.
    var timeControlId by rememberSaveable { mutableStateOf<String?>(null) }
    val timeControl = timeControlId?.let(TimeControl::parse)

    Column(Modifier.fullScreen()) {
        ScreenTopBar("Play bots", onBack = onBack)
        LazyColumn(Modifier.weight(1f).readableWidth()) {
            BotCatalog.all.groupBy { it.tier }.forEach { (tier, bots) ->
                item(key = tier.name) { SectionTitle(tier.label) }
                items(bots, key = { it.id }) { bot ->
                    BotRow(bot, isSelected = bot.id == selectedId, onClick = { selectedId = bot.id })
                }
            }
        }
        GameSetupPanel(
            timeControl = timeControl,
            onTimeControl = { timeControlId = it?.id },
            colorChoice = colorChoice,
            onColorChoice = { colorChoice = it },
            onPlay = { onPlay(selectedId, colorChoice.resolve(), timeControl) },
        )
    }
}

@Composable
private fun BotRow(bot: BotProfile, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
        ),
        border = if (isSelected) BorderStroke(2.dp, colors.primary) else null,
    ) {
        ListItem(
            headlineContent = { Text(bot.name, fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text(bot.tagline, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            leadingContent = { InitialAvatar(bot.name, size = 44.dp) },
            trailingContent = {
                Column(horizontalAlignment = Alignment.End) {
                    Text("${bot.rating}", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(bot.style.label, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

/** Bottom panel: time control, side and the Play button. */
@Composable
private fun GameSetupPanel(
    timeControl: TimeControl?,
    onTimeControl: (TimeControl?) -> Unit,
    colorChoice: ColorChoice,
    onColorChoice: (ColorChoice) -> Unit,
    onPlay: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge.copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0)),
    ) {
        Column(
            Modifier.readableWidth().padding(vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            TimeControlSelector(timeControl, onSelect = onTimeControl)
            ColorPicker(colorChoice, onColorChoice)
            Button(
                onClick = onPlay,
                modifier = Modifier.padding(horizontal = Spacing.l).fillMaxWidth().heightIn(min = 52.dp),
            ) {
                Text("Play", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun ColorPicker(selected: ColorChoice, onSelect: (ColorChoice) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.padding(horizontal = Spacing.l).fillMaxWidth()) {
        ColorChoice.entries.forEachIndexed { index, choice ->
            SegmentedButton(
                selected = choice == selected,
                onClick = { onSelect(choice) },
                shape = SegmentedButtonDefaults.itemShape(index, ColorChoice.entries.size),
                label = { Text(choice.label, maxLines = 1) },
            )
        }
    }
}
