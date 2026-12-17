package com.spiderxi.todo.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompletedRetentionTest {
    private val now = 1_800_000_000_000L
    private val dayMillis = 24 * 60 * 60 * 1000L

    @Test
    fun taskCompletedLessThanThirtyDaysAgoIsKept() {
        assertFalse(CompletedRetention.isExpired(now - 29 * dayMillis, now))
        assertFalse(CompletedRetention.isExpired(now - 30 * dayMillis, now))
    }

    @Test
    fun taskCompletedMoreThanThirtyDaysAgoIsExpired() {
        assertTrue(CompletedRetention.isExpired(now - 30 * dayMillis - 1, now))
        assertTrue(CompletedRetention.isExpired(now - 31 * dayMillis, now))
    }
}
