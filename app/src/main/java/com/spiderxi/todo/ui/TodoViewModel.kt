package com.spiderxi.todo.ui

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spiderxi.todo.TodoApp
import com.spiderxi.todo.calendar.CalendarEventManager
import com.spiderxi.todo.data.AppSettings
import com.spiderxi.todo.data.INITIAL_GROUPS
import com.spiderxi.todo.data.PermissionState
import com.spiderxi.todo.data.SortMode
import com.spiderxi.todo.data.Task
import com.spiderxi.todo.reminders.ReminderContract
import com.spiderxi.todo.reminders.ReminderTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

enum class AppTab { TODO, CALENDAR, SETTINGS }

class TodoViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TodoApp
    private val repository = app.repository
    private val settingsStore = app.settingsStore

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks = _tasks.asStateFlow()

    private val _groups = MutableStateFlow<List<String>>(emptyList())
    val groups = _groups.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings = _settings.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionState())
    val permissions = _permissions.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppTab.TODO)
    val selectedTab = _selectedTab.asStateFlow()

    private val _selectedGroup = MutableStateFlow(INITIAL_GROUPS.first())
    val selectedGroup = _selectedGroup.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate = _selectedDate.asStateFlow()

    private val _calendarMonth = MutableStateFlow(YearMonth.now())
    val calendarMonth = _calendarMonth.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            app.dataChanges.collect { loadData() }
        }
        viewModelScope.launch { loadData() }
        refreshPermissions()
    }

    /**
     * Called from ON_RESUME. Re-loads data, refreshes permission indicators, and
     * re-arms reminders. Re-arming here also recovers alarms after a force stop.
     */
    fun onAppResumed() {
        viewModelScope.launch {
            loadData()
            refreshPermissions()
            withContext(Dispatchers.IO) {
                upgradeCalendarAlarmFlagsIfNeeded()
                app.scheduler.refreshAll(_tasks.value)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun handleIntent(intent: Intent?) {
        val tab = intent?.getStringExtra(ReminderContract.EXTRA_OPEN_TAB) ?: return
        intent.removeExtra(ReminderContract.EXTRA_OPEN_TAB)
        _selectedTab.value = when (tab) {
            ReminderContract.TAB_CALENDAR -> AppTab.CALENDAR
            ReminderContract.TAB_SETTINGS -> AppTab.SETTINGS
            else -> AppTab.TODO
        }
    }

    fun selectGroup(name: String) {
        if (name in _groups.value) _selectedGroup.value = name
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _calendarMonth.value = YearMonth.from(date)
    }

    fun goToToday() {
        val today = LocalDate.now()
        _selectedDate.value = today
        _calendarMonth.value = YearMonth.from(today)
    }

    fun shiftMonth(delta: Long) {
        val next = _calendarMonth.value.plusMonths(delta)
        _calendarMonth.value = next
        if (YearMonth.from(_selectedDate.value) != next) {
            _selectedDate.value = if (YearMonth.from(LocalDate.now()) == next) {
                LocalDate.now()
            } else {
                next.atDay(1)
            }
        }
    }

    fun saveTask(task: Task) {
        val isNew = task.id == 0L
        viewModelScope.launch {
            val (saved, calendarError) = withContext(Dispatchers.IO) {
                val previous = if (isNew) null else repository.getTask(task.id)
                val previousEventId = previous?.calendarEventId ?: task.calendarEventId
                var taskToSave = task
                var error: String? = null

                if (task.calendarEventEnabled && !task.completed) {
                    val sync = CalendarEventManager.syncEvent(
                        context = app,
                        task = task,
                        existingEventId = previousEventId,
                    )
                    if (sync.success && sync.eventId != null) {
                        taskToSave = task.copy(calendarEventId = sync.eventId)
                        if (previousEventId != null && previousEventId != sync.eventId) {
                            CalendarEventManager.deleteEvent(app, previousEventId)
                        }
                    } else {
                        CalendarEventManager.deleteEvent(app, previousEventId)
                        taskToSave = task.copy(
                            calendarEventEnabled = false,
                            calendarEventId = null,
                        )
                        error = sync.error ?: "系统日历事件创建失败"
                    }
                } else {
                    CalendarEventManager.deleteEvent(app, previousEventId)
                    taskToSave = task.copy(
                        calendarEventEnabled = false,
                        calendarEventId = null,
                    )
                }

                val savedTask = if (isNew) {
                    val newId = repository.insertTask(taskToSave)
                    taskToSave.copy(id = newId)
                } else {
                    repository.updateTask(taskToSave)
                    taskToSave
                }
                savedTask to error
            }
            withContext(Dispatchers.IO) {
                app.scheduler.scheduleTaskAlarm(saved)
            }
            val settings = _settings.value
            if (saved.hasActiveReminder()) {
                if (!settings.notificationRemindersEnabled) {
                    _messages.tryEmit("任务通知提醒已关闭，待办已保存但不会响铃")
                } else {
                    val trigger = ReminderTime.taskTriggerMillis(saved)
                    if (trigger == null || trigger <= System.currentTimeMillis()) {
                        _messages.tryEmit("提醒时间已过，待办已保存但不会响铃")
                    }
                }
            }
            if (calendarError != null) {
                _messages.tryEmit("日历事件未创建：$calendarError")
            }
            if (isNew) _messages.tryEmit("待办已添加")
            loadData()
        }
    }

    fun toggleTask(task: Task) {
        val completed = !task.completed
        viewModelScope.launch {
            var calendarError: String? = null
            withContext(Dispatchers.IO) {
                if (completed) {
                    val current = repository.getTask(task.id) ?: task
                    CalendarEventManager.deleteEvent(app, current.calendarEventId)
                    repository.updateCalendarEventId(task.id, null)
                    app.scheduler.cancelTaskAlarms(task.id)
                    app.notificationHelper.cancelTaskNotification(task.id)
                    repository.setCompleted(task.id, true)
                } else {
                    repository.setCompleted(task.id, false)
                    app.scheduler.scheduleTaskAlarm(task.copy(completed = false))
                    if (task.calendarEventEnabled) {
                        val sync = CalendarEventManager.syncEvent(
                            context = app,
                            task = task.copy(
                                completed = false,
                                completedAt = null,
                                calendarEventId = null,
                            ),
                            existingEventId = null,
                        )
                        if (sync.success && sync.eventId != null) {
                            repository.updateCalendarEventId(task.id, sync.eventId)
                        } else {
                            CalendarEventManager.deleteEvent(app, task.calendarEventId)
                            repository.updateTask(
                                task.copy(
                                    completed = false,
                                    completedAt = null,
                                    calendarEventEnabled = false,
                                    calendarEventId = null,
                                ),
                            )
                            calendarError = sync.error ?: "系统日历事件创建失败"
                        }
                    }
                }
            }
            if (calendarError != null) {
                _messages.tryEmit("日历事件未恢复：$calendarError")
            }
            loadData()
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                CalendarEventManager.deleteEvent(app, task.calendarEventId)
                repository.deleteTask(task.id)
                app.scheduler.cancelTaskAlarms(task.id)
                app.notificationHelper.cancelTaskNotification(task.id)
            }
            _messages.tryEmit("待办已删除")
            loadData()
        }
    }

    fun addGroup(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty()) return
        viewModelScope.launch {
            val added = withContext(Dispatchers.IO) { repository.addGroup(name) }
            if (added) {
                loadData()
                _selectedGroup.value = name
                _messages.tryEmit("分组已添加")
            } else {
                _messages.tryEmit("分组已存在，或名称无效")
            }
        }
    }

    fun deleteGroup(name: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.deleteGroup(name) }
            when {
                result.blockedBecauseLastGroup -> {
                    _messages.tryEmit("至少需要保留一个分组")
                }

                !result.deleted -> {
                    _messages.tryEmit("分组不存在，可能已经被删除")
                }

                else -> {
                    loadData()
                    if (_selectedGroup.value == name) {
                        _selectedGroup.value = result.fallbackGroup ?: INITIAL_GROUPS.first()
                    }
                    val fallback = result.fallbackGroup ?: INITIAL_GROUPS.first()
                    _messages.tryEmit(
                        if (result.movedTaskCount > 0) {
                            "分组已删除，${result.movedTaskCount} 项待办已移到“$fallback”"
                        } else {
                            "分组已删除"
                        },
                    )
                }
            }
        }
    }

    fun setNotificationRemindersEnabled(enabled: Boolean) {
        val next = _settings.value.copy(notificationRemindersEnabled = enabled)
        _settings.value = next
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                settingsStore.save(next)
                val currentTasks = repository.getAllTasks()
                if (enabled) {
                    currentTasks.forEach { app.scheduler.refreshTaskAlarm(it) }
                } else {
                    app.scheduler.cancelAllTaskAlarms(currentTasks)
                    currentTasks.forEach { app.notificationHelper.cancelTaskNotification(it.id) }
                }
            }
        }
    }

    fun setHideDetails(hidden: Boolean) {
        saveViewSettings(_settings.value.copy(hideDetails = hidden))
    }

    fun setShowCompleted(show: Boolean) {
        saveViewSettings(_settings.value.copy(showCompleted = show))
    }

    fun setSortMode(mode: SortMode) {
        saveViewSettings(_settings.value.copy(sortMode = mode))
    }

    fun scheduleTestAlarm() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                app.scheduler.scheduleTestAlarm()
            }
            _messages.tryEmit("已安排在 10 秒后发出测试提醒")
        }
    }

    fun refreshPermissions() {
        val context = getApplication<Application>()
        val notifications = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                )
        val exactAlarms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
        val fullScreen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            (context.getSystemService(NotificationManager::class.java))
                ?.canUseFullScreenIntent() ?: false
        } else {
            true
        }
        _permissions.value = PermissionState(
            notifications = notifications,
            exactAlarms = exactAlarms,
            fullScreenIntents = fullScreen,
            calendar = CalendarEventManager.hasPermissions(context),
        )
    }

    private fun saveViewSettings(next: AppSettings) {
        _settings.value = next
        viewModelScope.launch {
            withContext(Dispatchers.IO) { settingsStore.save(next) }
        }
    }

    private suspend fun loadData() {
        val (tasks, groups, settings) = withContext(Dispatchers.IO) {
            repository.deleteStaleCompletedTasks()
            Triple(repository.getAllTasks(), repository.getGroups(), settingsStore.load())
        }
        _tasks.value = tasks
        _groups.value = groups
        _settings.value = settings
        val selectedGroup = _selectedGroup.value
        if (selectedGroup !in groups) {
            _selectedGroup.value = groups.firstOrNull() ?: INITIAL_GROUPS.first()
        }
    }

    private fun upgradeCalendarAlarmFlagsIfNeeded() {
        if (settingsStore.isCalendarAlarmUpgradeDone()) return
        val calendarTasks = repository.getAllTasks().filter { task ->
            task.calendarEventEnabled &&
                !task.completed &&
                (task.calendarEventId ?: 0L) > 0L
        }
        if (calendarTasks.isEmpty()) {
            settingsStore.markCalendarAlarmUpgradeDone()
            return
        }
        if (!CalendarEventManager.hasPermissions(app)) return
        calendarTasks.forEach { task ->
            task.calendarEventId?.let { eventId ->
                CalendarEventManager.upgradeExistingEventAlarm(app, eventId)
            }
        }
        settingsStore.markCalendarAlarmUpgradeDone()
    }
}
