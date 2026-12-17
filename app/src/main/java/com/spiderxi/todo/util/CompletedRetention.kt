package com.spiderxi.todo.util

/** Completed todos are kept for at most 30 days. */
object CompletedRetention {
    const val RETENTION_DAYS = 30L
    const val RETENTION_MILLIS = RETENTION_DAYS * 24 * 60 * 60 * 1000L

    fun cutoffMillis(nowMillis: Long): Long = nowMillis - RETENTION_MILLIS

    fun isExpired(completedAtMillis: Long, nowMillis: Long): Boolean =
        completedAtMillis < cutoffMillis(nowMillis)
}
