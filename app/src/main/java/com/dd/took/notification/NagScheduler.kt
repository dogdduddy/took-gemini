package com.dd.took.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object NagScheduler {
    const val MAX_NAG_COUNT = 20

    /** 최초 스케줄 또는 다음 nag 예약 */
    fun scheduleNag(context: Context, taskId: Long, triggerAtMs: Long) {
        val intent = Intent(context, NagAlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                // 정확한 알람 권한 없음 → 근사치 알람으로 폴백
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                return
            }
        }

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMs,
            pendingIntent,
        )
    }

    /** 다음 nag 예약 (현재+intervalMinutes) */
    fun scheduleNextNag(context: Context, taskId: Long, intervalMinutes: Int) {
        val nextTrigger = System.currentTimeMillis() + intervalMinutes * 60_000L
        scheduleNag(context, taskId, nextTrigger)
    }

    fun cancelNag(context: Context, taskId: Long) {
        val intent = Intent(context, NagAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}
