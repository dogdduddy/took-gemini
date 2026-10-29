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
    /** 일정 시각 대비 알림 오프셋(분). 음수 = 일정 전. null이면 일정 시각에 알림 */
    val leadOffsetMinutes: Int? = null,
    /** 소요 시간(분) */
    val durationMinutes: Int? = null,
)

/** 실제 알림 시각 = 일정 시각 + 알림 오프셋. 일정 시각이 없으면 null */
fun Task.alarmAt(): Long? = scheduledAt?.let { alarmTimeOf(it, leadOffsetMinutes) }

/** 일정 종료 시각 = 일정 시각 + 소요 시간. 소요 시간이 없으면 null */
fun Task.endAt(): Long? = scheduledAt?.let { start -> durationMinutes?.let { start + it * 60_000L } }

/** 일정 시각과 알림 오프셋으로 알림 시각을 계산 */
fun alarmTimeOf(scheduledAt: Long, leadOffsetMinutes: Int?): Long =
    scheduledAt + (leadOffsetMinutes ?: 0) * 60_000L
