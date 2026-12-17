package com.spiderxi.todo.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.spiderxi.todo.MainActivity
import com.spiderxi.todo.R
import com.spiderxi.todo.data.Task
import com.spiderxi.todo.data.TaskPriority
import com.spiderxi.todo.util.DateUtils
import java.time.LocalDate

class NotificationHelper(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)
    private val systemManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        ensureChannels()
    }

    fun ensureChannels() {
        val alarmSound: Uri? = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            ReminderContract.CHANNEL_ID,
            "待办与日历闹钟",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "当天待办提醒和任务的日历闹钟"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 250, 600)
            setSound(alarmSound, audioAttributes)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        systemManager.createNotificationChannel(channel)
    }

    fun canPostNotifications(): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        return runtimeGranted && manager.areNotificationsEnabled()
    }

    fun showTaskReminder(task: Task) {
        if (!canPostNotifications()) return

        val dateTime = task.dueDate?.let { day ->
            DateUtils.formatDateTime(LocalDate.ofEpochDay(day), task.reminderMinutes)
        }
        val details = buildString {
            if (task.note.isNotBlank()) {
                append(task.note.trim())
                append('\n')
            }
            if (dateTime != null) {
                append("提醒时间：")
                append(dateTime)
            }
            if (task.priority == TaskPriority.HIGH) {
                if (isNotEmpty()) append('\n')
                append("优先级：高")
            }
        }.ifBlank { "点击查看待办" }

        val notification = NotificationCompat.Builder(context, ReminderContract.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title.ifBlank { "待办提醒" })
            .setContentText(task.note.ifBlank { dateTime ?: "点击查看待办" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(ContextCompat.getColor(context, R.color.ic_launcher_background))
            .setAutoCancel(true)
            .setWhen(ReminderTime.taskTriggerMillis(task) ?: System.currentTimeMillis())
            .setShowWhen(true)
            .setContentIntent(openAppPendingIntent(ReminderContract.TAB_TODO))
            .setFullScreenIntent(fullScreenPendingIntent(task.id), true)
            .addAction(
                0,
                "完成",
                taskActionPendingIntent(
                    ReminderContract.ACTION_TASK_DONE,
                    task.id,
                    ReminderContract.requestDoneAction(task.id),
                ),
            )
            .addAction(
                0,
                "稍后 10 分钟",
                taskActionPendingIntent(
                    ReminderContract.ACTION_TASK_SNOOZE,
                    task.id,
                    ReminderContract.requestSnoozeAction(task.id),
                ),
            )
            .build()

        notifySafely(ReminderContract.notificationIdForTask(task.id), notification)
    }

    fun showDailyReminder(tasks: List<Task>) {
        if (!canPostNotifications() || tasks.isEmpty()) return

        val title = if (tasks.size == 1) "今天有 1 项待办" else "今天有 ${tasks.size} 项待办"
        val preview = buildString {
            tasks.take(4).forEach { append("• ").append(it.title).append('\n') }
            if (tasks.size > 4) append("…还有 ${tasks.size - 4} 项")
        }.trim()
        val openToday = openAppPendingIntent(ReminderContract.TAB_TODO)

        val notification = NotificationCompat.Builder(context, ReminderContract.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(tasks.first().title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(ContextCompat.getColor(context, R.color.ic_launcher_background))
            .setAutoCancel(true)
            .setContentIntent(openToday)
            .addAction(0, "查看今日待办", openToday)
            .build()

        notifySafely(ReminderContract.NOTIFICATION_DAILY, notification)
    }

    fun showTestReminder() {
        if (!canPostNotifications()) return

        val openSettings = openAppPendingIntent(ReminderContract.TAB_SETTINGS)
        val notification = NotificationCompat.Builder(context, ReminderContract.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("测试提醒")
            .setContentText("日历闹钟和通知已经可以正常工作。")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("这是一条 10 秒后触发的测试提醒。如果你听到声音并看到通知，说明提醒功能已经生效。"),
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(ContextCompat.getColor(context, R.color.ic_launcher_background))
            .setAutoCancel(true)
            .setContentIntent(openSettings)
            .build()

        notifySafely(ReminderContract.NOTIFICATION_TEST, notification)
    }

    fun cancelTaskNotification(taskId: Long) {
        manager.cancel(ReminderContract.notificationIdForTask(taskId))
    }

    fun cancelTestNotification() {
        manager.cancel(ReminderContract.NOTIFICATION_TEST)
    }

    private fun notifySafely(id: Int, notification: Notification) {
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // The user can grant notification access from the settings screen.
        }
    }

    private fun openAppPendingIntent(tab: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.spiderxi.todo.action.OPEN_$tab"
            putExtra(ReminderContract.EXTRA_OPEN_TAB, tab)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val requestCode = when (tab) {
            ReminderContract.TAB_CALENDAR -> ReminderContract.REQUEST_OPEN_CALENDAR
            ReminderContract.TAB_SETTINGS -> ReminderContract.REQUEST_OPEN_SETTINGS
            else -> ReminderContract.REQUEST_OPEN_TODO
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun fullScreenPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, AlarmActivity::class.java).apply {
            putExtra(ReminderContract.EXTRA_TASK_ID, taskId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            ReminderContract.requestFullScreen(taskId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun taskActionPendingIntent(
        action: String,
        taskId: Long,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderContract.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
