package com.chesstrainer.app.feature.bots

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.AppColors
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
        LazyColumn(Modifier.weight(1f)) {
            BotCatalog.all.groupBy { it.tier }.forEach { (tier, bots) ->
                item(key = tier.name) { SectionTitle(tier.label.uppercase()) }
                items(bots, key = { it.id }) { bot ->
                    BotRow(bot, isSelected = bot.id == selectedId, onClick = { selectedId = bot.id })
                }
            }
        }
        TimeControlSelector(timeControl, onSelect = { timeControlId = it?.id })
        ColorPicker(colorChoice) { colorChoice = it }
        Button(
            onClick = { onPlay(selectedId, colorChoice.resolve(), timeControl) },
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
        ) {
            Text("Play", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
private fun BotRow(bot: BotProfile, isSelected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .fillMaxWidth()
            .background(AppColors.Surface, shape)
            .border(2.dp, if (isSelected) AppColors.Accent else Color.Transparent, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialAvatar(bot.name, size = 44.dp)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(bot.name, color = AppColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(bot.tagline, color = AppColors.TextSecondary, fontSize = 13.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("${bot.rating}", color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
            Text(bot.style.label, color = AppColors.Accent, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ColorPicker(selected: ColorChoice, onSelect: (ColorChoice) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        ColorChoice.entries.forEach { choice ->
            FilterChip(
                selected = choice == selected,
                onClick = { onSelect(choice) },
                label = { Text(choice.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppColors.SurfaceRaised,
                    selectedLabelColor = AppColors.Accent,
                    labelColor = AppColors.TextSecondary,
                ),
            )
        }
    }
}
