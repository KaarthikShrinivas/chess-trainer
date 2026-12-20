package com.chesstrainer.app.feature.aicoach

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.chesstrainer.app.ai.CoachModelSpec
import com.chesstrainer.app.ai.ModelState
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.StatusPill
import com.chesstrainer.app.ui.components.SwitchRow
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.app.ui.theme.Spacing

/** One model as the settings screen shows it. */
data class ModelRow(
    val spec: CoachModelSpec,
    val state: ModelState,
    val isActive: Boolean,
    val isRecommended: Boolean,
    val fitsMemory: Boolean,
)

/** What the AI coach screen shows. */
data class AiCoachScreenState(val enabled: Boolean, val models: List<ModelRow>)

/** What the player can do on the AI coach screen. */
data class AiCoachActions(
    val onBack: () -> Unit,
    val onEnabled: (Boolean) -> Unit,
    val onDownload: (CoachModelSpec) -> Unit,
    val onCancel: (CoachModelSpec) -> Unit,
    val onDelete: (CoachModelSpec) -> Unit,
    val onUse: (CoachModelSpec) -> Unit,
)

/** Turn the on-device AI coach on or off, and download, choose or delete its model. */
@Composable
fun AiCoachScreen(state: AiCoachScreenState, actions: AiCoachActions) {
    Column(Modifier.fullScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("AI coach", onBack = actions.onBack)
        Column(Modifier.readableWidth()) {
            AppCard {
                SwitchRow(
                    Icons.Filled.AutoAwesome,
                    "Use the AI coach",
                    "Explains tutor moments like a coach would",
                    state.enabled,
                    actions.onEnabled,
                )
            }
            INTRO.forEach { paragraph ->
                Text(
                    paragraph,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.xs),
                )
            }
            SectionTitle("Model")
            state.models.forEach { row ->
                ModelCard(row, actions)
                Spacer(Modifier.height(Spacing.m))
            }
        }
    }
}

@Composable
private fun ModelCard(row: ModelRow, actions: AiCoachActions) {
    AppCard {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                if (row.state is ModelState.Installed) {
                    RadioButton(selected = row.isActive, onClick = { actions.onUse(row.spec) })
                }
                Text(
                    row.spec.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (row.isRecommended) StatusPill("For this phone", ChessColors.Win)
            }
            Text(row.spec.description, style = MaterialTheme.typography.bodyMedium)
            Text(
                "Download: ${megabytes(row.spec.bytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!row.fitsMemory) {
                Text(
                    "This phone may not have enough memory for this model.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChessColors.Loss,
                )
            }
            ModelStatus(row, actions)
        }
    }
}

@Composable
private fun ModelStatus(row: ModelRow, actions: AiCoachActions) {
    when (val state = row.state) {
        is ModelState.Missing -> {
            val label = if (state.downloadedBytes > 0) "Continue download" else "Download"
            Button(onClick = { actions.onDownload(row.spec) }) { Text(label) }
        }

        is ModelState.Downloading -> {
            RookLoader(progress = state.fraction, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${megabytes(state.done)} of ${megabytes(state.total)}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { actions.onCancel(row.spec) }) { Text("Pause") }
            }
        }

        ModelState.Installed -> Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (!row.isActive) Button(onClick = { actions.onUse(row.spec) }) { Text("Use this model") }
            OutlinedButton(onClick = { actions.onDelete(row.spec) }) { Text("Delete") }
        }

        is ModelState.Failed -> {
            Text(state.message, style = MaterialTheme.typography.bodySmall, color = ChessColors.Loss)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Button(onClick = { actions.onDownload(row.spec) }) { Text("Try again") }
                if (state.downloadedBytes > 0) {
                    OutlinedButton(onClick = { actions.onDelete(row.spec) }) { Text("Discard") }
                }
            }
        }
    }
}

private fun megabytes(bytes: Long): String = "${bytes / BYTES_PER_MB} MB"

private const val BYTES_PER_MB = 1_000_000L

private val INTRO = listOf(
    "The AI coach runs entirely on your phone. Nothing about your games leaves it.",
    "Stockfish decides what is true: the best move, the lines, the threats and the clues on the board. " +
        "The AI only puts those facts into a coach's words. If it mentions any move or square the engine " +
        "did not check, its answer is thrown away and the tutor's own explanation is shown instead.",
    "The model is a one-time download, best done on Wi-Fi. It keeps downloading while you use the app; " +
        "if the app is closed, it continues from where it stopped next time you tap Download.",
)
