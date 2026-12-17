package com.spiderxi.todo.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DateUtilsTest {
    @Test
    fun monthGridIsAlwaysSixWeeksStartingOnMonday() {
        val grid = DateUtils.monthGrid(YearMonth.of(2024, 1))

        assertEquals(42, grid.size)
        assertEquals(LocalDate.of(2024, 1, 1), grid.first())
        assertEquals(LocalDate.of(2024, 2, 11), grid.last())
        assertTrue(grid.zipWithNext().all { (a, b) -> b == a.plusDays(1) })
    }

    @Test
    fun monthGridPadsTheBeginningOfTheMonthWithPreviousMonthDays() {
        val grid = DateUtils.monthGrid(YearMonth.of(2026, 12))

        assertEquals(42, grid.size)
        assertEquals(LocalDate.of(2026, 11, 30), grid.first())
        assertEquals(LocalDate.of(2026, 12, 1), grid[1])
        assertEquals(LocalDate.of(2027, 1, 10), grid.last())
    }

    @Test
    fun formatsChineseDatesAndTimes() {
        assertEquals("十二月", DateUtils.chineseMonth(12))
        assertEquals("周一", DateUtils.chineseWeekday(LocalDate.of(2024, 1, 1).dayOfWeek))
        assertEquals("1月1日 周一", DateUtils.formatDateWithWeekday(LocalDate.of(2024, 1, 1)))
        assertEquals("2024年1月1日 周一", DateUtils.formatFullDate(LocalDate.of(2024, 1, 1)))
        assertEquals("09:05", DateUtils.formatTime(9 * 60 + 5))
        assertEquals("12月18日 周五 · 09:05", DateUtils.formatDateTime(LocalDate.of(2026, 12, 18), 9 * 60 + 5))
    }

    @Test
    fun relativeDayLabelsUseTodayAsReference() {
        val today = LocalDate.of(2026, 12, 17)

        assertEquals("今天", DateUtils.relativeDay(today, today))
        assertEquals("明天", DateUtils.relativeDay(today.plusDays(1), today))
        assertEquals("昨天", DateUtils.relativeDay(today.minusDays(1), today))
        assertEquals(null, DateUtils.relativeDay(today.plusDays(2), today))
    }
}

