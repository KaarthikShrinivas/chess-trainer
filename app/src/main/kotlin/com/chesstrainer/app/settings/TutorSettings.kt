package com.chesstrainer.app.settings

import android.content.Context
import androidx.core.content.edit

/** Whether the tutor gives the quick lesson or the in-depth one (theory and training). Saved across restarts. */
class TutorSettings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var inDepth: Boolean
        get() = prefs.getBoolean(KEY_IN_DEPTH, false)
        set(value) = prefs.edit { putBoolean(KEY_IN_DEPTH, value) }

    private companion object {
        const val PREFS_NAME = "tutor_settings"
        const val KEY_IN_DEPTH = "in_depth"
    }
}
