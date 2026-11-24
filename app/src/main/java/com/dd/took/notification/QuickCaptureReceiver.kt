package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.usecase.CaptureTaskUseCase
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
                    // 알림에서 보낸 입력은 앱이 화면에 없는 상태에서 처리된다. 온디바이스 추론은 포그라운드에서만 된다
                    inForeground = false,
                )

                val feedback = result.toShortFeedback()

                // 결과 알림을 잠시 보여준 뒤 상주 알림으로 복원
                NotificationHelper.showQuickCaptureResult(context, feedback)
                WidgetUpdater.update(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
