package com.spiderxi.todo.data

/** Groups seeded on a fresh install. They are ordinary, deletable groups. */
val INITIAL_GROUPS = listOf("日常")

enum class TaskPriority(val value: Int, val label: String) {
    LOW(0, "低"),
    NORMAL(1, "普通"),
    HIGH(2, "高");

    companion object {
        fun fromValue(value: Int): TaskPriority =
            entries.firstOrNull { it.value == value } ?: NORMAL
    }
}

/**
 * A single todo item.
 *
 * [dueDate] is stored as an epoch day and [reminderMinutes] as minutes since
 * local midnight. Keeping the two separate makes it easy to move a reminder
 * to another calendar day without losing its time of day.
 */
data class Task(
    val id: Long = 0L,
    val title: String,
    val note: String = "",
    val group: String,
    val dueDate: Long? = null,
    val reminderMinutes: Int? = null,
    val reminderEnabled: Boolean = false,
    val calendarEventEnabled: Boolean = false,
    val calendarEventDate: Long? = null,
    val calendarEventMinutes: Int? = null,
    val calendarEventId: Long? = null,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun hasActiveReminder(): Boolean =
        reminderEnabled && !completed && dueDate != null && reminderMinutes != null
}
