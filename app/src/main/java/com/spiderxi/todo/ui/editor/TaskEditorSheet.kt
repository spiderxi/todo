package com.spiderxi.todo.ui.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spiderxi.todo.calendar.CalendarEventManager
import com.spiderxi.todo.data.INITIAL_GROUPS
import com.spiderxi.todo.data.Task
import com.spiderxi.todo.data.TaskPriority
import com.spiderxi.todo.ui.components.GroupChip
import com.spiderxi.todo.ui.theme.Danger
import com.spiderxi.todo.ui.theme.Hairline
import com.spiderxi.todo.ui.theme.Ink
import com.spiderxi.todo.ui.theme.Muted
import com.spiderxi.todo.ui.theme.Primary
import com.spiderxi.todo.util.DateUtils
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

private fun LocalDate.atMinutes(minutes: Int): LocalDateTime = atTime(
    LocalTime.of(
        minutes.coerceIn(0, 24 * 60 - 1) / 60,
        minutes.coerceIn(0, 24 * 60 - 1) % 60,
    ),
)

private fun isFutureAt(
    date: LocalDate?,
    minutes: Int?,
    now: LocalDateTime,
): Boolean = date != null && minutes != null && date.atMinutes(minutes).isAfter(now)

private fun nextFutureDateTime(now: LocalDateTime): Pair<LocalDate, Int> {
    val nextHour = now.plusHours(1).withMinute(0).withSecond(0).withNano(0)
    return if (nextHour.toLocalDate() == now.toLocalDate()) {
        now.toLocalDate() to nextHour.hour * 60
    } else {
        now.toLocalDate().plusDays(1) to 9 * 60
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    existing: Task?,
    initialDate: LocalDate?,
    defaultGroup: String,
    groups: List<String>,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit,
    onDelete: (Task) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var group by remember {
        mutableStateOf(
            existing?.group?.takeIf { it in groups }
                ?: defaultGroup.takeIf { it in groups }
                ?: groups.firstOrNull()
                ?: INITIAL_GROUPS.first(),
        )
    }
    var dueDate by remember {
        mutableStateOf(
            existing?.dueDate?.let { LocalDate.ofEpochDay(it) } ?: initialDate,
        )
    }
    var reminderEnabled by remember {
        mutableStateOf(existing?.let { it.reminderEnabled && !it.completed } == true)
    }
    var reminderMinutes by remember {
        mutableIntStateOf(existing?.reminderMinutes ?: (9 * 60))
    }
    var calendarEventEnabled by remember {
        mutableStateOf(existing?.let { it.calendarEventEnabled && !it.completed } == true)
    }
    var calendarEventDate by remember {
        mutableStateOf(
            existing?.calendarEventDate?.let { LocalDate.ofEpochDay(it) },
        )
    }
    var calendarEventMinutes by remember {
        mutableIntStateOf(existing?.calendarEventMinutes ?: (9 * 60))
    }
    var calendarPermissionGranted by remember {
        mutableStateOf(CalendarEventManager.hasPermissions(context))
    }
    var calendarPermissionError by remember { mutableStateOf(false) }
    var priority by remember { mutableStateOf(existing?.priority ?: TaskPriority.NORMAL) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showCalendarDatePicker by remember { mutableStateOf(false) }
    var showCalendarTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val reminderLocked = existing?.completed == true
    val now = LocalDateTime.now()
    val reminderInPast = reminderEnabled && !isFutureAt(dueDate, reminderMinutes, now)
    val calendarEventInPast = calendarEventEnabled &&
        calendarEventDate != null &&
        !isFutureAt(calendarEventDate, calendarEventMinutes, now)
    val calendarPermissionMissing = calendarEventEnabled && !calendarPermissionGranted
    val calendarEventMissingField = calendarEventEnabled && calendarEventDate == null
    val canSave = title.isNotBlank() &&
        !calendarPermissionMissing &&
        !calendarEventMissingField

    fun enableReminder() {
        val localNow = LocalDateTime.now()
        if (!isFutureAt(dueDate, reminderMinutes, localNow)) {
            val (date, minutes) = nextFutureDateTime(localNow)
            dueDate = date
            reminderMinutes = minutes
        }
        reminderEnabled = true
    }

    fun enableCalendarEvent() {
        val localNow = LocalDateTime.now()
        val (date, minutes) = when {
            isFutureAt(calendarEventDate, calendarEventMinutes, localNow) ->
                requireNotNull(calendarEventDate) to calendarEventMinutes

            isFutureAt(dueDate, reminderMinutes, localNow) ->
                requireNotNull(dueDate) to requireNotNull(reminderMinutes)

            else -> nextFutureDateTime(localNow)
        }
        calendarEventDate = date
        calendarEventMinutes = minutes
        calendarEventEnabled = true
        calendarPermissionError = false
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = CalendarEventManager.requiredPermissions()
            .all { permission -> result[permission] == true }
        calendarPermissionGranted = granted
        if (granted) {
            enableCalendarEvent()
        } else {
            calendarPermissionError = true
        }
    }

    fun dismissThen(action: () -> Unit) {
        scope.launch {
            sheetState.hide()
            action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(top = 16.dp, bottom = 24.dp),
        ) {
            Text(
                text = if (existing == null) "准备做什么？" else "编辑待办",
                style = MaterialTheme.typography.titleLarge,
                color = Ink,
            )
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("标题") },
                placeholder = { Text("例如：剪短发") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("描述（可选）") },
                placeholder = { Text("记录一些细节") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(18.dp))
            Text(
                text = "分组",
                style = MaterialTheme.typography.labelLarge,
                color = Muted,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                groups.forEach { name ->
                    GroupChip(
                        name = name,
                        selected = group == name,
                        onClick = { group = name },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Event,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "待办日期",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = dueDate?.let { DateUtils.formatFullDate(it) } ?: "未设置",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (dueDate != null) Primary else Muted,
                    )
                    if (dueDate != null) {
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = {
                                dueDate = null
                                reminderEnabled = false
                            },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "清除日期",
                                tint = Muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                HorizontalDivider(color = Hairline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "通知提醒",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                        )
                        Text(
                            text = when {
                                reminderLocked -> "已完成的任务不会提醒"
                                reminderEnabled -> "按待办日期和通知时间发 App 通知"
                                else -> "关闭"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                    }
                    Switch(
                        checked = reminderEnabled,
                        enabled = !reminderLocked,
                        onCheckedChange = { checked ->
                            if (checked) enableReminder() else reminderEnabled = false
                        },
                    )
                }

                if (reminderEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTimePicker = true }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.width(33.dp))
                        Text(
                            text = "通知时间",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = DateUtils.formatTime(reminderMinutes),
                            style = MaterialTheme.typography.titleMedium,
                            color = Primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (reminderInPast) {
                    Text(
                        text = "通知时间已经过去，请调整日期或时间，或者关闭通知提醒。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Danger,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                HorizontalDivider(color = Hairline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "日历事件提醒",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                        )
                        Text(
                            text = when {
                                reminderLocked -> "已完成的任务不会写入系统日历"
                                calendarEventEnabled -> "写入系统日历，由系统日历响铃提醒"
                                calendarPermissionError -> "需要日历权限"
                                else -> "关闭"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                    }
                    Switch(
                        checked = calendarEventEnabled,
                        enabled = !reminderLocked,
                        onCheckedChange = { checked ->
                            if (checked) {
                                if (calendarPermissionGranted) {
                                    enableCalendarEvent()
                                } else {
                                    calendarPermissionLauncher.launch(
                                        CalendarEventManager.requiredPermissions(),
                                    )
                                }
                            } else {
                                calendarEventEnabled = false
                                calendarPermissionError = false
                            }
                        },
                    )
                }

                if (calendarEventEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCalendarDatePicker = true }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.width(33.dp))
                        Text(
                            text = "事件日期",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = calendarEventDate?.let { DateUtils.formatFullDate(it) } ?: "未设置",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (calendarEventDate != null) Primary else Muted,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCalendarTimePicker = true }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.width(33.dp))
                        Text(
                            text = "事件时间",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = DateUtils.formatTime(calendarEventMinutes),
                            style = MaterialTheme.typography.titleMedium,
                            color = Primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (calendarEventInPast) {
                    Text(
                        text = "事件时间已经过去，系统日历不会响铃提醒。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Danger,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                if (calendarEventMissingField) {
                    Text(
                        text = "请先选择事件日期和事件时间。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Danger,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                if (calendarPermissionMissing) {
                    Text(
                        text = "需要日历权限才能保存日历事件提醒，请授予权限或关闭此项。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Danger,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    TextButton(
                        onClick = {
                            calendarPermissionLauncher.launch(
                                CalendarEventManager.requiredPermissions(),
                            )
                        },
                    ) {
                        Text("开启日历权限")
                    }
                }

                HorizontalDivider(color = Hairline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(21.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "优先级",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TaskPriority.entries.forEach { level ->
                            GroupChip(
                                name = level.label,
                                selected = priority == level,
                                onClick = { priority = level },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    val task = Task(
                        id = existing?.id ?: 0L,
                        title = title.trim(),
                        note = note.trim(),
                        group = group,
                        dueDate = dueDate?.toEpochDay(),
                        reminderMinutes = reminderMinutes,
                        reminderEnabled = reminderEnabled,
                        calendarEventEnabled = calendarEventEnabled,
                        calendarEventDate = calendarEventDate?.toEpochDay(),
                        calendarEventMinutes = calendarEventMinutes,
                        calendarEventId = existing?.calendarEventId,
                        priority = priority,
                        completed = existing?.completed ?: false,
                        completedAt = existing?.completedAt,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                    )
                    dismissThen { onSave(task) }
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Primary,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFD8DAF8),
                    disabledContentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = if (existing == null) "保存待办" else "保存修改",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            if (existing != null) {
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = Danger,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("删除待办", color = Danger)
                }
            }
        }
    }

    if (showDatePicker) {
        TaskDatePickerDialog(
            initialDate = dueDate ?: LocalDate.now(),
            onDismiss = { showDatePicker = false },
            onConfirm = { date ->
                dueDate = date
                showDatePicker = false
            },
        )
    }

    if (showTimePicker) {
        TaskTimePickerDialog(
            initialMinutes = reminderMinutes,
            onDismiss = { showTimePicker = false },
            onConfirm = { minutes ->
                reminderMinutes = minutes
                showTimePicker = false
            },
        )
    }

    if (showCalendarDatePicker) {
        TaskDatePickerDialog(
            initialDate = calendarEventDate ?: LocalDate.now(),
            onDismiss = { showCalendarDatePicker = false },
            onConfirm = { date ->
                calendarEventDate = date
                showCalendarDatePicker = false
            },
        )
    }

    if (showCalendarTimePicker) {
        TaskTimePickerDialog(
            initialMinutes = calendarEventMinutes,
            onDismiss = { showCalendarTimePicker = false },
            onConfirm = { minutes ->
                calendarEventMinutes = minutes
                showCalendarTimePicker = false
            },
        )
    }

    if (showDeleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = {
                Text("删除待办", style = MaterialTheme.typography.titleLarge, color = Ink)
            },
            text = {
                Text(
                    text = "确定删除「${existing.title}」吗？这个操作无法撤销。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        dismissThen { onDelete(existing) }
                    },
                ) {
                    Text("删除", color = Danger, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消", color = Muted)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = state.selectedDateMillis?.let { millis ->
                        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    if (selected != null) onConfirm(selected) else onDismiss()
                },
            ) {
                Text("确定", color = Primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = Muted) }
        },
    ) {
        DatePicker(
            state = state,
            showModeToggle = false,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskTimePickerDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = {
            Text("提醒时间", style = MaterialTheme.typography.titleLarge, color = Ink)
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text("确定", color = Primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = Muted) }
        },
    )
}
