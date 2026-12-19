package com.chesstrainer.app.feature.learn

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.chesstrainer.app.ui.components.AppCard
import com.chesstrainer.app.ui.components.IconBadge
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SectionTitle
import com.chesstrainer.app.ui.components.readableWidth
import com.chesstrainer.app.ui.components.tabScreen
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.lessons.Lesson
import com.chesstrainer.lessons.LessonCatalog
import com.chesstrainer.lessons.LessonLevel

/** Lessons grouped by level, with a tick on the ones already finished. */
@Composable
fun LearnScreen(completed: Set<String>, onOpenLesson: (lessonId: String) -> Unit) {
    Column(Modifier.tabScreen().verticalScroll(rememberScrollState())) {
        ScreenTopBar("Learn")
        Column(Modifier.readableWidth()) {
            LessonLevel.entries.forEach { level ->
                val lessons = LessonCatalog.byLevel(level)
                val done = lessons.count { it.id in completed }
                SectionTitle("${level.title} · ${level.audience} · $done/${lessons.size}")
                AppCard {
                    lessons.forEach { lesson ->
                        LessonRow(lesson, level.icon, lesson.id in completed) {
                            onOpenLesson(
                                lesson.id,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonRow(lesson: Lesson, icon: ImageVector, isCompleted: Boolean, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(lesson.title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(lesson.summary) },
        leadingContent = { IconBadge(icon) },
        trailingContent = {
            if (isCompleted) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Completed", tint = ChessColors.Win)
            } else {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

private val LessonLevel.icon: ImageVector
    get() = when (this) {
        LessonLevel.BEGINNER -> Icons.Filled.School
        LessonLevel.INTERMEDIATE -> Icons.AutoMirrored.Filled.TrendingUp
        LessonLevel.ADVANCED -> Icons.Filled.EmojiEvents
    }
