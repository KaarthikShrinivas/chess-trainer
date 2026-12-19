package com.chesstrainer.lessons

import com.chesstrainer.lessons.content.advancedLessons
import com.chesstrainer.lessons.content.beginnerLessons
import com.chesstrainer.lessons.content.intermediateLessons

/** Every lesson in the app, in teaching order. */
object LessonCatalog {

    val all: List<Lesson> by lazy {
        (beginnerLessons + intermediateLessons + advancedLessons).also { lessons ->
            require(lessons.map { it.id }.toSet().size == lessons.size) { "Lesson ids must be unique" }
        }
    }

    fun byId(id: String): Lesson? = all.firstOrNull { it.id == id }

    fun byLevel(level: LessonLevel): List<Lesson> = all.filter { it.level == level }
}
