package com.spiderxi.todo.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

object DateUtils {
    private val monthNames = listOf(
        "一月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "十一月", "十二月",
    )

    private val weekdayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    private val weekdayShortNames = listOf("一", "二", "三", "四", "五", "六", "日")

    fun chineseMonth(month: Int): String = monthNames[(month - 1).coerceIn(0, 11)]

    fun chineseWeekday(dayOfWeek: DayOfWeek): String = weekdayNames[dayOfWeek.value - 1]

    fun weekdayShort(dayOfWeek: DayOfWeek): String = weekdayShortNames[dayOfWeek.value - 1]

    /**
     * Always returns six weeks (42 days), Monday first, so the calendar grid
     * does not jump in height when the month changes.
     */
    fun monthGrid(yearMonth: YearMonth): List<LocalDate> {
        val firstDay = yearMonth.atDay(1)
        val leadingDays = firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value
        val start = firstDay.minusDays(leadingDays.toLong())
        return (0 until 42).map { offset -> start.plusDays(offset.toLong()) }
    }

    fun formatDate(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

    fun formatDateWithWeekday(date: LocalDate): String =
        "${formatDate(date)} ${chineseWeekday(date.dayOfWeek)}"

    fun formatFullDate(date: LocalDate): String =
        "${date.year}年${formatDate(date)} ${chineseWeekday(date.dayOfWeek)}"

    fun formatTime(minutes: Int): String {
        val normalized = minutes.coerceIn(0, 24 * 60 - 1)
        return String.format(Locale.US, "%02d:%02d", normalized / 60, normalized % 60)
    }

    fun formatDateTime(date: LocalDate, minutes: Int?): String {
        val datePart = "${formatDateWithWeekday(date)}"
        return if (minutes == null) datePart else "$datePart · ${formatTime(minutes)}"
    }

    fun relativeDay(date: LocalDate, today: LocalDate): String? = when (date) {
        today -> "今天"
        today.plusDays(1) -> "明天"
        today.minusDays(1) -> "昨天"
        else -> null
    }
}

