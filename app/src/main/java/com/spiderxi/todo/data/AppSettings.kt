package com.spiderxi.todo.data

enum class SortMode(val label: String, val description: String) {
    DUE("按提醒时间", "快到期的排前面，没有日期的排在最后"),
    CREATED("按创建时间", "新创建的排前面"),
    PRIORITY("按优先级", "高优先级排前面"),
}

data class AppSettings(
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderMinutes: Int = 9 * 60,
    val calendarRemindersEnabled: Boolean = true,
    val hideDetails: Boolean = false,
    val showCompleted: Boolean = false,
    val sortMode: SortMode = SortMode.DUE,
)

data class PermissionState(
    val notifications: Boolean = false,
    val exactAlarms: Boolean = false,
    val fullScreenIntents: Boolean = false,
)

