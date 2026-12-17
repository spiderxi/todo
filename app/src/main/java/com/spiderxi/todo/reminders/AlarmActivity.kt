package com.spiderxi.todo.reminders

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.spiderxi.todo.TodoApp
import com.spiderxi.todo.calendar.CalendarEventManager
import com.spiderxi.todo.data.Task
import com.spiderxi.todo.data.TaskPriority
import com.spiderxi.todo.ui.theme.Danger
import com.spiderxi.todo.ui.theme.Ink
import com.spiderxi.todo.ui.theme.Lavender
import com.spiderxi.todo.ui.theme.Muted
import com.spiderxi.todo.ui.theme.Primary
import com.spiderxi.todo.ui.theme.SoftBlue
import com.spiderxi.todo.ui.theme.TodoTheme
import com.spiderxi.todo.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class AlarmActivity : ComponentActivity() {
    private val app: TodoApp get() = application as TodoApp
    private var requestedTaskId: Long = -1L
    private var task by mutableStateOf<Task?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            TodoTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Lavender),
                ) {
                    val current = task
                    if (current != null) {
                        AlarmScreen(
                            task = current,
                            onDone = { completeTask(current.id) },
                            onSnooze = { snoozeTask(current.id) },
                            onClose = { closeAlarm(current.id) },
                        )
                    }
                }
            }
        }
        loadTaskFromIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        loadTaskFromIntent(intent)
    }

    private fun loadTaskFromIntent(intent: Intent) {
        val taskId = intent.getLongExtra(ReminderContract.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) {
            finish()
            return
        }
        requestedTaskId = taskId
        task = null
        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) { app.repository.getTask(taskId) }
            if (requestedTaskId != taskId) return@launch
            if (loaded == null) {
                finish()
            } else {
                task = loaded
            }
        }
    }

    private fun completeTask(taskId: Long) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val current = app.repository.getTask(taskId)
                CalendarEventManager.deleteEvent(app, current?.calendarEventId)
                app.repository.updateCalendarEventId(taskId, null)
                app.repository.setCompleted(taskId, true)
                app.scheduler.cancelTaskAlarms(taskId)
            }
            app.notificationHelper.cancelTaskNotification(taskId)
            app.notifyDataChanged()
            finish()
        }
    }

    private fun snoozeTask(taskId: Long) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                app.scheduler.scheduleSnooze(taskId)
            }
            app.notificationHelper.cancelTaskNotification(taskId)
            finish()
        }
    }

    private fun closeAlarm(taskId: Long) {
        app.notificationHelper.cancelTaskNotification(taskId)
        finish()
    }
}

@Composable
private fun AlarmScreen(
    task: Task,
    onDone: () -> Unit,
    onSnooze: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .clipToBounds()
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SoftBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "待办通知提醒",
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                )
                Text(
                    text = "时间到了",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "关闭提醒",
                    tint = Ink,
                )
            }
        }

        Spacer(Modifier.height(34.dp))
        val minutes = task.reminderMinutes
        val timeText = if (minutes != null) DateUtils.formatTime(minutes) else "现在"
        Text(
            text = timeText,
            color = Ink,
            fontSize = 68.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 74.sp,
        )
        val dateText = task.dueDate?.let { DateUtils.formatFullDate(LocalDate.ofEpochDay(it)) }
        if (dateText != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
            )
        }

        Spacer(Modifier.height(26.dp))
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "现在要做的",
                    style = MaterialTheme.typography.labelLarge,
                    color = Primary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Ink,
                )
                if (task.note.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = task.note.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted,
                    )
                }
                if (task.priority == TaskPriority.HIGH) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = Danger,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "高优先级",
                            style = MaterialTheme.typography.labelMedium,
                            color = Danger,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(34.dp))
        Button(
            onClick = onDone,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Primary,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("完成", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSnooze,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("稍后 10 分钟", color = Primary)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "关闭提醒后，任务仍会保留在待办列表中。",
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            modifier = Modifier.padding(start = 6.dp, bottom = 12.dp),
        )
    }
}
