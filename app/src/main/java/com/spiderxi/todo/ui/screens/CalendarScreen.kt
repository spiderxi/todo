package com.spiderxi.todo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spiderxi.todo.data.Task
import com.spiderxi.todo.ui.components.CalendarEmptyState
import com.spiderxi.todo.ui.components.TaskCard
import com.spiderxi.todo.ui.theme.Ink
import com.spiderxi.todo.ui.theme.Muted
import com.spiderxi.todo.ui.theme.Primary
import com.spiderxi.todo.ui.theme.SoftBlue
import com.spiderxi.todo.util.DateUtils
import com.spiderxi.todo.util.sortedForCalendar
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    tasks: List<Task>,
    month: YearMonth,
    selectedDate: LocalDate,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToToday: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onTaskToggle: (Task) -> Unit,
    onTaskClick: (Task) -> Unit,
) {
    val gridDays = remember(month) { DateUtils.monthGrid(month) }
    val tasksByDay = remember(tasks) {
        tasks.filter { it.dueDate != null }.groupBy { it.dueDate!! }
    }
    val selectedDayTasks = remember(tasksByDay, selectedDate) {
        tasksByDay[selectedDate.toEpochDay()].orEmpty().sortedForCalendar()
    }
    val today = LocalDate.now()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .clipToBounds(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateUtils.chineseMonth(month.monthValue),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Ink,
                    )
                    Text(
                        text = "${month.year}年",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
                TextButton(onClick = onGoToToday) {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("今天", color = Primary)
                }
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "上个月",
                        tint = Ink,
                    )
                }
                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "下个月",
                        tint = Ink,
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { weekday ->
                    Text(
                        text = weekday,
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                gridDays.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            DayCell(
                                date = date,
                                month = month,
                                selected = date == selectedDate,
                                today = date == today,
                                hasTasks = tasksByDay[date.toEpochDay()]?.isNotEmpty() == true,
                                onClick = { onDateSelected(date) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = DateUtils.formatDateWithWeekday(selectedDate),
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    modifier = Modifier.weight(1f),
                )
                if (selectedDayTasks.isNotEmpty()) {
                    Text(
                        text = "${selectedDayTasks.size} 项",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
            }
        }

        if (selectedDayTasks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CalendarEmptyState()
                }
            }
        } else {
            item { Spacer(Modifier.height(12.dp)) }
            items(items = selectedDayTasks, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    hideDetails = false,
                    onToggle = { onTaskToggle(task) },
                    onClick = { onTaskClick(task) },
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    month: YearMonth,
    selected: Boolean,
    today: Boolean,
    hasTasks: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inMonth = YearMonth.from(date) == month
    Box(
        modifier = modifier
            .height(46.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    when {
                        selected -> Primary
                        today -> SoftBlue
                        else -> Color.Transparent
                    },
                )
                .then(
                    if (today && !selected) {
                        Modifier.border(1.dp, Primary.copy(alpha = 0.35f), CircleShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = when {
                    selected -> Color.White
                    today -> Primary
                    inMonth -> Ink
                    else -> Muted.copy(alpha = 0.45f)
                },
                fontWeight = if (selected || today) FontWeight.Medium else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (hasTasks) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (selected) Primary else Primary.copy(alpha = 0.8f)),
            )
        }
    }
}
