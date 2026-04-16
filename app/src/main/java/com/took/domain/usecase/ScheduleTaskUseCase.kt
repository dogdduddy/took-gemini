package com.took.domain.usecase

import com.took.domain.model.LogEvent
import com.took.domain.repository.TaskRepository
import javax.inject.Inject

class ScheduleTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
) {
    suspend operator fun invoke(
        taskId: Long,
        scheduledAt: Long,
        calendarEventId: String? = null,
        source: String = "buffer_screen",
    ) {
        taskRepository.updateToScheduled(taskId, scheduledAt, calendarEventId)

        logEventUseCase { ts, sid ->
            LogEvent.TaskScheduled(
                timestamp = ts,
                sessionId = sid,
                taskId = taskId,
                scheduledAt = scheduledAt,
                source = source,
            )
        }
    }
}
