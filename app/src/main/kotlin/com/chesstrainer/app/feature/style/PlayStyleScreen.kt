package com.chesstrainer.app.feature.style

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.ui.components.CoachText
import com.chesstrainer.app.ui.components.Figure
import com.chesstrainer.app.ui.components.Hairline
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.PrimaryButton
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SecondaryButton
import com.chesstrainer.app.ui.components.Section
import com.chesstrainer.app.ui.components.TextLink
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.rememberCountUp
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.game.label
import com.chesstrainer.playstyle.GamePhase
import com.chesstrainer.playstyle.OpeningStat
import com.chesstrainer.playstyle.PlayStyleReport
import com.chesstrainer.playstyle.StyleMetrics
import com.chesstrainer.playstyle.TraitScore
import kotlin.math.roundToInt

/** Rough quick-analysis cost per position, for the time estimate on the button. */
private const val SECONDS_PER_POSITION = 0.35
private const val SECONDS_PER_MINUTE = 60
private const val MAX_TRAIT_SCORE = 100f

private val TRAIT_MARK = 12.dp
private val TRAIT_LINE = 2.dp

/** Share of a trait row's width for the name; the scale gets the rest. */
private const val TRAIT_NAME_SHARE = 0.42f
private val SCORE_COLUMN = 32.dp
private val PHASE_COLUMN = 76.dp

/** Play style profile: personality, traits, openings, accuracy by phase and advice. */
@Composable
fun PlayStyleScreen(viewModel: PlayStyleViewModel, onBack: () -> Unit, onOpenImport: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fullScreen()) {
        ScreenTopBar("Openings, phases and advice", onBack = onBack)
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
    Column(Modifier.padding(horizontal = Spacing.edge), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        CoachText("I need ${state.need} games where I know your side. You have ${state.have}.")
        MutedText("Play bots, or import your chess.com games.")
        PrimaryButton("Import games", onOpenImport)
    }
}

@Composable
private fun Message(text: String) {
    Text(text, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = Spacing.edge))
}

@Composable
private fun ReadyContent(state: PlayStyleUiState.Ready, viewModel: PlayStyleViewModel) {
    val report = state.report
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.readableWidth()) {
            StyleHeader(report)
            AnalysisSection(state, viewModel)
            Section("Traits") { TraitList(report.traits) }
            Section("Results") { ResultFigures(report.metrics) }
            AdviceSection("Strengths", report.strengths)
            AdviceSection("To work on", report.weaknesses)
            AdviceSection("Training tips", report.tips)
            OpeningsSection(report.metrics)
            PhaseSection(report.metrics)
            Spacer(Modifier.height(Spacing.l))
        }
    }
}

/** The player's type in large, with the coach's description of it. */
@Composable
fun StyleHeader(report: PlayStyleReport) {
    val metrics = report.metrics
    Column(
        Modifier.padding(start = Spacing.edge, end = Spacing.edge, top = Spacing.xl, bottom = Spacing.edge),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        MutedText("Your style, from ${metrics.games} games (${metrics.reviewedGames} reviewed)")
        Text(report.archetype.title, style = MaterialTheme.typography.displayMedium)
        CoachText(report.archetype.summary)
    }
}

/** Offers to analyse unreviewed games, or shows that analysis running. */
@Composable
private fun AnalysisSection(state: PlayStyleUiState.Ready, viewModel: PlayStyleViewModel) {
    val batch = state.batch
    if (state.unreviewed == 0 && batch == null && state.batchError == null) return
    Section(title = null) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            if (batch != null) {
                Text("Analysing game ${batch.game} of ${batch.games}", style = MaterialTheme.typography.bodyLarge)
                RookLoader(progress = batch.positionsDone.toFloat() / batch.positions.coerceAtLeast(1))
                TextLink("Stop", viewModel::stopAnalysis)
            } else {
                AnalysisOffer(state, viewModel::analyseUnreviewed)
            }
        }
    }
}

@Composable
private fun AnalysisOffer(state: PlayStyleUiState.Ready, onAnalyse: () -> Unit) {
    state.batchError?.let { Text("Analysis stopped: $it", color = MaterialTheme.colorScheme.error) }
    if (state.unreviewed == 0) return
    MutedText(
        "${gamesLabel(state.unreviewed)} not reviewed yet. " +
            "Analysing them adds tactics, opening and accuracy by phase.",
    )
    SecondaryButton(
        "Analyse ${gamesLabel(state.unreviewed)}, about ${estimateMinutes(state)} min",
        onAnalyse,
        Modifier.fillMaxWidth(),
    )
}

private fun estimateMinutes(state: PlayStyleUiState.Ready): Int {
    val positionsPerGame = state.report.metrics.averageLength * 2 + 1
    val seconds = state.unreviewed * positionsPerGame * SECONDS_PER_POSITION
    return (seconds / SECONDS_PER_MINUTE).roundToInt().coerceAtLeast(1)
}

/** Each trait on a 0 to 100 scale, strongest first; traits that can't be scored yet come last. */
@Composable
fun TraitList(traits: List<TraitScore>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        traits.sortedByDescending { it.score ?: -1 }.forEach { TraitRow(it) }
    }
}

@Composable
private fun TraitRow(trait: TraitScore) {
    val score = trait.score
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            trait.kind.label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(TRAIT_NAME_SHARE),
        )
        Row(Modifier.weight(1f - TRAIT_NAME_SHARE), verticalAlignment = Alignment.CenterVertically) {
            if (score == null) MutedText("Needs reviewed games") else TraitValue(score)
        }
    }
}

@Composable
private fun RowScope.TraitValue(score: Int) {
    val shown = rememberCountUp(score.toFloat())
    TraitScale(shown / MAX_TRAIT_SCORE, Modifier.weight(1f))
    Text(
        shown.roundToInt().toString(),
        style = MaterialTheme.typography.titleSmall,
        textAlign = TextAlign.End,
        modifier = Modifier.padding(start = Spacing.m).widthIn(min = SCORE_COLUMN),
    )
}

/** A thin line with a square mark at [share] of its length. */
@Composable
private fun TraitScale(share: Float, modifier: Modifier) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val mark = MaterialTheme.colorScheme.primary
    Canvas(modifier.height(TRAIT_MARK)) {
        val side = TRAIT_MARK.toPx()
        drawLine(line, Offset(0f, center.y), Offset(size.width, center.y), TRAIT_LINE.toPx())
        drawRect(mark, Offset((size.width - side) * share.coerceIn(0f, 1f), 0f), Size(side, side))
    }
}

@Composable
fun ResultFigures(metrics: StyleMetrics, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Figure("${metrics.wins}", "Won", Modifier.weight(1f))
        Figure("${metrics.draws}", "Drawn", Modifier.weight(1f))
        Figure("${metrics.losses}", "Lost", Modifier.weight(1f))
        Figure("${metrics.averageLength.roundToInt()}", "Avg moves", Modifier.weight(1f))
    }
}

@Composable
private fun OpeningsSection(metrics: StyleMetrics) {
    if (metrics.openingsAsWhite.isEmpty() && metrics.openingsAsBlack.isEmpty()) return
    Section("Openings", note = metrics.favouriteFirstMove?.let { "You like 1. $it" }) {
        OpeningList("As White", metrics.openingsAsWhite)
        OpeningList("As Black", metrics.openingsAsBlack)
    }
}

@Composable
private fun ColumnScope.OpeningList(title: String, openings: List<OpeningStat>) {
    if (openings.isEmpty()) return
    MutedText(title, Modifier.padding(top = Spacing.s, bottom = Spacing.xs))
    openings.forEach { opening ->
        TableRow {
            Text(
                opening.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = Spacing.m),
            )
            MutedText("${opening.scorePercent}% in ${gamesLabel(opening.games)}")
        }
    }
}

@Composable
private fun PhaseSection(metrics: StyleMetrics) {
    if (metrics.phaseAccuracy.isEmpty() && metrics.errorsByPhase.isEmpty()) return
    Section("By game phase") {
        TableRow {
            Spacer(Modifier.weight(1f))
            MutedText("Accuracy", Modifier.width(PHASE_COLUMN))
            MutedText("Errors", Modifier.width(PHASE_COLUMN))
        }
        GamePhase.entries.forEach { phase ->
            TableRow {
                Text(phase.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(
                    metrics.phaseAccuracy[phase]?.roundToInt()?.toString() ?: "–",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width(PHASE_COLUMN),
                )
                Text(
                    "${metrics.errorsByPhase[phase] ?: 0}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width(PHASE_COLUMN),
                )
            }
        }
    }
}

@Composable
private fun TableRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
    Hairline()
}

@Composable
private fun AdviceSection(title: String, lines: List<String>) {
    if (lines.isEmpty()) return
    Section(title) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) { lines.forEach { CoachText(it) } }
    }
}

private fun gamesLabel(count: Int): String = if (count == 1) "1 game" else "$count games"
