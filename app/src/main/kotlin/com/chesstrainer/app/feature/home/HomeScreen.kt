package com.chesstrainer.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.feature.bots.BotRecord
import com.chesstrainer.app.feature.learn.nextLesson
import com.chesstrainer.app.feature.learn.scene
import com.chesstrainer.app.ui.components.BoardHero
import com.chesstrainer.app.ui.components.BoardThumbnail
import com.chesstrainer.app.ui.components.CoachText
import com.chesstrainer.app.ui.components.Hairline
import com.chesstrainer.app.ui.components.HeroLayout
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.NavRow
import com.chesstrainer.app.ui.components.PrimaryButton
import com.chesstrainer.app.ui.components.SecondaryButton
import com.chesstrainer.app.ui.components.TextLink
import com.chesstrainer.app.ui.theme.CoachType
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.game.label
import com.chesstrainer.lessons.Lesson

private val LESSON_PICTURE = 56.dp

/** Where Home can take the user. */
data class HomeActions(
    val onStory: (StoryAction) -> Unit,
    /** Starts another game set up like the last one. */
    val onPlayAgain: (BotRecord) -> Unit,
    val onChooseBot: () -> Unit,
    val onOpenLesson: (lessonId: String) -> Unit,
)

/** Home: a moment from the last game, the next game, and the next lesson. Nothing else. */
@Composable
fun HomeScreen(state: HomeUiState, completedLessons: Set<String>, actions: HomeActions) {
    val lesson = remember(state.story.lessonId, completedLessons) {
        nextLesson(completedLessons, preferredId = state.story.lessonId)
    }
    HeroLayout(picture = { BoardHero(state.story.scene, description = "Position from your last game") }) {
        Story(state.story, actions.onStory)
        Column(Modifier.padding(horizontal = Spacing.edge)) {
            Hairline()
            NextGame(state.record, actions)
            lesson?.let { LessonRow(it, actions.onOpenLesson) }
        }
    }
}

@Composable
private fun Story(story: HomeStory, onAction: (StoryAction) -> Unit) {
    Column(
        Modifier.padding(start = Spacing.edge, end = Spacing.edge, top = Spacing.edge, bottom = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        CoachText(story.headline, Modifier.semantics { heading() }, CoachType.headline)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            story.caption?.let { MutedText(it, Modifier.padding(end = Spacing.m)) }
            TextLink(story.action.label, onClick = { onAction(story.action) })
        }
    }
}

/** One tap to play the last bot again, or to pick the first one. */
@Composable
private fun NextGame(record: BotRecord?, actions: HomeActions) {
    Column(Modifier.padding(vertical = Spacing.edge), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                record?.let { "Play ${it.bot.name} again" } ?: "Play a bot",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(end = Spacing.m),
            )
            record?.scoreText?.let { MutedText(it) }
        }
        if (record == null) {
            PrimaryButton("Choose an opponent", actions.onChooseBot, Modifier.fillMaxWidth())
        } else {
            val time = record.timeControl?.label
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    if (time == null) "Play" else "Play, $time",
                    onClick = { actions.onPlayAgain(record) },
                    Modifier.weight(1f),
                )
                SecondaryButton("Change", actions.onChooseBot)
            }
        }
    }
}

@Composable
private fun LessonRow(lesson: Lesson, onOpen: (String) -> Unit) {
    val scene = remember(lesson) { lesson.scene() }
    NavRow(
        title = lesson.title,
        subtitle = "Your next lesson",
        onClick = { onOpen(lesson.id) },
        leading = { BoardThumbnail(scene, Modifier.size(LESSON_PICTURE)) },
    )
}
