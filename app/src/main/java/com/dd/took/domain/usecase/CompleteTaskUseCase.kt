package com.dd.took.domain.usecase

import android.util.Log
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.model.ParserType
import com.dd.took.domain.repository.ParserAnalyticsRepository
import com.dd.took.domain.repository.TaskRepository
import javax.inject.Inject

class CompleteTaskUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
    private val parserAnalyticsRepository: ParserAnalyticsRepository,
    private val analyticsLogger: AnalyticsLogger,
) {
    suspend operator fun invoke(taskId: Long, nagCount: Int = 0) {
        val task = taskRepository.getById(taskId)
        taskRepository.complete(taskId)

        Log.d("Test", "Complete")

        if (task != null && task.parserType == ParserType.LOCAL) {
            Log.d("Test", "Local")
            val latency = System.currentTimeMillis() - task.createdAt
            if (latency < 10_000) {
                Log.d("Test", "Latency")
                val isSuspicious = task.scheduledAt == null ||
                    (task.scheduledAt > System.currentTimeMillis() + 60_000)
                if (isSuspicious) {
                    Log.d("Test", "Logging")
                    parserAnalyticsRepository.logSuspiciousQuickComplete(
                        rawInput = task.rawInput,
                        parsedTitle = task.parsedTitle,
                        scheduledAt = task.scheduledAt,
                        parserUsed = task.parserType,
                        completionLatencyMs = latency,
                        nagCount = nagCount,
                    )
                }
            }
        }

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

        if (nagCount > 0) {
            analyticsLogger.logEvent(
                AnalyticsEvents.NAG_COMPLETED,
                mapOf(AnalyticsEvents.Param.NAG_COUNT to nagCount.toString()),
            )
        }
        analyticsLogger.logEvent(
            AnalyticsEvents.TASK_COMPLETED,
            mapOf(
                AnalyticsEvents.Param.SOURCE to
                    if (nagCount > 0) AnalyticsEvents.Source.NAG else AnalyticsEvents.Source.MANUAL,
                AnalyticsEvents.Param.WAS_SCHEDULED to (task?.scheduledAt != null).toString(),
            ),
        )
    }
}
