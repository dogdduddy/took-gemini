package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.usecase.CaptureResult
import com.dd.took.domain.usecase.CaptureTaskUseCase
import com.dd.took.util.tr
import com.dd.took.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class QuickCaptureReceiver : BroadcastReceiver() {

    @Inject lateinit var captureTaskUseCase: CaptureTaskUseCase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val remoteInput = RemoteInput.getResultsFromIntent(intent)
        val text = remoteInput?.getCharSequence(NotificationHelper.KEY_QUICK_CAPTURE_TEXT)
            ?.toString()?.trim()

        if (text.isNullOrBlank()) {
            // 입력 없음 → 상주 알림 복원
            NotificationHelper.showQuickCaptureNotification(context)
            return
        }

        val pendingResult = goAsync()

        scope.launch {
            try {
                val result = captureTaskUseCase.commit(
                    rawInput = text,
                    source = AnalyticsEvents.Source.NOTIFICATION,
                )

                val feedback = when (result) {
                    is CaptureResult.Scheduled -> tr("\"${result.title}\" 등록됨", "Added \"${result.title}\"")
                    is CaptureResult.CompletedScheduled -> tr("\"${result.title}\" 등록됨 (과거)", "Added \"${result.title}\" (past)")
                    is CaptureResult.Buffered -> tr("\"${result.title}\" 나중에로 옮겼어요", "Moved \"${result.title}\" to Later")
                    is CaptureResult.ScheduledRecurring -> tr("\"${result.title}\" 반복 등록됨", "Added \"${result.title}\" as repeating")
                    is CaptureResult.ScheduledWithPremiumHint -> tr("\"${result.title}\" 등록됨", "Added \"${result.title}\"")
                    is CaptureResult.MultiScheduled -> tr("\"${result.title}\" 일정 ${result.scheduledTimes.size}개 등록됨", "Added \"${result.title}\" (${result.scheduledTimes.size} tasks)")
                    is CaptureResult.BufferedWithCalendarHint -> tr("\"${result.title}\" 나중에로 옮겼어요", "Moved \"${result.title}\" to Later")
                    is CaptureResult.BufferedWithPremiumCalendarHint -> tr("\"${result.title}\" 나중에로 옮겼어요", "Moved \"${result.title}\" to Later")
                    is CaptureResult.Empty -> tr("입력이 비어있어요", "The input is empty")
                }

                // 결과 알림을 잠시 보여준 뒤 상주 알림으로 복원
                NotificationHelper.showQuickCaptureResult(context, feedback)
                WidgetUpdater.update(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
