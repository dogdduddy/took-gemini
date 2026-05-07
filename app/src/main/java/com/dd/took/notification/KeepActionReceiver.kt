package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 알림 "유지" 버튼 — 알림만 닫고 nag 사이클을 그대로 유지.
 * NagScheduler는 이미 다음 알람을 예약해둔 상태이므로 별도 재예약 불필요.
 */
class KeepActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId == -1L) return
        NotificationHelper.cancelNagNotification(context, taskId)
    }
}
