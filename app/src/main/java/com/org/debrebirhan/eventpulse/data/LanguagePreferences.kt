package com.org.debrebirhan.eventpulse.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

object LanguagePreferences {
    private const val PREFS_NAME = "language_prefs"
    private const val KEY_LANGUAGE = "app_language"

    private val _language = MutableStateFlow("en")
    val language: StateFlow<String> = _language.asStateFlow()

    fun init(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedLanguage = prefs.getString(KEY_LANGUAGE, "en") ?: "en"
            _language.value = savedLanguage
        } catch (e: Exception) {
            _language.value = "en"
        }
    }

    fun setLanguage(context: Context, langCode: String) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_LANGUAGE, langCode).apply()
            _language.value = langCode
        } catch (e: Exception) {
            _language.value = langCode
        }
    }
}
