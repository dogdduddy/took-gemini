package com.dd.took.domain.usecase

import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.analytics.hourOfDay
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.repository.TaskRepository
import javax.inject.Inject

class ScheduleTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
    private val analyticsLogger: AnalyticsLogger,
) {
    suspend operator fun invoke(
        taskId: Long,
        scheduledAt: Long,
        source: String = "buffer_screen",
    ) {
        taskRepository.updateToScheduled(taskId, scheduledAt)

        logEventUseCase { ts, sid ->
            LogEvent.TaskScheduled(
                timestamp = ts,
                sessionId = sid,
                taskId = taskId,
                scheduledAt = scheduledAt,
                source = source,
            )
        }
        analyticsLogger.logEvent(
            AnalyticsEvents.TASK_SCHEDULED,
            mapOf(
                AnalyticsEvents.Param.SOURCE to source,
                AnalyticsEvents.Param.SCHEDULED_HOUR to hourOfDay(scheduledAt),
            ),
        )
    }
}
