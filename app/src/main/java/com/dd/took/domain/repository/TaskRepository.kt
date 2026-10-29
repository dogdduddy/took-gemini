package com.dd.took.domain.repository

import com.dd.took.domain.model.ParserType
import com.dd.tookparser.RecurrenceRule
import com.dd.took.domain.model.Task
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    suspend fun saveBuffered(rawInput: String, parsedTitle: String, parserType: ParserType): Long
    suspend fun saveScheduled(
        rawInput: String,
        parsedTitle: String,
        scheduledAt: Long,
        parserType: ParserType,
        recurrenceRule: RecurrenceRule? = null,
        recurrenceGroupId: String? = null,
        durationMinutes: Int? = null,
        leadOffsetMinutes: Int? = null,
    ): Long
    suspend fun saveCompletedScheduled(
        rawInput: String,
        parsedTitle: String,
        scheduledAt: Long,
        parserType: ParserType,
        recurrenceRule: RecurrenceRule? = null,
        recurrenceGroupId: String? = null,
        durationMinutes: Int? = null,
    ): Long

    fun getBufferedTasks(): Flow<List<Task>>
    fun getScheduledTasks(): Flow<List<Task>>

    /** 오늘 표시 대상 태스크 (삭제 제외), 시간순 */
    fun getRecentCaptured(limit: Int = Int.MAX_VALUE): Flow<List<Task>>

    suspend fun getById(id: Long): Task?
    suspend fun getActiveScheduledTasks(): List<Task>

    suspend fun updateToScheduled(id: Long, scheduledAt: Long)
    suspend fun reschedule(id: Long, scheduledAt: Long)
    suspend fun complete(id: Long)
    suspend fun softDelete(id: Long)
    suspend fun restore(id: Long)
    suspend fun incrementNagCount(id: Long)
    suspend fun moveToBuffered(id: Long)
    suspend fun snoozeTask(id: Long, snoozeMinutes: Int)

    fun getUpcomingTasks(withinDays: Int = 7): Flow<List<Task>>
    fun getUpcomingCountBeyond(withinDays: Int = 7): Flow<Int>

    suspend fun updateTitle(id: Long, title: String)

    /** 알림 오프셋 저장 후 알림 재스케줄. null이면 일정 시각에 알림 */
    suspend fun updateLeadOffset(id: Long, leadOffsetMinutes: Int?)

    /** 반복 중단: recurrenceRule 삭제 (현재 태스크는 단발성으로 유지) */
    suspend fun stopRecurrence(taskId: Long)

    /** 반복 그룹 전체 삭제: 현재 태스크 + 같은 그룹의 미래 인스턴스 전부 */
    suspend fun deleteRecurrenceGroup(taskId: Long)

    suspend fun getTotalTaskCount(): Int
}
