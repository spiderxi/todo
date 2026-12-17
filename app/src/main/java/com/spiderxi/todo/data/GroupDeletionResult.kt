package com.spiderxi.todo.data

data class GroupDeletionResult(
    val deleted: Boolean,
    val fallbackGroup: String? = null,
    val movedTaskCount: Int = 0,
    val blockedBecauseLastGroup: Boolean = false,
)
