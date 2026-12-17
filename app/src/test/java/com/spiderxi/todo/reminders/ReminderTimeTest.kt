package com.spiderxi.todo.reminders

import com.spiderxi.todo.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimeTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val nineAm = 9 * 60

    @Test
    fun dailyTriggerLaterTodayStaysOnToday() {
        val now = ZonedDateTime.of(2026, 12, 17, 8, 0, 0, 0, zone)

        val trigger = ReminderTime.nextDailyTriggerMillis(now, nineAm)

        assertEquals(
            ZonedDateTime.of(2026, 12, 17, 9, 0, 0, 0, zone).toInstant().toEpochMilli(),
            trigger,
        )
    }

    @Test
    fun dailyTriggerMovesToTomorrowAfterTheTimeHasPassed() {
        val now = ZonedDateTime.of(2026, 12, 17, 17, 53, 0, 0, zone)

        val trigger = ReminderTime.nextDailyTriggerMillis(now, nineAm)

        assertEquals(
            ZonedDateTime.of(2026, 12, 18, 9, 0, 0, 0, zone).toInstant().toEpochMilli(),
            trigger,
        )
    }

    @Test
    fun dailyTriggerAtTheExactTimeMovesToTomorrow() {
        val now = ZonedDateTime.of(2026, 12, 17, 9, 0, 0, 0, zone)

        val trigger = ReminderTime.nextDailyTriggerMillis(now, nineAm)

        assertEquals(
            ZonedDateTime.of(2026, 12, 18, 9, 0, 0, 0, zone).toInstant().toEpochMilli(),
            trigger,
        )
    }

    @Test
    fun taskTriggerUsesLocalCalendarDateAndReminderTime() {
        val task = Task(
            id = 1,
            title = "剪短发",
            dueDate = LocalDate.of(2026, 12, 18).toEpochDay(),
            reminderMinutes = nineAm,
            reminderEnabled = true,
        )

        val trigger = ReminderTime.taskTriggerMillis(task, zone)

        assertEquals(
            Instant.parse("2026-12-18T01:00:00Z").toEpochMilli(),
            trigger,
        )
    }

    @Test
    fun taskWithoutAnEnabledReminderHasNoTrigger() {
        val disabled = Task(
            id = 2,
            title = "普通待办",
            dueDate = LocalDate.of(2026, 12, 18).toEpochDay(),
            reminderMinutes = nineAm,
            reminderEnabled = false,
        )
        val completed = disabled.copy(reminderEnabled = true, completed = true)
        val noDate = disabled.copy(reminderEnabled = true, dueDate = null)

        assertNull(ReminderTime.taskTriggerMillis(disabled, zone))
        assertNull(ReminderTime.taskTriggerMillis(completed, zone))
        assertNull(ReminderTime.taskTriggerMillis(noDate, zone))
    }
}

