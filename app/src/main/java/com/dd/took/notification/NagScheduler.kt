package com.dd.took.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.dd.took.data.local.entity.TaskEntity
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.model.alarmTimeOf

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

    /** 이 일정의 알람이 이미 등록되어 있는지 */
    fun isNagScheduled(context: Context, taskId: Long): Boolean =
        PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            Intent(context, NagAlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) != null

    /**
     * 예약 상태 일정의 알람을 다시 등록한다. 재부팅, 앱 업데이트, 백업 복원, 강제 종료 뒤에는
     * 시스템에 등록해 둔 알람이 사라지므로 DB를 기준으로 되살려야 한다.
     *
     * @param onlyMissing true면 알람이 없는 일정만 등록한다. 앱을 켤 때마다 호출해도
     *   진행 중인 알림 주기를 건드리지 않는다.
     * @return 새로 등록한 알람 수
     */
    fun restoreAlarms(
        context: Context,
        tasks: List<TaskEntity>,
        onlyMissing: Boolean,
        now: Long = System.currentTimeMillis(),
    ): Int {
        var restored = 0
        tasks.forEach { task ->
            val scheduledAt = task.scheduledAt
            if (task.status != TaskStatus.SCHEDULED || scheduledAt == null) return@forEach
            if (onlyMissing && isNagScheduled(context, task.id)) return@forEach

            // 알림 오프셋 반영한 알림 시각 (스누즈 중이면 재알림 시각 우선)
            val alarmAt = task.snoozeUntil?.takeIf { it > now }
                ?: alarmTimeOf(scheduledAt, task.leadOffsetMinutes)
            // 이미 지난 시간이면 즉시 nag
            scheduleNag(context, task.id, if (alarmAt <= now) now + 1_000L else alarmAt)
            restored++
        }
        return restored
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
