package com.dd.took.domain.usecase

import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.repository.TaskRepository
import javax.inject.Inject

class DeleteTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
    private val analyticsLogger: AnalyticsLogger,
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
        analyticsLogger.logEvent(
            AnalyticsEvents.TASK_DELETED,
            mapOf(AnalyticsEvents.Param.WAS_SCHEDULED to wasScheduled.toString()),
        )
    }

    suspend fun restore(taskId: Long) {
        taskRepository.restore(taskId)
    }
}
