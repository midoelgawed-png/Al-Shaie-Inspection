package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _hasSelectedLanguage = MutableStateFlow(prefs.getBoolean(KEY_LANG_SELECTED, false))
    val hasSelectedLanguage: StateFlow<Boolean> = _hasSelectedLanguage.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.ARABIC.code)))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.code)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _lastBackupTime = MutableStateFlow(prefs.getLong(KEY_LAST_BACKUP, 0L))
    val lastBackupTime: StateFlow<Long> = _lastBackupTime.asStateFlow()

    private val _reminderIntervalDays = MutableStateFlow(prefs.getInt(KEY_REMINDER_DAYS, 7))
    val reminderIntervalDays: StateFlow<Int> = _reminderIntervalDays.asStateFlow()

    fun setLanguage(lang: AppLanguage, markSelected: Boolean = true) {
        prefs.edit()
            .putString(KEY_LANGUAGE, lang.code)
            .apply {
                if (markSelected) putBoolean(KEY_LANG_SELECTED, true)
            }
            .apply()
        _language.value = lang
        if (markSelected) _hasSelectedLanguage.value = true
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
        _themeMode.value = mode
    }

    fun setLastBackupTime(timestamp: Long) {
        prefs.edit().putLong(KEY_LAST_BACKUP, timestamp).apply()
        _lastBackupTime.value = timestamp
    }

    fun setReminderIntervalDays(days: Int) {
        prefs.edit().putInt(KEY_REMINDER_DAYS, days).apply()
        _reminderIntervalDays.value = days
    }

    fun isBackupReminderDue(totalReports: Int): Boolean {
        if (totalReports == 0) return false
        val days = _reminderIntervalDays.value
        if (days <= 0) return false
        val last = _lastBackupTime.value
        if (last == 0L) return true
        val elapsedMs = System.currentTimeMillis() - last
        return elapsedMs >= days * 86_400_000L
    }

    fun isMasterDataSeeded(): Boolean = prefs.getBoolean(KEY_MASTER_DATA_SEEDED, false)

    fun markMasterDataSeeded() {
        prefs.edit().putBoolean(KEY_MASTER_DATA_SEEDED, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "shaie_inspection_prefs"
        private const val KEY_LANG_SELECTED = "lang_selected"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LAST_BACKUP = "last_backup_time"
        private const val KEY_REMINDER_DAYS = "backup_reminder_days"
        private const val KEY_MASTER_DATA_SEEDED = "master_data_seeded_v1"
    }
}
