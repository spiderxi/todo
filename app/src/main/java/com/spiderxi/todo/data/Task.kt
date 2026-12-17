package com.spiderxi.todo.data

val DEFAULT_GROUPS = listOf("日常", "长期", "格言", "财务", "每日")
const val FALLBACK_GROUP = "日常"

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
    val group: String = FALLBACK_GROUP,
    val dueDate: Long? = null,
    val reminderMinutes: Int? = null,
    val reminderEnabled: Boolean = false,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun hasActiveReminder(): Boolean =
        reminderEnabled && !completed && dueDate != null && reminderMinutes != null
}

