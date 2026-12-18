package com.org.debrebirhan.eventpulse.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

data class AccentColorOption(
    val name: String,
    val hex: String
)

object ThemePreferences {
    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ACCENT_COLOR = "accent_color"

    val accentOptions = listOf(
        AccentColorOption("Orange", "B84700"),
        AccentColorOption("Blue", "0066FF"),
        AccentColorOption("Emerald", "10B981"),
        AccentColorOption("Purple", "8B5CF6"),
        AccentColorOption("Rose", "E11D48"),
        AccentColorOption("Amber", "D97706")
    )

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _accentColorHex = MutableStateFlow("B84700")
    val accentColorHex: StateFlow<String> = _accentColorHex.asStateFlow()

    fun init(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedMode = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
            _themeMode.value = ThemeMode.valueOf(savedMode)
            val savedAccent = prefs.getString(KEY_ACCENT_COLOR, "B84700") ?: "B84700"
            _accentColorHex.value = savedAccent
        } catch (e: Exception) {
            _themeMode.value = ThemeMode.SYSTEM
            _accentColorHex.value = "B84700"
        }
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
            _themeMode.value = mode
        } catch (e: Exception) {
            _themeMode.value = mode
        }
    }

    fun setAccentColorHex(context: Context, hex: String) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_ACCENT_COLOR, hex).apply()
            _accentColorHex.value = hex
        } catch (e: Exception) {
            _accentColorHex.value = hex
        }
    }
}
