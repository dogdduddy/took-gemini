package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.repository.TaskRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BufferMoveActionReceiver : BroadcastReceiver() {

    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var analyticsLogger: AnalyticsLogger

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId == -1L) return

        val pendingResult = goAsync()

        scope.launch {
            try {
                val nagCount = taskRepository.getById(taskId)?.nagCount ?: 0
                // 알람·알림·캘린더 이벤트 정리는 repository가 처리한다
                taskRepository.moveToBuffered(taskId)
                analyticsLogger.logEvent(
                    AnalyticsEvents.NAG_MOVED_TO_BUFFER,
                    mapOf(AnalyticsEvents.Param.NAG_COUNT to nagCount.toString()),
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
