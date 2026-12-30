package com.example.util

import android.content.Context

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * Lightweight UI preference storage for theme mode and balance masking.
 * Uses SharedPreferences so no Room schema migration is required.
 */
object ThemePreferenceManager {
    private const val PREFS_NAME = "finance_manager_ui_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_HIDE_BALANCE = "hide_balance"

    fun getThemeMode(context: Context): AppThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return try {
            AppThemeMode.valueOf(raw ?: AppThemeMode.SYSTEM.name)
        } catch (_: Exception) {
            AppThemeMode.SYSTEM
        }
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }

    fun isBalanceHidden(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_HIDE_BALANCE, false)
    }

    fun setBalanceHidden(context: Context, hidden: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HIDE_BALANCE, hidden)
            .apply()
    }

    fun getLanguage(context: Context, userId: String = "local_default"): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("${KEY_LANGUAGE}_$userId", null)
            ?: prefs.getString(KEY_LANGUAGE, AppLanguage.EN.name)
        return try {
            AppLanguage.valueOf(raw ?: AppLanguage.EN.name)
        } catch (_: Exception) {
            AppLanguage.EN
        }
    }

    fun setLanguage(context: Context, language: AppLanguage, userId: String = "local_default") {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("${KEY_LANGUAGE}_$userId", language.name)
            .putString(KEY_LANGUAGE, language.name)
            .apply()
    }

    private const val KEY_LANGUAGE = "app_language"
}
