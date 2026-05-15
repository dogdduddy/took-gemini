package com.dd.took.domain.model

import com.dd.tookparser.RecurrenceRule

data class Task(
    val id: Long = 0,
    val rawInput: String,
    val parsedTitle: String,
    val status: TaskStatus = TaskStatus.BUFFERED,
    val scheduledAt: Long? = null,
    val calendarEventId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val nagCount: Int = 0,
    val lastNagAt: Long? = null,
    val parserType: ParserType = ParserType.LOCAL,
    val snoozeCount: Int = 0,
    val lastSnoozedAt: Long? = null,
    val snoozeUntil: Long? = null,
    val recurrenceRule: RecurrenceRule? = null,
    val recurrenceGroupId: String? = null,
)
