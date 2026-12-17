package com.spiderxi.todo.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.spiderxi.todo.TodoApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as TodoApp
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleIntent(app, intent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleIntent(app: TodoApp, intent: Intent) {
        when (intent.action) {
            ReminderContract.ACTION_TASK_REMINDER,
            ReminderContract.ACTION_SNOOZE_FIRE
            -> showTask(app, intent)

            ReminderContract.ACTION_DAILY_REMINDER -> {
                val settings = app.settingsStore.load()
                if (!settings.dailyReminderEnabled) return
                val today = LocalDate.now().toEpochDay()
                val tasks = app.repository.getTasksDueOn(today).filter { !it.completed }
                app.notificationHelper.showDailyReminder(tasks)
                app.scheduler.scheduleDailyAlarm()
            }

            ReminderContract.ACTION_TEST_REMINDER -> {
                app.notificationHelper.showTestReminder()
            }

            ReminderContract.ACTION_TASK_DONE -> {
                val taskId = intent.getLongExtra(ReminderContract.EXTRA_TASK_ID, -1L)
                if (taskId <= 0L) return
                app.repository.setCompleted(taskId, true)
                app.scheduler.cancelTaskAlarms(taskId)
                app.notificationHelper.cancelTaskNotification(taskId)
                app.notifyDataChanged()
            }

            ReminderContract.ACTION_TASK_SNOOZE -> {
                val taskId = intent.getLongExtra(ReminderContract.EXTRA_TASK_ID, -1L)
                if (taskId <= 0L) return
                app.notificationHelper.cancelTaskNotification(taskId)
                app.scheduler.scheduleSnooze(taskId)
            }
        }
    }

    private fun showTask(app: TodoApp, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderContract.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return
        val settings = app.settingsStore.load()
        if (!settings.calendarRemindersEnabled) {
            app.notificationHelper.cancelTaskNotification(taskId)
            return
        }
        val task = app.repository.getTask(taskId)
        if (task == null || !task.hasActiveReminder()) {
            app.notificationHelper.cancelTaskNotification(taskId)
            app.scheduler.cancelTaskAlarms(taskId)
            return
        }
        app.notificationHelper.showTaskReminder(task)
    }
}
