package com.spiderxi.todo.data

import android.content.Context

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("todo_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        notificationRemindersEnabled = prefs.getBoolean(KEY_NOTIFICATION_ENABLED, true),
        hideDetails = prefs.getBoolean(KEY_HIDE_DETAILS, false),
        showCompleted = prefs.getBoolean(KEY_SHOW_COMPLETED, false),
        sortMode = prefs.getString(KEY_SORT_MODE, SortMode.DUE.name)
            ?.let { value -> runCatching { SortMode.valueOf(value) }.getOrNull() }
            ?: SortMode.DUE,
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_NOTIFICATION_ENABLED, settings.notificationRemindersEnabled)
            .putBoolean(KEY_HIDE_DETAILS, settings.hideDetails)
            .putBoolean(KEY_SHOW_COMPLETED, settings.showCompleted)
            .putString(KEY_SORT_MODE, settings.sortMode.name)
            .apply()
    }

    fun isCalendarAlarmUpgradeDone(): Boolean =
        prefs.getBoolean(KEY_CALENDAR_ALARM_UPGRADE_DONE, false)

    fun markCalendarAlarmUpgradeDone() {
        prefs.edit().putBoolean(KEY_CALENDAR_ALARM_UPGRADE_DONE, true).apply()
    }

    private companion object {
        const val KEY_NOTIFICATION_ENABLED = "notification_reminders_enabled"
        const val KEY_HIDE_DETAILS = "hide_details"
        const val KEY_SHOW_COMPLETED = "show_completed"
        const val KEY_SORT_MODE = "sort_mode"
        const val KEY_CALENDAR_ALARM_UPGRADE_DONE = "calendar_alarm_upgrade_done"
    }
}
