package com.dd.took.data.repository

import com.dd.took.data.local.dao.LaterSuggestionDao
import com.dd.took.data.local.entity.LaterSuggestionEntity
import com.dd.took.data.mapper.toDomain
import com.dd.took.domain.later.CompletedTaskRecord
import com.dd.took.domain.later.LaterPlanRepository
import com.dd.took.domain.later.LaterSuggestion
import com.dd.took.domain.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LaterPlanRepositoryImpl @Inject constructor(
    private val dao: LaterSuggestionDao,
) : LaterPlanRepository {

    override fun observePending(): Flow<List<LaterSuggestion>> =
        dao.observePending().map { rows ->
            rows.map { LaterSuggestion(it.taskId, it.timeExpression, it.scheduledAt, it.reason) }
        }

    override suspend fun tasksNeedingSuggestion(limit: Int): List<Task> =
        dao.tasksNeedingSuggestion(limit).map { it.toDomain() }

    override suspend fun recentCompleted(limit: Int): List<CompletedTaskRecord> =
        dao.recentCompleted(limit).mapNotNull { task ->
            task.completedAt?.let { CompletedTaskRecord(task.parsedTitle, it, task.snoozeCount) }
        }

    override suspend fun save(suggestions: List<LaterSuggestion>) {
        if (suggestions.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.upsert(
            suggestions.map {
                LaterSuggestionEntity(
                    taskId = it.taskId,
                    timeExpression = it.timeExpression,
                    scheduledAt = it.scheduledAt,
                    reason = it.reason,
                    status = LaterSuggestionEntity.PENDING,
                    createdAt = now,
                )
            },
        )
    }

    override suspend fun markSkipped(taskIds: List<Long>) {
        if (taskIds.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.upsert(
            taskIds.map {
                LaterSuggestionEntity(
                    taskId = it,
                    timeExpression = "",
                    scheduledAt = 0L,
                    reason = "",
                    status = LaterSuggestionEntity.SKIPPED,
                    createdAt = now,
                )
            },
        )
    }

    override suspend fun decline(taskId: Long) = dao.decline(taskId)

    override suspend fun remove(taskId: Long) = dao.delete(taskId)

    override suspend fun clearStale(now: Long) =
        dao.clearStale(now = now, skippedBefore = now - SKIP_RETRY_AFTER_MS)

    override suspend fun pendingCount(): Int = dao.pendingCountForLater()

    private companion object {
        const val SKIP_RETRY_AFTER_MS = 24L * 60 * 60 * 1000
    }
}
