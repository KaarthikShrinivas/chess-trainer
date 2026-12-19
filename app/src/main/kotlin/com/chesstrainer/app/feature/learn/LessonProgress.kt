package com.chesstrainer.app.feature.learn

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Records which lessons the user finished. */
interface LessonProgressStore {
    val completed: StateFlow<Set<String>>
    fun markCompleted(lessonId: String)

    companion object {
        /** Remembers nothing; for previews and tests. */
        val NONE: LessonProgressStore = object : LessonProgressStore {
            override val completed: StateFlow<Set<String>> = MutableStateFlow(emptySet())
            override fun markCompleted(lessonId: String) = Unit
        }
    }
}

/** [LessonProgressStore] saved in shared preferences, so progress survives app restarts. */
class LessonProgress(context: Context) : LessonProgressStore {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _completed = MutableStateFlow(prefs.getStringSet(KEY_COMPLETED, emptySet()).orEmpty().toSet())

    override val completed: StateFlow<Set<String>> = _completed.asStateFlow()

    override fun markCompleted(lessonId: String) {
        _completed.update { it + lessonId }
        // Shared preferences must get a new set, never the one it returned.
        prefs.edit { putStringSet(KEY_COMPLETED, HashSet(_completed.value)) }
    }

    private companion object {
        const val PREFS_NAME = "lesson_progress"
        const val KEY_COMPLETED = "completed"
    }
}
