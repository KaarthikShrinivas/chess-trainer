package com.chesstrainer.app.feature.style

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.rememberCountUp
import com.chesstrainer.playstyle.GamePhase
import com.chesstrainer.playstyle.OpeningStat
import com.chesstrainer.playstyle.PlayStyleReport
import com.chesstrainer.playstyle.StyleMetrics
import com.chesstrainer.playstyle.TraitScore
import kotlin.math.roundToInt

/** Keeps text and bars readable on tablets and in landscape. */

/** Rough quick-analysis cost per position, for the time estimate on the button. */
private const val SECONDS_PER_POSITION = 0.35
private const val SECONDS_PER_MINUTE = 60

/** Play style profile: personality, traits, openings, accuracy by phase and advice. */
@Composable
fun PlayStyleScreen(viewModel: PlayStyleViewModel, onBack: () -> Unit, onOpenImport: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fullScreen()) {
        ScreenTopBar("Play style", onBack = onBack)
        when (val current = state) {
            PlayStyleUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RookLoader(progress = null, modifier = Modifier.padding(horizontal = 48.dp))
            }

            is PlayStyleUiState.NotEnoughGames -> NotEnoughGames(current, onOpenImport)

            is PlayStyleUiState.Failed -> Message(current.message)

            is PlayStyleUiState.Ready -> ReadyContent(current, viewModel)
        }
    }
}

@Composable
private fun NotEnoughGames(state: PlayStyleUiState.NotEnoughGames, onOpenImport: () -> Unit) {
    Column(Modifier.padding(16.dp)) {
        Text(
            "Your play style profile needs ${state.need} games where we know your side. You have ${state.have}.",
            color = MaterialTheme.colorScheme.onSurface,
        )
        LinearProgressIndicator(
            progress = { state.have.toFloat() / state.need },
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            "Play bots, or import your chess.com games.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onOpenImport) { Text("Import games", color = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun Message(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
}

@Composable
private fun ReadyContent(state: PlayStyleUiState.Ready, viewModel: PlayStyleViewModel) {
    val report = state.report
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.readableWidth()) {
            PersonalityCard(report)
            AnalysisCard(state, viewModel)
            SectionTitle("Traits")
            AppCard { Column(Modifier.padding(12.dp)) { report.traits.forEach { TraitBar(it) } } }
            SectionTitle("Results")
            ResultsCard(report.metrics)
            OpeningsSection(report.metrics)
            PhaseSection(report.metrics)
            AdviceSection("STRENGTHS", report.strengths)
            AdviceSection("TO WORK ON", report.weaknesses)
            AdviceSection("TRAINING TIPS", report.tips)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PersonalityCard(report: PlayStyleReport) {
    AppCard(Modifier.padding(top = 4.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(
                report.archetype.title,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                report.archetype.summary,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 6.dp),
            )
            val m = report.metrics
            Text(
                "Based on ${m.games} games, ${m.reviewedGames} with an engine review.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** Offers to analyse unreviewed games, or shows that analysis running. */
@Composable
private fun AnalysisCard(state: PlayStyleUiState.Ready, viewModel: PlayStyleViewModel) {
    val batch = state.batch
    if (state.unreviewed == 0 && batch == null && state.batchError == null) return
    Spacer(Modifier.height(12.dp))
    AppCard {
        Column(Modifier.padding(12.dp)) {
            when {
                batch != null -> {
                    Text(
                        "Analysing game ${batch.game} of ${batch.games}...",
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    RookLoader(
                        progress = batch.positionsDone.toFloat() / batch.positions.coerceAtLeast(1),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    TextButton(onClick = viewModel::stopAnalysis) {
                        Text(
                            "Stop",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                else -> {
                    state.batchError?.let {
                        Text(
                            "Analysis stopped: $it",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (state.unreviewed > 0) {
                        Text(
                            "${state.unreviewed} games have no engine review. Analysing them adds Tactics, Opening and accuracy by phase.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(
                            onClick = viewModel::analyseUnreviewed,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        ) { Text("Analyse ${state.unreviewed} games (about ${estimateMinutes(state)} min)") }
                    }
                }
            }
        }
    }
}

private fun estimateMinutes(state: PlayStyleUiState.Ready): Int {
    val positionsPerGame = state.report.metrics.averageLength * 2 + 1
    val seconds = state.unreviewed * positionsPerGame * SECONDS_PER_POSITION
    return (seconds / SECONDS_PER_MINUTE).roundToInt().coerceAtLeast(1)
}

/** Label and score on one line, bar below: nothing truncates at large font sizes. */
@Composable
private fun TraitBar(trait: TraitScore) {
    val score = trait.score
    val shown = rememberCountUp(score?.toFloat() ?: 0f)
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                trait.kind.label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                score?.let { shown.roundToInt().toString() } ?: "Needs reviewed games",
                color = if (score ==
                    null
                ) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontWeight = if (score == null) FontWeight.Normal else FontWeight.Bold,
                style = if (score == null) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
            )
        }
        Box(
            Modifier.fillMaxWidth().padding(top = 4.dp).height(8.dp).background(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.shapes.extraSmall,
            ),
        ) {
            if (score != null) {
                Box(
                    Modifier.fillMaxWidth(shown / 100f).height(8.dp).background(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.shapes.extraSmall,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ResultsCard(m: StyleMetrics) {
    AppCard {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat("Won", "${m.wins}")
            Stat("Drawn", "${m.draws}")
            Stat("Lost", "${m.losses}")
            Stat("Avg moves", "${m.averageLength.roundToInt()}")
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun OpeningsSection(m: StyleMetrics) {
    if (m.openingsAsWhite.isEmpty() && m.openingsAsBlack.isEmpty()) return
    SectionTitle("Openings")
    AppCard {
        Column(Modifier.padding(12.dp)) {
            m.favouriteFirstMove?.let {
                Text(
                    "Favourite first move: 1. $it",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            OpeningList("As White", m.openingsAsWhite)
            OpeningList("As Black", m.openingsAsBlack)
        }
    }
}

@Composable
private fun OpeningList(title: String, openings: List<OpeningStat>) {
    if (openings.isEmpty()) return
    Text(
        title,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp),
    )
    openings.forEach { opening ->
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            Text(
                opening.name,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${gamesLabel(opening.games)} · ${opening.scorePercent}%",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PhaseSection(m: StyleMetrics) {
    if (m.phaseAccuracy.isEmpty() && m.errorsByPhase.isEmpty()) return
    SectionTitle("By game phase")
    AppCard {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text("", modifier = Modifier.weight(1f))
                Text(
                    "Accuracy",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(72.dp),
                )
                Text(
                    "Errors",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(56.dp),
                )
            }
            GamePhase.entries.forEach { phase ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(
                        phase.label,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        m.phaseAccuracy[phase]?.roundToInt()?.toString() ?: "--",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.width(72.dp),
                    )
                    Text(
                        "${m.errorsByPhase[phase] ?: 0}",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.width(56.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AdviceSection(title: String, lines: List<String>) {
    if (lines.isEmpty()) return
    SectionTitle(title)
    AppCard {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            lines.forEach {
                Text(
                    "• $it",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

private fun gamesLabel(count: Int): String = if (count == 1) "1 game" else "$count games"
