package com.spiderxi.todo.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.spiderxi.todo.data.Task
import org.json.JSONObject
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
    private const val MIUI_AGENDA_INFO_NAME = "agenda_info"
    private const val MIUI_NEED_ALARM_KEY = "need_alarm"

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
        val calendar = findWritableCalendar(context)
            ?: return CalendarSyncResult(
                false,
                error = "没有可写入的系统日历，请先在系统日历中创建日历或登录账号",
            )
        val calendarId = calendar.id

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
            put(CalendarContract.Events.HAS_EXTENDED_PROPERTIES, 1)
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
            // MIUI/HyperOS keeps its "闹钟提醒" switch in an extended property
            // instead of reading Reminders.METHOD_ALARM. CalendarProvider only
            // accepts the write with the sync-adapter query parameters.
            ensureMiuiAlarmProperty(
                context = context,
                eventId = eventId,
                accountName = calendar.accountName,
                accountType = calendar.accountType,
            )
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

    /**
     * Enables the MIUI/HyperOS calendar "闹钟提醒" switch for an already-created
     * event. Used for events created before this extended property was written.
     */
    fun upgradeExistingEventAlarm(context: Context, eventId: Long): Boolean {
        if (eventId <= 0L || !hasPermissions(context)) return false
        return runCatching {
            val account = queryEventCalendarAccount(context, eventId) ?: return false
            context.contentResolver.update(
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId),
                ContentValues().apply {
                    put(CalendarContract.Events.HAS_EXTENDED_PROPERTIES, 1)
                },
                null,
                null,
            )
            ensureMiuiAlarmProperty(
                context = context,
                eventId = eventId,
                accountName = account.accountName,
                accountType = account.accountType,
            )
        }.getOrDefault(false)
    }

    private fun ensureMiuiAlarmProperty(
        context: Context,
        eventId: Long,
        accountName: String,
        accountType: String,
    ): Boolean {
        if (accountName.isBlank() || accountType.isBlank()) return false
        val resolver = context.contentResolver
        return runCatching {
            val writeUri = CalendarContract.ExtendedProperties.CONTENT_URI
                .buildUpon()
                .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, accountName)
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, accountType)
                .build()
            var propertyId: Long? = null
            var currentValue: String? = null
            resolver.query(
                CalendarContract.ExtendedProperties.CONTENT_URI,
                arrayOf(
                    CalendarContract.ExtendedProperties._ID,
                    CalendarContract.ExtendedProperties.VALUE,
                ),
                "${CalendarContract.ExtendedProperties.EVENT_ID} = ? AND " +
                    "${CalendarContract.ExtendedProperties.NAME} = ?",
                arrayOf(eventId.toString(), MIUI_AGENDA_INFO_NAME),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    propertyId = cursor.getLong(0)
                    currentValue = cursor.getString(1)
                }
            }

            val targetValue = mergeAgendaInfo(currentValue)
            if (propertyId != null) {
                if (currentValue != targetValue) {
                    val updated = resolver.update(
                        ContentUris.withAppendedId(writeUri, propertyId!!),
                        ContentValues().apply {
                            put(CalendarContract.ExtendedProperties.VALUE, targetValue)
                        },
                        null,
                        null,
                    )
                    if (updated == 0) return@runCatching false
                }
            } else {
                val inserted = resolver.insert(
                    writeUri,
                    ContentValues().apply {
                        put(CalendarContract.ExtendedProperties.EVENT_ID, eventId)
                        put(CalendarContract.ExtendedProperties.NAME, MIUI_AGENDA_INFO_NAME)
                        put(CalendarContract.ExtendedProperties.VALUE, targetValue)
                    },
                )
                if (inserted == null) return@runCatching false
            }
            true
        }.getOrDefault(false)
    }

    private fun mergeAgendaInfo(existingValue: String?): String {
        val json = runCatching { JSONObject(existingValue.orEmpty()) }
            .getOrNull()
            ?: JSONObject()
        json.put(MIUI_NEED_ALARM_KEY, true)
        return json.toString()
    }

    private fun queryEventCalendarAccount(
        context: Context,
        eventId: Long,
    ): CalendarCandidate? {
        var calendarId: Long? = null
        context.contentResolver.query(
            ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId),
            arrayOf(CalendarContract.Events.CALENDAR_ID),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                calendarId = cursor.getLong(0).takeIf { it > 0L }
            }
        }
        val id = calendarId ?: return null
        var result: CalendarCandidate? = null
        context.contentResolver.query(
            ContentUris.withAppendedId(CalendarContract.Calendars.CONTENT_URI, id),
            arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.ACCOUNT_TYPE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                result = CalendarCandidate(
                    id = cursor.getLong(0),
                    displayName = cursor.getString(1).orEmpty(),
                    accountName = cursor.getString(2).orEmpty(),
                    accountType = cursor.getString(3).orEmpty(),
                )
            }
        }
        return result
    }

    private fun findWritableCalendar(context: Context): CalendarCandidate? {
        val candidates = queryWritableCalendars(context, visibleOnly = true)
            .ifEmpty { queryWritableCalendars(context, visibleOnly = false) }
        return candidates
            .sortedWith(
                compareBy<CalendarCandidate> { localCalendarScore(it) }
                    .thenBy { it.displayName.lowercase() },
            )
            .firstOrNull()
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
