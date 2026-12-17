package com.chesstrainer.app.feature.importer

import android.content.Context
import androidx.core.content.edit

/** Remembers the user's username between imports. Interface so tests need no Android. */
interface UsernameMemory {
    var username: String
}

/** [UsernameMemory] in SharedPreferences. */
class ImportSettings(context: Context) : UsernameMemory {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var username: String
        get() = prefs.getString(KEY_USERNAME, "").orEmpty()
        set(value) = prefs.edit { putString(KEY_USERNAME, value) }

    private companion object {
        const val PREFS_NAME = "import_settings"
        const val KEY_USERNAME = "username"
    }
}
