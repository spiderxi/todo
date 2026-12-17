package com.spiderxi.todo.util

import com.spiderxi.todo.data.SortMode
import com.spiderxi.todo.data.Task

/**
 * Shared list ordering. Completed tasks always stay at the bottom so that
 * "show completed" does not bury the remaining work.
 */
fun List<Task>.sortedForTodo(mode: SortMode): List<Task> = sortedWith(
    compareBy<Task> { it.completed }
        .thenComparator { a, b -> compareByMode(a, b, mode) },
)

fun List<Task>.sortedForCalendar(): List<Task> = sortedWith(
    compareBy<Task> { it.completed }
        .thenBy { it.reminderMinutes ?: Int.MAX_VALUE }
        .thenByDescending { it.priority.value }
        .thenByDescending { it.createdAt },
)

private fun compareByMode(a: Task, b: Task, mode: SortMode): Int = when (mode) {
    SortMode.DUE -> compareValues(a.dueDate ?: Long.MAX_VALUE, b.dueDate ?: Long.MAX_VALUE)
        .takeIf { it != 0 }
        ?: compareValues(a.reminderMinutes ?: Int.MAX_VALUE, b.reminderMinutes ?: Int.MAX_VALUE)
        .takeIf { it != 0 }
        ?: compareValues(b.priority.value, a.priority.value)
        .takeIf { it != 0 }
        ?: compareValues(b.createdAt, a.createdAt)

    SortMode.CREATED -> compareValues(b.createdAt, a.createdAt)

    SortMode.PRIORITY -> compareValues(b.priority.value, a.priority.value)
        .takeIf { it != 0 }
        ?: compareValues(a.dueDate ?: Long.MAX_VALUE, b.dueDate ?: Long.MAX_VALUE)
        .takeIf { it != 0 }
        ?: compareValues(b.createdAt, a.createdAt)
}
