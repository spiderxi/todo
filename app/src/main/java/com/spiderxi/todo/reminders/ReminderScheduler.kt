package com.spiderxi.todo.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.spiderxi.todo.data.SettingsStore
import com.spiderxi.todo.data.Task
import java.time.ZonedDateTime

/**
 * Schedules exact alarms through AlarmManager. If exact-alarm access has been
 * revoked, alarms fall back to inexact delivery instead of crashing.
 */
class ReminderScheduler(
    private val context: Context,
    private val settingsStore: SettingsStore,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** Use when a reminder is created or edited: clears old normal and snooze alarms. */
    fun scheduleTaskAlarm(task: Task): Boolean {
        cancelTaskAlarms(task.id)
        return scheduleNormalTaskAlarm(task)
    }

    /** Use when refreshing existing reminders; deliberately keeps pending snoozes. */
    fun refreshTaskAlarm(task: Task): Boolean {
        cancelNormalTaskAlarm(task.id)
        return scheduleNormalTaskAlarm(task)
    }

    fun cancelTaskAlarms(taskId: Long) {
        cancelNormalTaskAlarm(taskId)
        cancelSnoozeAlarm(taskId)
    }

    fun scheduleSnooze(taskId: Long, delayMillis: Long = ReminderContract.SNOOZE_DELAY_MS) {
        val pendingIntent = broadcastPendingIntent(
            action = ReminderContract.ACTION_SNOOZE_FIRE,
            requestCode = ReminderContract.requestSnoozeAlarm(taskId),
            taskId = taskId,
        )
        setAlarmAt(System.currentTimeMillis() + delayMillis, pendingIntent)
    }

    fun cancelSnoozeAlarm(taskId: Long) {
        cancel(
            broadcastPendingIntent(
                action = ReminderContract.ACTION_SNOOZE_FIRE,
                requestCode = ReminderContract.requestSnoozeAlarm(taskId),
                taskId = taskId,
            ),
        )
    }

    fun scheduleDailyAlarm() {
        val settings = settingsStore.load()
        cancelDailyAlarm()
        if (!settings.dailyReminderEnabled) return

        val triggerAt = ReminderTime.nextDailyTriggerMillis(
            now = ZonedDateTime.now(),
            minutes = settings.dailyReminderMinutes,
        )
        setAlarmAt(
            triggerAt,
            broadcastPendingIntent(
                action = ReminderContract.ACTION_DAILY_REMINDER,
                requestCode = ReminderContract.REQUEST_DAILY_ALARM,
            ),
        )
    }

    fun scheduleTestAlarm(delayMillis: Long = 10_000L) {
        setAlarmAt(
            System.currentTimeMillis() + delayMillis,
            broadcastPendingIntent(
                action = ReminderContract.ACTION_TEST_REMINDER,
                requestCode = ReminderContract.REQUEST_TEST_ALARM,
            ),
        )
    }

    /**
     * Called after boot, time changes, app updates, and when the app resumes.
     * Pending snoozes are intentionally left alone.
     */
    fun refreshAll(tasks: List<Task>) {
        tasks.forEach { refreshTaskAlarm(it) }
        scheduleDailyAlarm()
    }

    fun cancelAllTaskAlarms(tasks: List<Task>) {
        tasks.forEach { cancelTaskAlarms(it.id) }
    }

    private fun scheduleNormalTaskAlarm(task: Task): Boolean {
        if (!settingsStore.load().calendarRemindersEnabled) return false
        val triggerAt = ReminderTime.taskTriggerMillis(task) ?: return false
        if (triggerAt <= System.currentTimeMillis()) return false
        setAlarmAt(
            triggerAt,
            broadcastPendingIntent(
                action = ReminderContract.ACTION_TASK_REMINDER,
                requestCode = ReminderContract.requestNormalAlarm(task.id),
                taskId = task.id,
            ),
        )
        return true
    }

    private fun cancelNormalTaskAlarm(taskId: Long) {
        cancel(
            broadcastPendingIntent(
                action = ReminderContract.ACTION_TASK_REMINDER,
                requestCode = ReminderContract.requestNormalAlarm(taskId),
                taskId = taskId,
            ),
        )
    }

    private fun cancelDailyAlarm() {
        cancel(
            broadcastPendingIntent(
                action = ReminderContract.ACTION_DAILY_REMINDER,
                requestCode = ReminderContract.REQUEST_DAILY_ALARM,
            ),
        )
    }

    private fun setAlarmAt(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        if (canUseExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
                return
            } catch (_: SecurityException) {
                // Permission was revoked between the check and this call.
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
        )
    }

    private fun cancel(pendingIntent: PendingIntent) {
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun broadcastPendingIntent(
        action: String,
        requestCode: Int,
        taskId: Long? = null,
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            if (taskId != null) putExtra(ReminderContract.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

