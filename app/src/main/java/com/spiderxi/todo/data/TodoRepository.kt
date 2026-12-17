package com.spiderxi.todo.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase

class TodoRepository(context: Context) {
    private val helper = TodoDatabase(context.applicationContext)

    private val readable: SQLiteDatabase get() = helper.readableDatabase
    private val writable: SQLiteDatabase get() = helper.writableDatabase

    @Synchronized
    fun getAllTasks(): List<Task> {
        val result = mutableListOf<Task>()
        readable.query(
            TodoDatabase.TABLE_TASKS,
            null,
            null,
            null,
            null,
            null,
            "created_at DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) result += cursor.toTask()
        }
        return result
    }

    @Synchronized
    fun getTask(id: Long): Task? = readable.query(
        TodoDatabase.TABLE_TASKS,
        null,
        "_id = ?",
        arrayOf(id.toString()),
        null,
        null,
        null,
        "1",
    ).use { cursor -> if (cursor.moveToFirst()) cursor.toTask() else null }

    @Synchronized
    fun getTasksDueOn(epochDay: Long): List<Task> {
        val result = mutableListOf<Task>()
        readable.query(
            TodoDatabase.TABLE_TASKS,
            null,
            "due_date = ?",
            arrayOf(epochDay.toString()),
            null,
            null,
            "completed ASC, priority DESC, created_at DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) result += cursor.toTask()
        }
        return result
    }

    @Synchronized
    fun insertTask(task: Task): Long {
        val values = task.toValues()
        values.remove("_id")
        return writable.insert(TodoDatabase.TABLE_TASKS, null, values)
    }

    @Synchronized
    fun updateTask(task: Task): Boolean {
        val values = task.toValues()
        values.remove("_id")
        return writable.update(
            TodoDatabase.TABLE_TASKS,
            values,
            "_id = ?",
            arrayOf(task.id.toString()),
        ) > 0
    }

    @Synchronized
    fun deleteTask(id: Long): Boolean =
        writable.delete(TodoDatabase.TABLE_TASKS, "_id = ?", arrayOf(id.toString())) > 0

    @Synchronized
    fun setCompleted(id: Long, completed: Boolean): Boolean {
        val values = ContentValues().apply { put("completed", if (completed) 1 else 0) }
        return writable.update(
            TodoDatabase.TABLE_TASKS,
            values,
            "_id = ?",
            arrayOf(id.toString()),
        ) > 0
    }

    @Synchronized
    fun getGroups(): List<String> {
        val result = mutableListOf<String>()
        readable.query(
            TodoDatabase.TABLE_GROUPS,
            arrayOf("name"),
            null,
            null,
            null,
            null,
            "sort_order ASC, _id ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) result += cursor.getString(0)
        }
        return result
    }

    @Synchronized
    fun addGroup(rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) return false
        val sortOrder = DatabaseUtils.longForQuery(
            readable,
            "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM ${TodoDatabase.TABLE_GROUPS}",
            null,
        ).toInt()
        val values = ContentValues().apply {
            put("name", name)
            put("sort_order", sortOrder)
        }
        return writable.insertWithOnConflict(
            TodoDatabase.TABLE_GROUPS,
            null,
            values,
            SQLiteDatabase.CONFLICT_IGNORE,
        ) != -1L
    }

    /**
     * Built-in groups are permanent. Deleting a custom group moves its tasks
     * to the fallback group instead of deleting the tasks.
     */
    @Synchronized
    fun deleteGroup(name: String): Boolean {
        if (name in DEFAULT_GROUPS) return false
        writable.beginTransaction()
        return try {
            val values = ContentValues().apply { put("group_name", FALLBACK_GROUP) }
            writable.update(
                TodoDatabase.TABLE_TASKS,
                values,
                "group_name = ?",
                arrayOf(name),
            )
            val deleted = writable.delete(
                TodoDatabase.TABLE_GROUPS,
                "name = ?",
                arrayOf(name),
            ) > 0
            writable.setTransactionSuccessful()
            deleted
        } finally {
            writable.endTransaction()
        }
    }

    private fun Task.toValues(): ContentValues = ContentValues().apply {
        put("_id", id)
        put("title", title)
        put("note", note)
        put("group_name", group)
        put("due_date", dueDate)
        put("reminder_minutes", reminderMinutes)
        put("reminder_enabled", if (reminderEnabled) 1 else 0)
        put("priority", priority.value)
        put("completed", if (completed) 1 else 0)
        put("created_at", createdAt)
    }

    private fun Cursor.toTask(): Task {
        val dueDateIndex = getColumnIndexOrThrow("due_date")
        val reminderMinutesIndex = getColumnIndexOrThrow("reminder_minutes")
        return Task(
            id = getLong(getColumnIndexOrThrow("_id")),
            title = getString(getColumnIndexOrThrow("title")),
            note = getString(getColumnIndexOrThrow("note")),
            group = getString(getColumnIndexOrThrow("group_name")),
            dueDate = if (isNull(dueDateIndex)) null else getLong(dueDateIndex),
            reminderMinutes = if (isNull(reminderMinutesIndex)) null else getInt(reminderMinutesIndex),
            reminderEnabled = getInt(getColumnIndexOrThrow("reminder_enabled")) != 0,
            priority = TaskPriority.fromValue(getInt(getColumnIndexOrThrow("priority"))),
            completed = getInt(getColumnIndexOrThrow("completed")) != 0,
            createdAt = getLong(getColumnIndexOrThrow("created_at")),
        )
    }
}
