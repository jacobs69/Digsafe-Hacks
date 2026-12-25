package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val labelKey: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val shortBadge: String
) {
    EN("en", "English", "English", "EN"),
    HI("hi", "हिन्दी", "Hindi", "हि"),
    MR("mr", "मराठी", "Marathi", "म"),
    GU("gu", "ગુજરાતી", "Gujarati", "ગુ"),
    TA("ta", "தமிழ்", "Tamil", "த");

    companion object {
        fun safeFrom(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name) }
            ?: ThemeMode.DARK
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _language = MutableStateFlow(
        AppLanguage.safeFrom(prefs.getString(KEY_LANGUAGE, AppLanguage.EN.code))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _hasSelectedLanguage = MutableStateFlow(
        prefs.getBoolean(KEY_LANGUAGE_SELECTED, false)
    )
    val hasSelectedLanguage: StateFlow<Boolean> = _hasSelectedLanguage.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        _hasSelectedLanguage.value = true
        prefs.edit()
            .putString(KEY_LANGUAGE, lang.code)
            .putBoolean(KEY_LANGUAGE_SELECTED, true)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "digsafe_user_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_LANGUAGE_SELECTED = "has_selected_language"
    }
}

val LocalIsDarkTheme = compositionLocalOf { false }
