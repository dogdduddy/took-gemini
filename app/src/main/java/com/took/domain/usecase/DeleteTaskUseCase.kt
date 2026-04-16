package com.took.domain.usecase

import com.took.domain.model.LogEvent
import com.took.domain.model.TaskStatus
import com.took.domain.repository.TaskRepository
import javax.inject.Inject

class DeleteTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
) {
    suspend operator fun invoke(taskId: Long) {
        val task = taskRepository.getById(taskId)
        val wasScheduled = task?.status == TaskStatus.SCHEDULED
        taskRepository.softDelete(taskId)

        logEventUseCase { ts, sid ->
            LogEvent.TaskDeleted(
                timestamp = ts,
                sessionId = sid,
                taskId = taskId,
                wasScheduled = wasScheduled,
            )
        }
    }

    suspend fun restore(taskId: Long) {
        taskRepository.restore(taskId)
    }
}
