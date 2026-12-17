package com.spiderxi.todo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spiderxi.todo.data.Task
import com.spiderxi.todo.data.TaskPriority
import com.spiderxi.todo.ui.theme.Hairline
import com.spiderxi.todo.ui.theme.Ink
import com.spiderxi.todo.ui.theme.Muted
import com.spiderxi.todo.ui.theme.Primary
import com.spiderxi.todo.ui.theme.SoftBlue
import com.spiderxi.todo.ui.theme.SoftPink
import com.spiderxi.todo.util.DateUtils
import java.time.LocalDate

@Composable
fun GroupChip(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = name,
        color = if (selected) Primary else Muted,
        fontSize = 15.sp,
        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) SoftBlue else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.dp),
    )
}

@Composable
fun TaskCard(
    task: Task,
    hideDetails: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(42.dp),
            ) {
                Icon(
                    imageVector = if (task.completed) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = if (task.completed) "标记为未完成" else "标记为完成",
                    tint = if (task.completed) Primary else Muted,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.completed) Muted else Ink,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!hideDetails && task.note.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = task.note.trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!hideDetails && (task.dueDate != null || task.priority != TaskPriority.NORMAL)) {
                    Spacer(Modifier.height(6.dp))
                    TaskMeta(task)
                }
            }
            if (!hideDetails) {
                Spacer(Modifier.width(8.dp))
                val notificationActive = task.hasActiveReminder()
                val calendarActive = task.calendarEventEnabled && !task.completed
                if (notificationActive) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = "已开启通知提醒",
                        tint = Primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (calendarActive) {
                    if (notificationActive) Spacer(Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "已开启系统日历事件提醒",
                        tint = Primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (!notificationActive && !calendarActive) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = "未开启提醒",
                        tint = Hairline,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskMeta(task: Task) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (task.dueDate != null) {
            Icon(
                imageVector = Icons.Rounded.Event,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.size(14.dp),
            )
            val relative = DateUtils.relativeDay(
                LocalDate.ofEpochDay(task.dueDate),
                LocalDate.now(),
            )
            val dateText = buildString {
                if (relative != null) {
                    append(relative)
                    append(" · ")
                }
                append(DateUtils.formatDateWithWeekday(LocalDate.ofEpochDay(task.dueDate)))
                if (task.reminderEnabled && task.reminderMinutes != null) {
                    append(" · ")
                    append(DateUtils.formatTime(task.reminderMinutes))
                }
            }
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        if (task.priority != TaskPriority.NORMAL) {
            val isHigh = task.priority == TaskPriority.HIGH
            val priorityColor = if (isHigh) Primary else Muted
            Icon(
                imageVector = Icons.Rounded.Flag,
                contentDescription = if (isHigh) "高优先级" else "低优先级",
                tint = priorityColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (isHigh) "高" else "低",
                style = MaterialTheme.typography.labelSmall,
                color = priorityColor,
            )
        }
    }
}

@Composable
fun EmptyTodoGroup(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(SoftBlue),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Checklist,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Ink,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
    }
}

@Composable
fun CalendarEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CalendarEmptyIllustration(Modifier.size(230.dp, 170.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            text = "你这一天没有任务",
            style = MaterialTheme.typography.titleMedium,
            color = Ink,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "放松一下吧",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
    }
}

@Composable
private fun CalendarEmptyIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val blob = Path().apply {
            moveTo(w * 0.12f, h * 0.52f)
            cubicTo(w * 0.01f, h * 0.28f, w * 0.22f, h * 0.08f, w * 0.45f, h * 0.15f)
            cubicTo(w * 0.68f, h * 0.02f, w * 0.92f, h * 0.16f, w * 0.88f, h * 0.42f)
            cubicTo(w * 0.98f, h * 0.68f, w * 0.76f, h * 0.90f, w * 0.52f, h * 0.83f)
            cubicTo(w * 0.30f, h * 0.98f, w * 0.08f, h * 0.78f, w * 0.12f, h * 0.52f)
            close()
        }
        drawPath(blob, color = SoftPink)

        val left = w * 0.27f
        val top = h * 0.27f
        val calendarWidth = w * 0.48f
        val calendarHeight = h * 0.50f

        drawRoundRect(
            color = Color.White,
            topLeft = Offset(left, top),
            size = Size(calendarWidth, calendarHeight),
            cornerRadius = CornerRadius(17f, 17f),
        )
        drawRoundRect(
            color = Primary,
            topLeft = Offset(left + 7f, top - h * 0.10f),
            size = Size(calendarWidth - 14f, h * 0.20f),
            cornerRadius = CornerRadius(13f, 13f),
        )

        for (fraction in listOf(0.28f, 0.72f)) {
            val x = left + calendarWidth * fraction
            drawLine(
                color = Ink,
                start = Offset(x, top - h * 0.16f),
                end = Offset(x, top + h * 0.02f),
                strokeWidth = 5f,
                cap = StrokeCap.Round,
            )
        }

        val gridTop = top + h * 0.18f
        val rowGap = (calendarHeight - h * 0.20f) / 4f
        val colGap = calendarWidth / 4f
        for (row in 1..3) {
            val y = gridTop + rowGap * row
            drawLine(
                color = Ink.copy(alpha = 0.18f),
                start = Offset(left + calendarWidth * 0.08f, y),
                end = Offset(left + calendarWidth * 0.92f, y),
                strokeWidth = 2.5f,
            )
        }
        for (col in 1..3) {
            val x = left + colGap * col
            drawLine(
                color = Ink.copy(alpha = 0.18f),
                start = Offset(x, gridTop),
                end = Offset(x, top + calendarHeight - h * 0.04f),
                strokeWidth = 2.5f,
            )
        }

        drawRoundRect(
            color = Ink,
            topLeft = Offset(left, top),
            size = Size(calendarWidth, calendarHeight),
            cornerRadius = CornerRadius(17f, 17f),
            style = Stroke(width = 4f),
        )

        drawCircle(
            color = Color.White,
            radius = w * 0.085f,
            center = Offset(left + calendarWidth * 0.70f, top + calendarHeight * 0.52f),
        )
        drawCircle(
            color = Primary,
            radius = w * 0.058f,
            center = Offset(left + calendarWidth * 0.70f, top + calendarHeight * 0.52f),
        )
        drawLine(
            color = Color.White,
            start = Offset(left + calendarWidth * 0.66f, top + calendarHeight * 0.52f),
            end = Offset(left + calendarWidth * 0.69f, top + calendarHeight * 0.57f),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White,
            start = Offset(left + calendarWidth * 0.69f, top + calendarHeight * 0.57f),
            end = Offset(left + calendarWidth * 0.75f, top + calendarHeight * 0.46f),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
        )

        drawStar(Offset(w * 0.17f, h * 0.24f), 6f, Ink)
        drawStar(Offset(w * 0.83f, h * 0.35f), 5f, Ink)
        drawCircle(color = Primary, radius = 4f, center = Offset(w * 0.18f, h * 0.64f))
        drawCircle(color = Ink.copy(alpha = 0.6f), radius = 3f, center = Offset(w * 0.75f, h * 0.80f))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.35f, center.y - radius * 0.35f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.35f, center.y + radius * 0.35f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.35f, center.y + radius * 0.35f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.35f, center.y - radius * 0.35f)
        close()
    }
    drawPath(path, color = color)
}
