package com.chesstrainer.app.feature.learn

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.chesstrainer.app.ui.components.BoardHero
import com.chesstrainer.app.ui.components.BoardThumbnail
import com.chesstrainer.app.ui.components.CoachText
import com.chesstrainer.app.ui.components.HeroLayout
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.NavRow
import com.chesstrainer.app.ui.components.PrimaryButton
import com.chesstrainer.app.ui.components.Section
import com.chesstrainer.app.ui.components.TabTitle
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.lessons.Lesson
import com.chesstrainer.lessons.LessonCatalog
import com.chesstrainer.lessons.LessonLevel
import kotlinx.coroutines.flow.first

private val ROW_PICTURE = 64.dp
private const val DONE_COLUMNS = 4

/** The next lesson in large, the open ones by level, then the finished ones to repeat. */
@Composable
fun LearnScreen(completed: Set<String>, onOpenLesson: (lessonId: String) -> Unit) {
    val (done, open) = LessonCatalog.all.partition { it.id in completed }
    val next = open.firstOrNull()
    // With everything done, the first lesson is as good as any to come back to.
    val shown = next ?: LessonCatalog.all.first()
    val scene = remember(shown) { shown.scene() }
    HeroLayout(
        title = { TabTitle("Learn", note = "${done.size} of ${LessonCatalog.all.size} done") },
        picture = { BoardHero(scene, description = "Position from the lesson ${shown.title}") },
    ) {
        LeadLesson(shown, isDone = next == null, onOpenLesson)
        LessonLevel.entries.forEach { level -> LevelSection(level, completed, next, onOpenLesson) }
        if (done.isNotEmpty()) DoneSection(done, onOpenLesson)
    }
}

@Composable
private fun LeadLesson(lesson: Lesson, isDone: Boolean, onOpen: (String) -> Unit) {
    Column(
        Modifier.padding(horizontal = Spacing.edge, vertical = Spacing.edge),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(lesson.title, style = MaterialTheme.typography.headlineSmall)
        CoachText(lesson.summary)
        PrimaryButton(
            if (isDone) "Repeat lesson" else "Start lesson",
            onClick = { onOpen(lesson.id) },
            Modifier.padding(top = Spacing.s).fillMaxWidth(),
        )
    }
}

/** The open lessons of one level, without the one already shown large; nothing when none are left. */
@Composable
private fun LevelSection(level: LessonLevel, completed: Set<String>, next: Lesson?, onOpen: (String) -> Unit) {
    val lessons = LessonCatalog.byLevel(level)
    val listed = lessons.filter { it.id !in completed && it != next }
    if (listed.isEmpty()) return
    Section(level.title, note = "${lessons.count { it.id in completed }} of ${lessons.size}") {
        listed.forEach { lesson ->
            val scene = remember(lesson) { lesson.scene() }
            NavRow(
                title = lesson.title,
                subtitle = lesson.summary,
                onClick = { onOpen(lesson.id) },
                leading = { BoardThumbnail(scene, Modifier.size(ROW_PICTURE)) },
            )
        }
    }
}

@Composable
private fun DoneSection(lessons: List<Lesson>, onOpen: (String) -> Unit) {
    Section("Done") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            lessons.chunked(DONE_COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    row.forEach { lesson -> DoneLesson(lesson, Modifier.weight(1f)) { onOpen(lesson.id) } }
                    repeat(DONE_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun DoneLesson(lesson: Lesson, modifier: Modifier, onClick: () -> Unit) {
    val scene = remember(lesson) { lesson.scene() }
    Column(
        modifier.clickable(role = Role.Button, onClickLabel = "Repeat", onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        BoardThumbnail(scene, Modifier.fillMaxWidth())
        MutedText(lesson.title, style = MaterialTheme.typography.labelSmall)
    }
}
