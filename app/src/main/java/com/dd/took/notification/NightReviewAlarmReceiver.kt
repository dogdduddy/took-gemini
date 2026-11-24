package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dd.took.data.local.TookDatabase
import com.dd.took.data.local.UserPreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NightReviewAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var database: TookDatabase
    @Inject lateinit var userPreferences: UserPreferences

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == NightReviewScheduler.ACTION_PREPARE) {
            // 알림 15분 전: "나중에" 정리 제안을 백그라운드에서 미리 준비한다
            LaterPlanWorker.enqueue(context)
            return
        }
        val pendingResult = goAsync()

        scope.launch {
            try {
                val bufferCount = database.taskDao().getBufferedCount()
                if (bufferCount > 0) {
                    val suggestionCount = database.laterSuggestionDao().pendingCountForLater()
                    NotificationHelper.showNightReviewNotification(context, bufferCount, suggestionCount)
                }

                val settings = userPreferences.settings.first()
                NightReviewScheduler.schedule(
                    context,
                    settings.nightReviewHour,
                    settings.nightReviewMinute,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
