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
import com.spiderxi.todo.data.AppSettings
import com.spiderxi.todo.data.FALLBACK_GROUP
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

    private val _selectedGroup = MutableStateFlow(FALLBACK_GROUP)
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
            val saved = withContext(Dispatchers.IO) {
                if (isNew) {
                    val newId = repository.insertTask(task)
                    task.copy(id = newId)
                } else {
                    repository.updateTask(task)
                    task
                }
            }
            withContext(Dispatchers.IO) {
                app.scheduler.scheduleTaskAlarm(saved)
            }
            val settings = _settings.value
            if (saved.hasActiveReminder()) {
                if (!settings.calendarRemindersEnabled) {
                    _messages.tryEmit("日历任务提醒已关闭，待办已保存但不会响铃")
                } else {
                    val trigger = ReminderTime.taskTriggerMillis(saved)
                    if (trigger == null || trigger <= System.currentTimeMillis()) {
                        _messages.tryEmit("提醒时间已过，待办已保存但不会响铃")
                    }
                }
            }
            if (isNew) _messages.tryEmit("待办已添加")
            loadData()
        }
    }

    fun toggleTask(task: Task) {
        val completed = !task.completed
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.setCompleted(task.id, completed)
                if (completed) {
                    app.scheduler.cancelTaskAlarms(task.id)
                    app.notificationHelper.cancelTaskNotification(task.id)
                } else {
                    app.scheduler.scheduleTaskAlarm(task.copy(completed = false))
                }
            }
            loadData()
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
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
            val deleted = withContext(Dispatchers.IO) { repository.deleteGroup(name) }
            if (deleted) {
                loadData()
                if (_selectedGroup.value == name) _selectedGroup.value = FALLBACK_GROUP
                _messages.tryEmit("分组已删除，原有待办已移到“$FALLBACK_GROUP”")
            } else {
                _messages.tryEmit("默认分组不能删除")
            }
        }
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        val next = _settings.value.copy(dailyReminderEnabled = enabled)
        _settings.value = next
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                settingsStore.save(next)
                app.scheduler.scheduleDailyAlarm()
            }
        }
    }

    fun setDailyReminderMinutes(minutes: Int) {
        val next = _settings.value.copy(dailyReminderMinutes = minutes)
        _settings.value = next
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                settingsStore.save(next)
                app.scheduler.scheduleDailyAlarm()
            }
        }
    }

    fun setCalendarRemindersEnabled(enabled: Boolean) {
        val next = _settings.value.copy(calendarRemindersEnabled = enabled)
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
            Triple(repository.getAllTasks(), repository.getGroups(), settingsStore.load())
        }
        _tasks.value = tasks
        _groups.value = groups
        _settings.value = settings
        val selectedGroup = _selectedGroup.value
        if (selectedGroup !in groups) {
            _selectedGroup.value = groups.firstOrNull() ?: FALLBACK_GROUP
        }
    }
}

