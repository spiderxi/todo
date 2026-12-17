package com.spiderxi.todo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiderxi.todo.data.Task
import com.spiderxi.todo.ui.editor.TaskEditorSheet
import com.spiderxi.todo.ui.screens.CalendarScreen
import com.spiderxi.todo.ui.screens.SettingsScreen
import com.spiderxi.todo.ui.screens.TodoListScreen
import com.spiderxi.todo.ui.theme.Ink
import com.spiderxi.todo.ui.theme.Lavender
import com.spiderxi.todo.ui.theme.Muted
import com.spiderxi.todo.ui.theme.Primary
import com.spiderxi.todo.ui.theme.SoftBlue
import java.time.LocalDate

@Composable
fun TodoApp(viewModel: TodoViewModel) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val calendarMonth by viewModel.calendarMonth.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var editorVisible by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var initialDate by remember { mutableStateOf<LocalDate?>(null) }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun closeEditor() {
        editorVisible = false
        editingTask = null
        initialDate = null
    }

    fun openNewTask(date: LocalDate?) {
        editingTask = null
        initialDate = date
        editorVisible = true
    }

    fun openTask(task: Task) {
        editingTask = task
        initialDate = null
        editorVisible = true
    }

    Scaffold(
        containerColor = Lavender,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomTabBar(
                selected = selectedTab,
                onSelect = viewModel::selectTab,
            )
        },
        floatingActionButton = {
            if (selectedTab != AppTab.SETTINGS) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == AppTab.CALENDAR) {
                            openNewTask(selectedDate)
                        } else {
                            openNewTask(null)
                        }
                    },
                    shape = CircleShape,
                    containerColor = Primary,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 8.dp,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "添加待办",
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                AppTab.TODO -> TodoListScreen(
                    tasks = tasks,
                    groups = groups,
                    selectedGroup = selectedGroup,
                    settings = settings,
                    permissions = permissions,
                    onGroupSelected = viewModel::selectGroup,
                    onTaskToggle = viewModel::toggleTask,
                    onTaskClick = { task -> openTask(task) },
                    onAddGroup = viewModel::addGroup,
                    onDeleteGroup = viewModel::deleteGroup,
                    onHideDetailsChange = viewModel::setHideDetails,
                    onShowCompletedChange = viewModel::setShowCompleted,
                    onSortModeChange = viewModel::setSortMode,
                    onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                    onOpenNotificationSettings = { openNotificationSettings(context) },
                )

                AppTab.CALENDAR -> CalendarScreen(
                    tasks = tasks,
                    month = calendarMonth,
                    selectedDate = selectedDate,
                    onPreviousMonth = { viewModel.shiftMonth(-1) },
                    onNextMonth = { viewModel.shiftMonth(1) },
                    onGoToToday = viewModel::goToToday,
                    onDateSelected = viewModel::selectDate,
                    onTaskToggle = viewModel::toggleTask,
                    onTaskClick = { task -> openTask(task) },
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    permissions = permissions,
                    onDailyEnabledChange = viewModel::setDailyReminderEnabled,
                    onDailyTimeChange = viewModel::setDailyReminderMinutes,
                    onCalendarEnabledChange = viewModel::setCalendarRemindersEnabled,
                    onTestAlarm = viewModel::scheduleTestAlarm,
                )
            }
        }
    }

    if (editorVisible) {
        key(editingTask?.id ?: -1L, initialDate?.toEpochDay() ?: Long.MIN_VALUE) {
            TaskEditorSheet(
                existing = editingTask,
                initialDate = initialDate,
                defaultGroup = selectedGroup,
                groups = groups,
                onDismiss = { closeEditor() },
                onSave = { task ->
                    viewModel.saveTask(task)
                    closeEditor()
                },
                onDelete = { task ->
                    viewModel.deleteTask(task)
                    closeEditor()
                },
            )
        }
    }
}

@Composable
private fun BottomTabBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
) {
    Surface(
        color = Lavender,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomTabItem(
                tab = AppTab.TODO,
                label = "待办",
                icon = Icons.Rounded.CheckCircle,
                selected = selected == AppTab.TODO,
                onClick = onSelect,
            )
            BottomTabItem(
                tab = AppTab.CALENDAR,
                label = "日历",
                icon = Icons.Rounded.CalendarMonth,
                selected = selected == AppTab.CALENDAR,
                onClick = onSelect,
            )
            BottomTabItem(
                tab = AppTab.SETTINGS,
                label = "设置",
                icon = Icons.Rounded.Settings,
                selected = selected == AppTab.SETTINGS,
                onClick = onSelect,
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    tab: AppTab,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: (AppTab) -> Unit,
) {
    val color = if (selected) Primary else Muted
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick(tab) }
            .padding(horizontal = 22.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) SoftBlue else Color.Transparent)
                .padding(horizontal = 18.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}
