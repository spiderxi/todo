package com.spiderxi.todo.util

import com.spiderxi.todo.data.SortMode
import com.spiderxi.todo.data.Task
import com.spiderxi.todo.data.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskSortingTest {
    private fun task(
        id: Long,
        completed: Boolean = false,
        priority: TaskPriority = TaskPriority.NORMAL,
        dueDate: Long? = null,
        createdAt: Long = id,
    ) = Task(
        id = id,
        title = "Task $id",
        group = "日常",
        completed = completed,
        priority = priority,
        dueDate = dueDate,
        createdAt = createdAt,
    )

    @Test
    fun dueSortPlacesDatedTasksFirstAndCompletedTasksLast() {
        val completedButDueSooner = task(1, completed = true, dueDate = 10)
        val undated = task(2)
        val later = task(3, dueDate = 30)
        val sooner = task(4, dueDate = 20)

        val sorted = listOf(undated, completedButDueSooner, later, sooner)
            .sortedForTodo(SortMode.DUE)

        assertEquals(listOf(4L, 3L, 2L, 1L), sorted.map { it.id })
    }

    @Test
    fun prioritySortPutsHighPriorityBeforeLowPriority() {
        val low = task(1, priority = TaskPriority.LOW)
        val normal = task(2, priority = TaskPriority.NORMAL)
        val high = task(3, priority = TaskPriority.HIGH)

        val sorted = listOf(low, normal, high).sortedForTodo(SortMode.PRIORITY)

        assertEquals(listOf(3L, 2L, 1L), sorted.map { it.id })
    }

    @Test
    fun createdSortPutsNewestFirst() {
        val old = task(1, createdAt = 100)
        val new = task(2, createdAt = 300)
        val middle = task(3, createdAt = 200)

        val sorted = listOf(old, new, middle).sortedForTodo(SortMode.CREATED)

        assertEquals(listOf(2L, 3L, 1L), sorted.map { it.id })
    }
}
