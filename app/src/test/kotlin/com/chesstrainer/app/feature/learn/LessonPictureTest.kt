package com.chesstrainer.app.feature.learn

import com.chesstrainer.lessons.LessonCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LessonPictureTest {

    private val lessons = LessonCatalog.all

    @Test
    fun everyLessonPictureShowsPieces() {
        lessons.forEach { lesson ->
            val scene = lesson.scene()
            assertTrue(scene.focus.any { scene.position.pieceAt(it) != null }, lesson.title)
        }
    }

    @Test
    fun nextLessonPrefersTheSuggestedOneWhileItIsOpen() {
        val suggested = lessons.last()
        assertEquals(lessons.first(), nextLesson(emptySet()))
        assertEquals(suggested, nextLesson(emptySet(), suggested.id))
        assertEquals(lessons.first(), nextLesson(setOf(suggested.id), suggested.id))
        assertNotNull(nextLesson(emptySet(), preferredId = "unknown"))
        assertNull(nextLesson(lessons.map { it.id }.toSet()))
    }
}
