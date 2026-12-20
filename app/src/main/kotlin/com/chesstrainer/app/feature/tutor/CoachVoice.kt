package com.chesstrainer.app.feature.tutor

import com.chesstrainer.tutor.CoachBrief

/** Puts a moment's checked facts into a coach's words; the AI coach in the app, a stand-in in tests. */
interface CoachVoice {
    /** False when nothing can be written (off, or no model downloaded); the tutor then skips asking. */
    val isAvailable: Boolean

    /** The explanation, or null when none could be written; the template explanation is shown then. */
    suspend fun explain(brief: CoachBrief): String?

    /** Frees the model's memory once nothing is being written; called when the tutor closes. */
    fun releaseSoon() = Unit

    /** No AI coach: the tutor always uses its own template explanations. */
    object None : CoachVoice {
        override val isAvailable: Boolean = false

        override suspend fun explain(brief: CoachBrief): String? = null
    }
}

/** Which kind of lesson the tutor gives; remembered between sessions. */
class TutorModeSetting(val isInDepth: () -> Boolean, val setInDepth: (Boolean) -> Unit) {
    companion object {
        /** Always the quick lesson; for tests and previews. */
        val QUICK = TutorModeSetting({ false }, {})
    }
}

/** The AI coach's explanation of one moment. Absent from the map when the template is shown. */
sealed interface AiNote {
    data object Writing : AiNote

    data class Ready(val text: String) : AiNote
}
