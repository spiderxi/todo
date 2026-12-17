package com.spiderxi.todo.data

import android.content.Context

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("todo_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        dailyReminderEnabled = prefs.getBoolean(KEY_DAILY_ENABLED, true),
        dailyReminderMinutes = prefs.getInt(KEY_DAILY_MINUTES, 9 * 60),
        calendarRemindersEnabled = prefs.getBoolean(KEY_CALENDAR_ENABLED, true),
        hideDetails = prefs.getBoolean(KEY_HIDE_DETAILS, false),
        showCompleted = prefs.getBoolean(KEY_SHOW_COMPLETED, false),
        sortMode = prefs.getString(KEY_SORT_MODE, SortMode.DUE.name)
            ?.let { value -> runCatching { SortMode.valueOf(value) }.getOrNull() }
            ?: SortMode.DUE,
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_DAILY_ENABLED, settings.dailyReminderEnabled)
            .putInt(KEY_DAILY_MINUTES, settings.dailyReminderMinutes)
            .putBoolean(KEY_CALENDAR_ENABLED, settings.calendarRemindersEnabled)
            .putBoolean(KEY_HIDE_DETAILS, settings.hideDetails)
            .putBoolean(KEY_SHOW_COMPLETED, settings.showCompleted)
            .putString(KEY_SORT_MODE, settings.sortMode.name)
            .apply()
    }

    private companion object {
        const val KEY_DAILY_ENABLED = "daily_reminder_enabled"
        const val KEY_DAILY_MINUTES = "daily_reminder_minutes"
        const val KEY_CALENDAR_ENABLED = "calendar_reminders_enabled"
        const val KEY_HIDE_DETAILS = "hide_details"
        const val KEY_SHOW_COMPLETED = "show_completed"
        const val KEY_SORT_MODE = "sort_mode"
    }
}

