package com.spiderxi.todo.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class TodoDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_GROUPS (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE,
                sort_order INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_TASKS (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                group_name TEXT NOT NULL DEFAULT '${INITIAL_GROUPS.first()}',
                due_date INTEGER,
                reminder_minutes INTEGER,
                reminder_enabled INTEGER NOT NULL DEFAULT 0,
                calendar_event_enabled INTEGER NOT NULL DEFAULT 0,
                calendar_event_date INTEGER,
                calendar_event_minutes INTEGER,
                calendar_event_id INTEGER,
                priority INTEGER NOT NULL DEFAULT 1,
                completed INTEGER NOT NULL DEFAULT 0,
                completed_at INTEGER,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_tasks_group ON $TABLE_TASKS(group_name)")
        db.execSQL("CREATE INDEX idx_tasks_due_date ON $TABLE_TASKS(due_date)")

        INITIAL_GROUPS.forEachIndexed { index, name ->
            val values = ContentValues().apply {
                put("name", name)
                put("sort_order", index)
            }
            db.insert(TABLE_GROUPS, null, values)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_TASKS ADD COLUMN completed_at INTEGER")
            // Older versions did not store a completion timestamp. Start the
            // 30-day retention window for existing completed tasks now rather
            // than deleting them immediately with an unknown completion date.
            db.execSQL(
                "UPDATE $TABLE_TASKS SET completed_at = ? WHERE completed = 1",
                arrayOf<Any>(System.currentTimeMillis()),
            )
        }
        if (oldVersion < 3) {
            db.execSQL(
                "ALTER TABLE $TABLE_TASKS ADD COLUMN calendar_event_enabled INTEGER NOT NULL DEFAULT 0",
            )
            db.execSQL("ALTER TABLE $TABLE_TASKS ADD COLUMN calendar_event_date INTEGER")
            db.execSQL("ALTER TABLE $TABLE_TASKS ADD COLUMN calendar_event_minutes INTEGER")
            db.execSQL("ALTER TABLE $TABLE_TASKS ADD COLUMN calendar_event_id INTEGER")
        }
    }

    companion object {
        const val TABLE_TASKS = "tasks"
        const val TABLE_GROUPS = "groups"
        private const val DB_NAME = "todo.db"
        private const val DB_VERSION = 3
    }
}
