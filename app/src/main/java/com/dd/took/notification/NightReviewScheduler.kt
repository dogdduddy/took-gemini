package com.dd.took.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object NightReviewScheduler {
    private const val REQUEST_CODE = 0x2210
    private const val REQUEST_CODE_PREPARE = 0x2211

    /** 나이트 리뷰 알림 전에 "나중에" 정리 제안을 준비하라는 알람 */
    const val ACTION_PREPARE = "com.dd.took.action.PREPARE_LATER_PLAN"

    /** 알림보다 이만큼 먼저 제안을 준비하기 시작한다 */
    private const val PREPARE_LEAD_MS = 15L * 60 * 1000

    fun schedule(context: Context, hour: Int, minute: Int) {
        val triggerAtMs = nextTriggerAt(hour, minute)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = pendingIntent(context)

        schedulePrepare(context, alarmManager, triggerAtMs - PREPARE_LEAD_MS)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !alarmManager.canScheduleExactAlarms()
        ) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            return
        }

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMs,
            pendingIntent,
        )
    }

    /** 준비 시각이 이미 지났으면(알림까지 15분도 안 남음) 지금 바로 준비를 시작한다 */
    private fun schedulePrepare(context: Context, alarmManager: AlarmManager, prepareAtMs: Long) {
        if (prepareAtMs <= System.currentTimeMillis()) {
            LaterPlanWorker.enqueue(context)
            return
        }
        val pendingIntent = preparePendingIntent(context, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, prepareAtMs, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, prepareAtMs, pendingIntent)
        }
    }

    private fun preparePendingIntent(context: Context, flag: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_PREPARE,
            Intent(context, NightReviewAlarmReceiver::class.java).setAction(ACTION_PREPARE),
            flag or PendingIntent.FLAG_IMMUTABLE,
        )

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        preparePendingIntent(context, PendingIntent.FLAG_NO_CREATE)?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, NightReviewAlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, NightReviewAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun nextTriggerAt(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis
    }
}
