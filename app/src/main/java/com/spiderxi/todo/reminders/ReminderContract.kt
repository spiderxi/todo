package com.spiderxi.todo.reminders

/** Shared identifiers for alarms, broadcasts and notifications. */
object ReminderContract {
    const val ACTION_TASK_REMINDER = "com.spiderxi.todo.action.TASK_REMINDER"
    const val ACTION_SNOOZE_FIRE = "com.spiderxi.todo.action.SNOOZE_FIRE"
    const val ACTION_TEST_REMINDER = "com.spiderxi.todo.action.TEST_REMINDER"
    const val ACTION_TASK_DONE = "com.spiderxi.todo.action.TASK_DONE"
    const val ACTION_TASK_SNOOZE = "com.spiderxi.todo.action.TASK_SNOOZE"

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_OPEN_TAB = "extra_open_tab"

    const val TAB_TODO = "todo"
    const val TAB_CALENDAR = "calendar"
    const val TAB_SETTINGS = "settings"

    const val CHANNEL_ID = "todo_reminders"

    const val NOTIFICATION_TEST = 1002

    const val REQUEST_OPEN_TODO = 701
    const val REQUEST_OPEN_CALENDAR = 702
    const val REQUEST_OPEN_SETTINGS = 703

    const val REQUEST_TEST_ALARM = 711

    // Identifiers from v1.0.0's removed daily summary. They are kept only so
    // that an upgraded install can cancel the old alarm and notification.
    const val LEGACY_ACTION_DAILY_REMINDER = "com.spiderxi.todo.action.DAILY_REMINDER"
    const val LEGACY_NOTIFICATION_DAILY = 1001
    const val LEGACY_REQUEST_DAILY_ALARM = 710

    const val SNOOZE_DELAY_MS = 10 * 60 * 1000L
    private const val TASK_BUCKET = 100_000L

    fun notificationIdForTask(taskId: Long): Int =
        2_000 + (taskId % TASK_BUCKET).toInt()

    fun requestNormalAlarm(taskId: Long): Int =
        1_000 + (taskId % TASK_BUCKET).toInt()

    fun requestSnoozeAlarm(taskId: Long): Int =
        101_000 + (taskId % TASK_BUCKET).toInt()

    fun requestDoneAction(taskId: Long): Int =
        201_000 + (taskId % TASK_BUCKET).toInt()

    fun requestSnoozeAction(taskId: Long): Int =
        301_000 + (taskId % TASK_BUCKET).toInt()

    fun requestFullScreen(taskId: Long): Int =
        401_000 + (taskId % TASK_BUCKET).toInt()
}
