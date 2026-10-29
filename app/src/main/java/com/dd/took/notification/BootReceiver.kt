package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dd.took.data.local.TookDatabase
import com.dd.took.data.local.UserPreferences
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.model.alarmTimeOf
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var database: TookDatabase
    @Inject lateinit var userPreferences: UserPreferences

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pendingResult = goAsync()

        scope.launch {
            try {
                val settings = userPreferences.settings.first()

                // 예약된 태스크 알람 재등록
                val scheduledTasks = database.taskDao().getActiveScheduledTasks()
                val now = System.currentTimeMillis()

                scheduledTasks
                    .filter { it.status == TaskStatus.SCHEDULED && it.scheduledAt != null }
                    .forEach { task ->
                        // 알림 오프셋 반영한 알림 시각 (스누즈 중이면 재알림 시각 우선)
                        val alarmAt = task.snoozeUntil?.takeIf { it > now }
                            ?: alarmTimeOf(task.scheduledAt!!, task.leadOffsetMinutes)
                        // 이미 지난 시간이면 즉시 nag
                        val triggerAt = if (alarmAt <= now) now + 1_000L else alarmAt
                        NagScheduler.scheduleNag(context, task.id, triggerAt)
                    }

                // 나이트 리뷰 재등록
                NightReviewScheduler.schedule(
                    context,
                    settings.nightReviewHour,
                    settings.nightReviewMinute,
                )

                // 빠른 캡처 상주 알림 복원
                if (settings.quickCaptureEnabled) {
                    NotificationHelper.showQuickCaptureNotification(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
