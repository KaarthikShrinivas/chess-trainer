package com.chesstrainer.app.feature.tutor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.chesstrainer.app.ui.components.ChoiceRow
import com.chesstrainer.app.ui.components.CoachText
import com.chesstrainer.app.ui.components.Hairline
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.NavRow
import com.chesstrainer.app.ui.components.SecondaryButton
import com.chesstrainer.app.ui.components.Section
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.review.MoveClass
import com.chesstrainer.tutor.CoachNotes
import com.chesstrainer.tutor.SpotHint
import kotlinx.coroutines.flow.first

private val LESSON_MODES = listOf(false, true)

/** What the coach says, as paragraphs with the standard margins. */
@Composable
private fun CoachParagraphs(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.edge, vertical = Spacing.edge),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
        content = content,
    )
}

/** Asks for the better move, with feedback on wrong guesses and the hint. */
@Composable
internal fun QuizPanel(lesson: MomentLesson, phase: MomentPhase.Quiz) {
    val review = lesson.moment.review
    CoachParagraphs {
        CoachText("You played ${review.san} here, ${review.moveClass.withArticle()}. There was a much stronger move.")
        CoachText("Can you find it? Play it on the board.")
        phase.lastWrong?.let { VerdictText("$it is not it. Try once more.", isGood = false) }
        if (phase.hintShown) CoachText(lesson.hint)
    }
}

private fun MoveClass.withArticle(): String {
    val name = label.lowercase()
    val article = if (name.first() in "aeiou") "an" else "a"
    return "$article $name"
}

/** Why the played move was a problem and what the best move does. */
@Composable
internal fun Explanation(lesson: MomentLesson, phase: MomentPhase.Explained) {
    val notes = lesson.notes
    val bestSan = lesson.moment.best.san.first()
    CoachParagraphs {
        if (phase.solved) {
            VerdictText("Well found. $bestSan is the move.", isGood = true)
        } else {
            Text("The move was $bestSan.", style = MaterialTheme.typography.titleMedium)
        }
        notes.threat?.let { CoachText(it) }
        CoachText(notes.whatWentWrong)
        CoachText(notes.betterIdea)
    }
}

@Composable
internal fun VerdictText(text: String, isGood: Boolean) {
    val colors = MaterialTheme.colorScheme
    Text(text, color = if (isGood) colors.tertiary else colors.error, style = MaterialTheme.typography.titleMedium)
}

/** Quick lesson (the coach's notes) or in-depth lesson (theory, then training on the board). */
@Composable
internal fun LessonModeSwitch(inDepth: Boolean, onChange: (Boolean) -> Unit) {
    Section(title = null) {
        ChoiceRow(LESSON_MODES, inDepth, onChange, label = { if (it) "In depth" else "In short" })
    }
}

/** The theory behind the moment and the way into training it on the board. */
@Composable
internal fun TheorySections(lesson: MomentLesson, onTrain: () -> Unit) {
    val theory = lesson.theory
    Section(lesson.notes.guide.name) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            TheoryPart("The idea", theory.principle)
            TheoryPart("Why it works", theory.whyItWorks)
            TheoryPart("When to look for it", theory.whenToLook)
            TheoryPart("Common mistake", theory.commonMistake)
            SecondaryButton("Train this idea", onTrain, Modifier.fillMaxWidth())
            MutedText(
                "Your position again, the same idea from your other games, lesson exercises, " +
                    "then play it out against Stockfish.",
            )
        }
    }
}

@Composable
private fun TheoryPart(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        MutedText(title)
        CoachText(body)
    }
}

/** How the best move could have been found over the board: this position's clues, then the habit. */
@Composable
internal fun SpotSection(spot: SpotHint) {
    Section("How you could have spotted it") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            spot.clues.forEach { CoachText(it) }
            CoachText(spot.habit)
        }
    }
}

/** The best line with back and forward arrows; moves already on the board are strong. */
@Composable
internal fun LinePlayer(lesson: MomentLesson, phase: MomentPhase.Explained, onStep: (Int) -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Hairline()
    Row(
        Modifier.fillMaxWidth().padding(start = Spacing.edge, end = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val line = buildAnnotatedString {
            lesson.moment.best.san.forEachIndexed { index, move ->
                if (index > 0) append("  ")
                val isPlayed = index < phase.lineStep
                withStyle(if (isPlayed) SpanStyle(fontWeight = FontWeight.SemiBold) else SpanStyle(muted)) {
                    append(
                        move,
                    )
                }
            }
        }
        Text(line, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = { onStep(-1) }, enabled = phase.lineStep > 0) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous move in line")
        }
        IconButton(onClick = { onStep(1) }, enabled = phase.lineStep < lesson.lineLength) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next move in line")
        }
    }
    Hairline()
}

/** The pattern behind the moment: name, idea, how to spot it, and its lesson. */
@Composable
internal fun PatternSection(notes: CoachNotes, actions: TutorActions) {
    val guide = notes.guide
    Section(guide.name, note = patternNote(notes)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            CoachText(guide.idea)
            MutedText("Signs to look for", Modifier.padding(top = Spacing.xs))
            guide.howToSpot.forEach { CoachText(it) }
            PractiseRow(guide.lessonId, actions)
        }
    }
}

private fun patternNote(notes: CoachNotes): String = when {
    notes.guideFromOpponent -> "Your opponent's idea"
    notes.guide.isPlan -> "A plan to learn"
    else -> "A pattern to learn"
}

/** Opens the lesson for a pattern; nothing when the pattern has no lesson. */
@Composable
private fun PractiseRow(lessonId: String?, actions: TutorActions) {
    val id = lessonId ?: return
    val title = actions.lessonTitle(id) ?: return
    NavRow("Practise: $title", onClick = { actions.onOpenLesson(id) }, Modifier.padding(top = Spacing.s))
}

/** Shown after the last moment: advice on the whole game and the patterns to practise. */
@Composable
internal fun SummaryPanel(state: TutorUiState.Session, actions: TutorActions) {
    CoachParagraphs {
        Text("What to take from this game", style = MaterialTheme.typography.titleLarge)
        state.advice.forEach { CoachText(it) }
    }
    state.summary.forEach { entry ->
        Section(entry.guide.name, note = if (entry.count == 1) "Once" else "${entry.count} times") {
            CoachText(entry.guide.idea)
            PractiseRow(entry.guide.lessonId, actions)
        }
    }
}
