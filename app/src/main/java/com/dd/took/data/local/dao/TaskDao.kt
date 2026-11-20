package com.dd.took.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dd.took.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Query("SELECT * FROM tasks WHERE status = 'BUFFERED' ORDER BY created_at DESC")
    fun getBufferedTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status = 'SCHEDULED' ORDER BY scheduled_at ASC")
    fun getScheduledTasks(): Flow<List<TaskEntity>>

    @Query("""
        SELECT * FROM tasks
        WHERE status != 'DELETED'
          AND (
              (scheduled_at IS NOT NULL AND scheduled_at >= :todayStart AND scheduled_at < :tomorrowStart)
              OR (scheduled_at IS NULL AND created_at >= :todayStart AND created_at < :tomorrowStart)
          )
        ORDER BY
            CASE
                WHEN status = 'COMPLETED' THEN 0
                ELSE 1
            END ASC,
            CASE
                WHEN status = 'COMPLETED' THEN COALESCE(completed_at, created_at)
            END DESC,
            CASE
                WHEN scheduled_at IS NOT NULL THEN 0
                ELSE 1
            END ASC,
            CASE
                WHEN scheduled_at IS NOT NULL THEN scheduled_at
                ELSE created_at
            END ASC
        LIMIT :limit
    """)
    fun getRecentTasks(limit: Int, todayStart: Long, tomorrowStart: Long): Flow<List<TaskEntity>>

    @Query("UPDATE tasks SET lead_offset_minutes = :leadOffsetMinutes WHERE id = :id")
    suspend fun updateLeadOffset(id: Long, leadOffsetMinutes: Int?)

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE status = 'SCHEDULED' AND scheduled_at IS NOT NULL")
    suspend fun getActiveScheduledTasks(): List<TaskEntity>

    @Query("UPDATE tasks SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    // calendarEventId 제거 — 캘린더 동기화는 repository가 비동기로 처리
    @Query("""
        UPDATE tasks
        SET status = 'SCHEDULED',
            scheduled_at = :scheduledAt,
            nag_count = 0,
            last_nag_at = NULL,
            snooze_count = 0,
            last_snoozed_at = NULL,
            snooze_until = NULL,
            calendar_sync_status = 'PENDING',
            calendar_retry_count = 0
        WHERE id = :id
    """)
    suspend fun updateToScheduled(id: Long, scheduledAt: Long)

    @Query("UPDATE tasks SET status = 'COMPLETED', completed_at = :completedAt WHERE id = :id")
    suspend fun complete(id: Long, completedAt: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET status = 'DELETED' WHERE id = :id")
    suspend fun softDelete(id: Long)

    @Query("UPDATE tasks SET status = 'BUFFERED' WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("UPDATE tasks SET nag_count = nag_count + 1, last_nag_at = :now WHERE id = :id")
    suspend fun incrementNagCount(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET status = 'BUFFERED', scheduled_at = NULL, snooze_until = NULL WHERE id = :id")
    suspend fun moveToBuffered(id: Long)

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'BUFFERED'")
    suspend fun getBufferedCount(): Int

    /** 캘린더 동기화 결과 저장. 실패일 때만 재시도 횟수를 올리고, 그 외에는 0으로 되돌린다 */
    @Query("""
        UPDATE tasks
        SET calendar_event_id = :eventId,
            calendar_sync_status = :status,
            calendar_last_attempt_at = :now,
            calendar_retry_count = CASE
                WHEN :status = 'FAILED' THEN calendar_retry_count + 1
                ELSE 0
            END
        WHERE id = :taskId
    """)
    suspend fun updateCalendarSync(
        taskId: Long,
        eventId: String?,
        status: String,
        now: Long = System.currentTimeMillis(),
    )

    /** snoozeCount+1, lastSnoozedAt, snoozeUntil 업데이트 */
    @Query("""
        UPDATE tasks
        SET snooze_count = snooze_count + 1,
            last_snoozed_at = :now,
            snooze_until = :snoozeUntil
        WHERE id = :id
    """)
    suspend fun snoozeTask(id: Long, snoozeUntil: Long, now: Long = System.currentTimeMillis())

    /** 시간 재설정: scheduled_at 변경, nag·snooze 상태 초기화, 캘린더 재동기화 */
    @Query("""
        UPDATE tasks
        SET scheduled_at = :scheduledAt,
            nag_count = 0,
            last_nag_at = NULL,
            snooze_count = 0,
            last_snoozed_at = NULL,
            snooze_until = NULL,
            calendar_sync_status = 'PENDING',
            calendar_retry_count = 0
        WHERE id = :id
    """)
    suspend fun rescheduleTask(id: Long, scheduledAt: Long)

    @Query("SELECT snooze_count FROM tasks WHERE id = :id")
    suspend fun getSnoozeCount(id: Long): Int

    /** 캘린더 동기화 실패한 예약 태스크 (재시도 대상, 최대 5회) */
    @Query("""
        SELECT * FROM tasks
        WHERE calendar_sync_status = 'FAILED'
          AND status = 'SCHEDULED'
          AND calendar_retry_count < 5
        ORDER BY calendar_last_attempt_at ASC
        LIMIT 20
    """)
    suspend fun getCalendarSyncFailedTasks(): List<TaskEntity>

    @Query("""
        SELECT * FROM tasks
        WHERE status = 'SCHEDULED'
          AND scheduled_at >= :now
          AND scheduled_at < :endTime
        ORDER BY scheduled_at ASC
    """)
    fun getUpcomingTasks(now: Long, endTime: Long): Flow<List<TaskEntity>>

    @Query("""
        SELECT COUNT(*) FROM tasks
        WHERE status = 'SCHEDULED'
          AND scheduled_at >= :afterTime
    """)
    fun getUpcomingCountAfter(afterTime: Long): Flow<Int>

    @Query("UPDATE tasks SET parsed_title = :title WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String)

    @Query("UPDATE tasks SET recurrence_rule = NULL, recurrence_group_id = NULL WHERE id = :taskId")
    suspend fun removeRecurrence(taskId: Long)

    /** 같은 반복 그룹의 다른 예약 회차 id */
    @Query("""
        SELECT id FROM tasks
        WHERE recurrence_group_id = :groupId
          AND status = 'SCHEDULED'
          AND id != :currentTaskId
    """)
    suspend fun getOtherScheduledRecurrenceIds(groupId: String, currentTaskId: Long): List<Long>

    @Query("SELECT COUNT(*) FROM tasks WHERE status != 'DELETED'")
    suspend fun getTotalCount(): Int
}
