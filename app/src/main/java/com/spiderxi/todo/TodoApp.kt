package com.spiderxi.todo

import android.app.Application
import com.spiderxi.todo.data.SettingsStore
import com.spiderxi.todo.data.TodoRepository
import com.spiderxi.todo.reminders.NotificationHelper
import com.spiderxi.todo.reminders.ReminderScheduler
import kotlinx.coroutines.flow.MutableSharedFlow

class TodoApp : Application() {
    lateinit var repository: TodoRepository
        private set
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var notificationHelper: NotificationHelper
        private set
    lateinit var scheduler: ReminderScheduler
        private set

    /** Broadcasts data changes made outside the ViewModel, such as notification actions. */
    val dataChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    override fun onCreate() {
        super.onCreate()
        repository = TodoRepository(this)
        settingsStore = SettingsStore(this)
        notificationHelper = NotificationHelper(this)
        scheduler = ReminderScheduler(this, settingsStore)
        // v1.0.0 shipped a daily summary. Remove any alarm/notification that
        // may still be pending after an in-place upgrade.
        scheduler.cancelLegacyDailyReminder()
        notificationHelper.cancelLegacyDailyNotification()
    }

    fun notifyDataChanged() {
        dataChanges.tryEmit(Unit)
    }
}
