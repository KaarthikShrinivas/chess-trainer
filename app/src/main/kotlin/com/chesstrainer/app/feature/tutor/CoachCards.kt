package com.chesstrainer.app.feature.tutor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.RookThinking
import com.chesstrainer.app.ui.theme.Alpha
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.tutor.CoachNotes
import com.chesstrainer.tutor.SpotHint

private val AVATAR = 40.dp
private val AVATAR_ICON = 24.dp

/** Rounded panel that holds what the coach says. */
@Composable
internal fun CoachSurface(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
            .padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}

/** Coach avatar with the moment's headline. */
@Composable
private fun CoachHeader(headline: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(AVATAR).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(AVATAR_ICON),
            )
        }
        Column(Modifier.padding(start = Spacing.m)) {
            Text("Coach", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(headline, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** "Can you find the better move?" with feedback on wrong guesses and the hint. */
@Composable
internal fun QuizCard(lesson: MomentLesson, phase: MomentPhase.Quiz) {
    val review = lesson.moment.review
    CoachSurface {
        CoachHeader("Move ${lesson.moment.before.fullmoveNumber}: find the better move")
        Text(
            "You played ${review.san} here (${review.moveClass.label.lowercase()}). " +
                "There was a much stronger move. Can you find it?",
            style = MaterialTheme.typography.bodyLarge,
        )
        phase.lastWrong?.let {
            Text(
                "$it is not it. Try once more.",
                color = ChessColors.Loss,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (phase.hintShown) Text(lesson.hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Why the played move was a problem and what the best move does: in the AI coach's words when it has
 * written them, otherwise the tutor's own explanation (with a note while the AI coach is still writing).
 */
@Composable
internal fun ExplanationCard(lesson: MomentLesson, phase: MomentPhase.Explained, aiNote: AiNote?) {
    val notes = lesson.notes
    val bestSan = lesson.moment.best.san.first()
    CoachSurface {
        CoachHeader(notes.headline)
        if (phase.solved) {
            Text("Well found! $bestSan is the move.", color = ChessColors.Win, fontWeight = FontWeight.SemiBold)
        } else {
            Text("The move was $bestSan.", fontWeight = FontWeight.SemiBold)
        }
        when (aiNote) {
            is AiNote.Ready -> AiExplanation(aiNote.text)

            AiNote.Writing -> {
                TemplateExplanation(notes)
                AiWriting()
            }

            null -> TemplateExplanation(notes)
        }
    }
}

@Composable
private fun TemplateExplanation(notes: CoachNotes) {
    notes.threat?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = ChessColors.Loss) }
    Text(notes.whatWentWrong, style = MaterialTheme.typography.bodyLarge)
    Text(notes.betterIdea, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun AiExplanation(text: String) {
    text.split("\n\n").forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
    Text(
        "Written by the on-device AI coach from Stockfish's checked lines.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun AiWriting() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        RookThinking()
        Text(
            "The AI coach is putting this into words…",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Quick lesson (the tutor's own notes) or in-depth lesson (the AI coach explains each moment). */
@Composable
internal fun LessonModeSwitch(inDepth: Boolean, onChange: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        LESSON_MODES.forEachIndexed { index, (label, deep) ->
            SegmentedButton(
                selected = inDepth == deep,
                onClick = { onChange(deep) },
                shape = SegmentedButtonDefaults.itemShape(index, LESSON_MODES.size),
            ) { Text(label, maxLines = 1) }
        }
    }
}

private val LESSON_MODES = listOf("Quick lesson" to false, "In-depth coach" to true)

/** Shown in the in-depth lesson until a model is downloaded: the quick notes are used meanwhile. */
@Composable
internal fun AiCoachSetupCard(onOpenAiCoach: () -> Unit) {
    CoachSurface {
        Text(
            "The in-depth coach uses an AI model on your phone. Download it once to start; " +
                "until then you get the quick lesson.",
            style = MaterialTheme.typography.bodyMedium,
        )
        FilledTonalButton(onClick = onOpenAiCoach) { Text("Set up the AI coach") }
    }
}

/** How the best move could have been found over the board: this position's clues, then the habit. */
@Composable
internal fun SpotCard(spot: SpotHint) {
    CoachSurface {
        Text(
            "How you could have spotted it",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        spot.clues.forEach { clue -> Text("• $clue", style = MaterialTheme.typography.bodyMedium) }
        Text(spot.habit, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** The best line with back and forward buttons; moves already on the board are bold. */
@Composable
internal fun LinePlayer(lesson: MomentLesson, phase: MomentPhase.Explained, onStep: (Int) -> Unit) {
    val san = lesson.moment.best.san
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onStep(-1) }, enabled = phase.lineStep > 0) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous move in line")
        }
        val line = buildAnnotatedString {
            san.forEachIndexed { index, move ->
                if (index > 0) append(" ")
                val played = index < phase.lineStep
                val style = if (played) SpanStyle(fontWeight = FontWeight.Bold) else SpanStyle(color = dimText())
                withStyle(style) { append(move) }
            }
        }
        Text(line, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = { onStep(1) }, enabled = phase.lineStep < lesson.lineLength) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next move in line")
        }
    }
}

@Composable
private fun dimText() = MaterialTheme.colorScheme.onSurface.copy(alpha = Alpha.DISABLED)

/** The pattern behind the moment: name, idea, how to spot it, and its lesson. */
@Composable
internal fun PatternCard(notes: CoachNotes, actions: TutorActions) {
    val guide = notes.guide
    CoachSurface {
        Text(
            when {
                notes.guideFromOpponent -> "Your opponent's pattern"
                guide.isPlan -> "Plan to learn"
                else -> "Pattern to learn"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(guide.name, style = MaterialTheme.typography.titleMedium)
        Text(guide.idea, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Signs of this pattern",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = Spacing.s),
        )
        guide.howToSpot.forEach { tip -> Text("• $tip", style = MaterialTheme.typography.bodyMedium) }
        PractiseButton(guide.lessonId, actions)
    }
}

/** Opens the lesson for a pattern; nothing when the pattern has no lesson. */
@Composable
internal fun PractiseButton(lessonId: String?, actions: TutorActions) {
    val id = lessonId ?: return
    val title = actions.lessonTitle(id) ?: return
    FilledTonalButton(onClick = { actions.onOpenLesson(id) }) { Text("Practise: $title") }
}
