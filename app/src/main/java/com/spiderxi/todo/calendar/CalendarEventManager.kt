package com.spiderxi.todo.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.spiderxi.todo.data.Task
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone

data class CalendarSyncResult(
    val success: Boolean,
    val eventId: Long? = null,
    val error: String? = null,
)

/**
 * Writes one system-calendar event per task and lets the system Calendar
 * provider deliver its own ALARM reminder. The task keeps the event id so
 * updates and deletions can be mirrored.
 */
object CalendarEventManager {
    const val EVENT_DURATION_MINUTES = 30L

    fun requiredPermissions(): Array<String> = arrayOf(
        Manifest.permission.READ_CALENDAR,
        Manifest.permission.WRITE_CALENDAR,
    )

    fun hasPermissions(context: Context): Boolean =
        requiredPermissions().all { permission ->
            ContextCompat.checkSelfPermission(
                context,
                permission,
            ) == PackageManager.PERMISSION_GRANTED
        }

    fun syncEvent(
        context: Context,
        task: Task,
        existingEventId: Long?,
    ): CalendarSyncResult {
        if (!hasPermissions(context)) {
            return CalendarSyncResult(false, error = "没有系统日历权限")
        }
        val dueDate = task.calendarEventDate
            ?: return CalendarSyncResult(false, error = "请选择日历事件日期")
        val minutes = task.calendarEventMinutes
            ?: return CalendarSyncResult(false, error = "请选择日历事件时间")

        val resolver = context.contentResolver
        val calendarId = findWritableCalendarId(context)
            ?: return CalendarSyncResult(
                false,
                error = "没有可写入的系统日历，请先在系统日历中创建日历或登录账号",
            )

        val zoneId = ZoneId.systemDefault()
        val startMillis = LocalDate.ofEpochDay(dueDate)
            .atTime(
                LocalTime.of(
                    minutes.coerceIn(0, 24 * 60 - 1) / 60,
                    minutes.coerceIn(0, 24 * 60 - 1) % 60,
                ),
            )
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val endMillis = startMillis + EVENT_DURATION_MINUTES * 60_000L
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, task.title.trim().ifBlank { "待办" })
            put(
                CalendarContract.Events.DESCRIPTION,
                task.note.trim().ifBlank { "来自待办提醒" },
            )
            put(CalendarContract.Events.DTSTART, startMillis)
            put(CalendarContract.Events.DTEND, endMillis)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            put(CalendarContract.Events.EVENT_END_TIMEZONE, TimeZone.getDefault().id)
            put(CalendarContract.Events.ALL_DAY, 0)
            put(CalendarContract.Events.HAS_ALARM, 1)
        }

        return try {
            var eventId = existingEventId
            if (eventId != null && eventId > 0L) {
                val updated = resolver.update(
                    ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId),
                    values,
                    null,
                    null,
                )
                if (updated == 0) {
                    eventId = insertEvent(context, values)
                }
            } else {
                eventId = insertEvent(context, values)
            }
            if (eventId == null) {
                return CalendarSyncResult(false, error = "系统日历事件创建失败")
            }
            if (!ensureStartReminder(context, eventId)) {
                deleteEvent(context, eventId)
                return CalendarSyncResult(
                    success = false,
                    error = "系统日历没有接受提醒设置",
                )
            }
            CalendarSyncResult(success = true, eventId = eventId)
        } catch (_: SecurityException) {
            CalendarSyncResult(false, error = "没有系统日历权限")
        } catch (_: IllegalArgumentException) {
            CalendarSyncResult(false, error = "系统日历不可用")
        } catch (_: UnsupportedOperationException) {
            CalendarSyncResult(false, error = "当前系统日历不支持写入事件")
        } catch (_: Exception) {
            CalendarSyncResult(false, error = "系统日历写入失败")
        }
    }

    fun deleteEvent(context: Context, eventId: Long?): Boolean {
        if (eventId == null || eventId <= 0L) return true
        return try {
            context.contentResolver.delete(
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId),
                null,
                null,
            )
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun insertEvent(context: Context, values: ContentValues): Long? {
        val uri = context.contentResolver.insert(
            CalendarContract.Events.CONTENT_URI,
            values,
        ) ?: return null
        return runCatching { ContentUris.parseId(uri) }.getOrNull()?.takeIf { it > 0L }
    }

    private fun ensureStartReminder(context: Context, eventId: Long): Boolean {
        val resolver = context.contentResolver
        var alreadyHasStartReminder = false
        runCatching {
            resolver.query(
                CalendarContract.Reminders.CONTENT_URI,
                arrayOf(
                    CalendarContract.Reminders._ID,
                    CalendarContract.Reminders.MINUTES,
                    CalendarContract.Reminders.METHOD,
                ),
                "${CalendarContract.Reminders.EVENT_ID} = ?",
                arrayOf(eventId.toString()),
                null,
            )?.use { cursor ->
                val minutesIndex =
                    cursor.getColumnIndexOrThrow(CalendarContract.Reminders.MINUTES)
                while (cursor.moveToNext()) {
                    if (cursor.getInt(minutesIndex) == 0) {
                        alreadyHasStartReminder = true
                        break
                    }
                }
            }
        }
        if (alreadyHasStartReminder) return true

        val methods = listOf(
            CalendarContract.Reminders.METHOD_ALARM,
            CalendarContract.Reminders.METHOD_ALERT,
        )
        for (method in methods) {
            val reminderValues = ContentValues().apply {
                put(CalendarContract.Reminders.EVENT_ID, eventId)
                put(CalendarContract.Reminders.MINUTES, 0)
                put(CalendarContract.Reminders.METHOD, method)
            }
            val uri = runCatching {
                resolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues)
            }.getOrNull()
            if (uri != null) return true
        }
        return false
    }

    private fun findWritableCalendarId(context: Context): Long? {
        val candidates = queryWritableCalendars(context, visibleOnly = true)
            .ifEmpty { queryWritableCalendars(context, visibleOnly = false) }
        return candidates
            .sortedWith(
                compareBy<CalendarCandidate> { localCalendarScore(it) }
                    .thenBy { it.displayName.lowercase() },
            )
            .firstOrNull()
            ?.id
    }

    private fun queryWritableCalendars(
        context: Context,
        visibleOnly: Boolean,
    ): List<CalendarCandidate> {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
        )
        val selection = buildString {
            append(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL)
            append(" >= ?")
            if (visibleOnly) {
                append(" AND ")
                append(CalendarContract.Calendars.VISIBLE)
                append(" = 1")
            }
        }
        val args = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())
        val result = mutableListOf<CalendarCandidate>()
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            selection,
            args,
            "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC",
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
            val displayNameIndex =
                cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            val accountNameIndex =
                cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
            val accountTypeIndex =
                cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                if (id <= 0L) continue
                result += CalendarCandidate(
                    id = id,
                    displayName = cursor.getString(displayNameIndex).orEmpty(),
                    accountName = cursor.getString(accountNameIndex).orEmpty(),
                    accountType = cursor.getString(accountTypeIndex).orEmpty(),
                )
            }
        }
        return result
    }

    private fun localCalendarScore(candidate: CalendarCandidate): Int {
        val type = candidate.accountType.lowercase()
        val account = candidate.accountName.lowercase()
        val display = candidate.displayName.lowercase()
        return when {
            type == "local" || type.endsWith(".local") -> 0
            account == "local" || account.contains("local") -> 1
            display.contains("本地") ||
                display.contains("本机") ||
                display.contains("phone") ||
                display.contains("手机") -> 2

            else -> 3
        }
    }

    private data class CalendarCandidate(
        val id: Long,
        val displayName: String,
        val accountName: String,
        val accountType: String,
    )
}
