package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dd.took.data.local.TookDatabase
import com.dd.took.data.local.UserPreferences
import com.dd.took.domain.model.TaskStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NagAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var database: TookDatabase
    @Inject lateinit var userPreferences: UserPreferences

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId == -1L) return

        val pendingResult = goAsync()

        scope.launch {
            try {
                val task = database.taskDao().getById(taskId)
                if (task == null ||
                    task.status == TaskStatus.COMPLETED ||
                    task.status == TaskStatus.DELETED
                ) {
                    return@launch
                }

                // 최대 nag 횟수 초과 → 버퍼로 복귀
                if (task.nagCount >= NagScheduler.MAX_NAG_COUNT) {
                    database.taskDao().moveToBuffered(taskId)
                    NotificationHelper.cancelNagNotification(context, taskId)
                    return@launch
                }

                // 알림 표시
                NotificationHelper.showNagNotification(
                    context = context,
                    taskId = taskId,
                    title = task.parsedTitle,
                    nagCount = task.nagCount,
                    snoozeCount = task.snoozeCount,
                )

                // nag 카운트 증가
                database.taskDao().incrementNagCount(taskId)

                // 다음 nag 예약
                val settings = userPreferences.settings.first()
                NagScheduler.scheduleNextNag(context, taskId, settings.nagIntervalMinutes)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
