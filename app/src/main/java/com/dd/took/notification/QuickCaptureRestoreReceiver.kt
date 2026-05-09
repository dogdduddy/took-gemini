package com.dd.took.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dd.took.data.local.UserPreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 빠른 캡처 알림이 사용자에 의해 스와이프 삭제되었을 때 호출된다.
 *
 * - action = ACTION_DISMISSED → 5분 후 복원 알람을 등록한다.
 * - action = ACTION_RESTORE  → 설정이 여전히 켜져 있으면 알림을 다시 표시한다.
 */
@AndroidEntryPoint
class QuickCaptureRestoreReceiver : BroadcastReceiver() {

    @Inject lateinit var userPreferences: UserPreferences

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DISMISSED -> scheduleRestore(context)
            ACTION_RESTORE -> {
                val pendingResult = goAsync()
                scope.launch {
                    try {
                        val enabled = userPreferences.settings.first().quickCaptureEnabled
                        if (enabled) {
                            NotificationHelper.showQuickCaptureNotification(context)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_DISMISSED = "com.dd.took.QUICK_CAPTURE_DISMISSED"
        const val ACTION_RESTORE = "com.dd.took.QUICK_CAPTURE_RESTORE"
        private const val RC_RESTORE = 0xCAFD
        private const val RESTORE_DELAY_MS = 5 * 60 * 1000L // 5분

        private fun scheduleRestore(context: Context) {
            val intent = Intent(context, QuickCaptureRestoreReceiver::class.java).apply {
                action = ACTION_RESTORE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                RC_RESTORE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.set(
                AlarmManager.RTC,
                System.currentTimeMillis() + RESTORE_DELAY_MS,
                pendingIntent,
            )
        }

        /** 설정 OFF 시 예약된 복원 알람도 취소한다. */
        fun cancelRestore(context: Context) {
            val intent = Intent(context, QuickCaptureRestoreReceiver::class.java).apply {
                action = ACTION_RESTORE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                RC_RESTORE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            ) ?: return
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
