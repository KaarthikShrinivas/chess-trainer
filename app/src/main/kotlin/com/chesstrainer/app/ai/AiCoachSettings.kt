package com.chesstrainer.app.ai

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether the tutor uses the AI coach, and with which model. Saved across restarts. */
class AiCoachSettings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, true))

    /** On by default: it only takes effect once a model is downloaded. */
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _modelId = MutableStateFlow(prefs.getString(KEY_MODEL, null))

    /** The model the coach uses; null until the player downloads one. */
    val modelId: StateFlow<String?> = _modelId.asStateFlow()

    private val _inDepthTutor = MutableStateFlow(prefs.getBoolean(KEY_IN_DEPTH, false))

    /** True when the tutor gives the in-depth lesson with the AI coach; false for the quick lesson. */
    val inDepthTutor: StateFlow<Boolean> = _inDepthTutor.asStateFlow()

    fun setInDepthTutor(inDepth: Boolean) {
        prefs.edit { putBoolean(KEY_IN_DEPTH, inDepth) }
        _inDepthTutor.value = inDepth
    }

    fun setEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ENABLED, enabled) }
        _enabled.value = enabled
    }

    fun setModel(id: String?) {
        prefs.edit { putString(KEY_MODEL, id) }
        _modelId.value = id
    }

    private companion object {
        const val PREFS_NAME = "ai_coach_settings"
        const val KEY_ENABLED = "enabled"
        const val KEY_MODEL = "model_id"
        const val KEY_IN_DEPTH = "in_depth_tutor"
    }
}
