package com.dd.took.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dd.took.domain.model.CalendarSyncStatus
import com.dd.took.domain.model.ParserType
import com.dd.tookparser.RecurrenceRule
import com.dd.took.domain.model.TaskStatus

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "raw_input") val rawInput: String,
    @ColumnInfo(name = "parsed_title") val parsedTitle: String,
    @ColumnInfo(name = "status") val status: TaskStatus = TaskStatus.BUFFERED,
    @ColumnInfo(name = "scheduled_at") val scheduledAt: Long? = null,
    @ColumnInfo(name = "calendar_event_id") val calendarEventId: String? = null,
    @ColumnInfo(name = "calendar_sync_status") val calendarSyncStatus: CalendarSyncStatus = CalendarSyncStatus.PENDING,
    @ColumnInfo(name = "calendar_last_attempt_at") val calendarLastAttemptAt: Long? = null,
    @ColumnInfo(name = "calendar_retry_count") val calendarRetryCount: Int = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "completed_at") val completedAt: Long? = null,
    @ColumnInfo(name = "nag_count") val nagCount: Int = 0,
    @ColumnInfo(name = "last_nag_at") val lastNagAt: Long? = null,
    @ColumnInfo(name = "parser_type") val parserType: ParserType = ParserType.LOCAL,
    @ColumnInfo(name = "snooze_count") val snoozeCount: Int = 0,
    @ColumnInfo(name = "last_snoozed_at") val lastSnoozedAt: Long? = null,
    @ColumnInfo(name = "snooze_until") val snoozeUntil: Long? = null,
    @ColumnInfo(name = "recurrence_rule") val recurrenceRule: RecurrenceRule? = null,
    @ColumnInfo(name = "recurrence_group_id") val recurrenceGroupId: String? = null,
    /** 일정 시각 대비 알림 오프셋(분). 음수 = 일정 전. null이면 일정 시각에 알림 */
    @ColumnInfo(name = "lead_offset_minutes") val leadOffsetMinutes: Int? = null,
    /** 소요 시간(분). 캘린더 이벤트 종료 시각 계산에 사용 */
    @ColumnInfo(name = "duration_minutes") val durationMinutes: Int? = null,
)
