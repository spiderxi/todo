package com.spiderxi.todo.reminders

import com.spiderxi.todo.data.Task
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure time calculations, kept free of Android APIs so they can be unit-tested
 * on the JVM.
 */
object ReminderTime {
    const val ONE_DAY_MINUTES = 24 * 60

    fun taskTriggerMillis(
        task: Task,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        if (!task.reminderEnabled || task.completed) return null
        val dueDate = task.dueDate ?: return null
        val minutes = task.reminderMinutes ?: return null
        val date = LocalDate.ofEpochDay(dueDate)
        val time = LocalTime.of(
            minutes.coerceIn(0, ONE_DAY_MINUTES - 1) / 60,
            minutes.coerceIn(0, ONE_DAY_MINUTES - 1) % 60,
        )
        return date.atTime(time).atZone(zone).toInstant().toEpochMilli()
    }

    /**
     * The next occurrence strictly after [now]. If the requested time has
     * already passed today, the alarm is scheduled for tomorrow instead.
     */
    fun nextDailyTriggerMillis(now: ZonedDateTime, minutes: Int): Long {
        val normalized = minutes.coerceIn(0, ONE_DAY_MINUTES - 1)
        val todayAt = now
            .withHour(normalized / 60)
            .withMinute(normalized % 60)
            .withSecond(0)
            .withNano(0)
        val next = if (todayAt.isAfter(now)) todayAt else todayAt.plusDays(1)
        return next.toInstant().toEpochMilli()
    }
}

