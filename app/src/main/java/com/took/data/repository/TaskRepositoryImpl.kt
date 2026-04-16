package com.took.data.repository

import com.took.data.local.dao.TaskDao
import com.took.data.local.entity.TaskEntity
import com.took.data.mapper.toDomain
import com.took.domain.model.ParserType
import com.took.domain.model.Task
import com.took.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao,
) : TaskRepository {

    override suspend fun saveBuffered(
        rawInput: String,
        parsedTitle: String,
        parserType: ParserType,
    ): Long = taskDao.insert(
        TaskEntity(
            rawInput = rawInput,
            parsedTitle = parsedTitle,
            parserType = parserType,
        )
    )

    override suspend fun saveScheduled(
        rawInput: String,
        parsedTitle: String,
        scheduledAt: Long,
        parserType: ParserType,
    ): Long = taskDao.insert(
        TaskEntity(
            rawInput = rawInput,
            parsedTitle = parsedTitle,
            scheduledAt = scheduledAt,
            parserType = parserType,
            status = com.took.domain.model.TaskStatus.SCHEDULED,
        )
    )

    override fun getBufferedTasks(): Flow<List<Task>> =
        taskDao.getBufferedTasks().map { list -> list.map { it.toDomain() } }

    override fun getScheduledTasks(): Flow<List<Task>> =
        taskDao.getScheduledTasks().map { list -> list.map { it.toDomain() } }

    override fun getRecentCaptured(limit: Int): Flow<List<Task>> =
        taskDao.getRecentTasks(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): Task? =
        taskDao.getById(id)?.toDomain()

    override suspend fun getActiveScheduledTasks(): List<Task> =
        taskDao.getActiveScheduledTasks().map { it.toDomain() }

    override suspend fun updateToScheduled(id: Long, scheduledAt: Long, calendarEventId: String?) =
        taskDao.updateToScheduled(id, scheduledAt, calendarEventId)

    override suspend fun complete(id: Long) = taskDao.complete(id)

    override suspend fun softDelete(id: Long) = taskDao.softDelete(id)

    override suspend fun restore(id: Long) = taskDao.restore(id)

    override suspend fun incrementNagCount(id: Long) = taskDao.incrementNagCount(id)

    override suspend fun moveToBuffered(id: Long) = taskDao.moveToBuffered(id)
}
