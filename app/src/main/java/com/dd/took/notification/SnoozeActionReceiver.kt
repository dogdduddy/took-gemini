package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dd.took.data.local.TookDatabase
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.model.TaskStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SnoozeActionReceiver : BroadcastReceiver() {

    @Inject lateinit var database: TookDatabase
    @Inject lateinit var analyticsLogger: AnalyticsLogger

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        val snoozeMinutes = intent.getIntExtra(NotificationHelper.EXTRA_SNOOZE_MINUTES, 30)
        if (taskId == -1L) return

        val pendingResult = goAsync()

        scope.launch {
            try {
                val task = database.taskDao().getById(taskId)
                if (task == null ||
                    task.status == TaskStatus.COMPLETED ||
                    task.status == TaskStatus.DELETED
                ) return@launch

                val snoozeUntil = System.currentTimeMillis() + snoozeMinutes * 60_000L
                database.taskDao().snoozeTask(taskId, snoozeUntil)

                // 스누즈 시각에 다시 알람 예약
                NagScheduler.scheduleNag(context, taskId, snoozeUntil)
                NotificationHelper.cancelNagNotification(context, taskId)

                analyticsLogger.logEvent(
                    AnalyticsEvents.NAG_SNOOZED,
                    mapOf(
                        AnalyticsEvents.Param.NAG_COUNT to task.nagCount.toString(),
                        AnalyticsEvents.Param.SNOOZE_MINUTES to snoozeMinutes.toString(),
                    ),
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
