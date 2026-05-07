package com.dd.took.domain.usecase

import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.repository.TaskRepository
import javax.inject.Inject

class CompleteTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
) {
    suspend operator fun invoke(taskId: Long, nagCount: Int = 0) {
        taskRepository.complete(taskId)

        logEventUseCase { ts, sid ->
            LogEvent.NagCompleted(
                timestamp = ts,
                sessionId = sid,
                taskId = taskId,
                nagCount = nagCount,
            )
        }
        logEventUseCase { ts, sid ->
            LogEvent.TaskCompleted(
                timestamp = ts,
                sessionId = sid,
                taskId = taskId,
            )
        }
    }
}
