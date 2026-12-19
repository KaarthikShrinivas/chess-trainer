package com.chesstrainer.app.settings

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.edit
import com.chesstrainer.ui.board.BoardTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Light or dark app theme. */
enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

/** How the app looks and feels: theme, board and haptics. Saved across restarts. */
class AppearanceSettings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _boardTheme = MutableStateFlow(BoardTheme.byId(prefs.getString(KEY_BOARD, null)))
    val boardTheme: StateFlow<BoardTheme> = _boardTheme.asStateFlow()

    private val _haptics = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS, true))
    val haptics: StateFlow<Boolean> = _haptics.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME, mode.name) }
        _themeMode.value = mode
    }

    fun setBoardTheme(theme: BoardTheme) {
        prefs.edit { putString(KEY_BOARD, theme.id) }
        _boardTheme.value = theme
    }

    fun setHaptics(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_HAPTICS, enabled) }
        _haptics.value = enabled
    }

    private fun readThemeMode(): ThemeMode {
        val saved = prefs.getString(KEY_THEME, null)
        return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.DARK
    }

    private companion object {
        const val PREFS_NAME = "appearance_settings"
        const val KEY_THEME = "theme_mode"
        const val KEY_BOARD = "board_theme"
        const val KEY_HAPTICS = "haptics"
    }
}

/** Board colours chosen in settings; screens pass it to every board they draw. */
val LocalBoardTheme = staticCompositionLocalOf { BoardTheme.Default }

/** Whether moves give a haptic tick. */
val LocalHapticsEnabled = staticCompositionLocalOf { true }
