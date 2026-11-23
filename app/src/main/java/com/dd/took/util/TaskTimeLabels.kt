package com.dd.took.util

import com.dd.took.domain.model.Task
import com.dd.took.domain.model.alarmAt
import java.util.Calendar
import java.util.Locale

/**
 * 일정 시각·알림 시각·소요 시간 표시용 문구.
 * 시각 자체는 기존 포맷(toDisplayTime, RelativeDateFormatter)을 그대로 쓴다.
 */
object TaskTimeLabels {

    /** 알림 오프셋 문구. -60 → "1시간 전", -90 → "1시간 30분 전", 10 → "10분 후" */
    fun offsetLabel(offsetMinutes: Int): String {
        val abs = kotlin.math.abs(offsetMinutes)
        val hours = abs / 60
        val minutes = abs % 60
        if (!AppLanguage.isKorean) {
            // "1 hr before", "1 hr 30 min before", "10 min after"
            val amountEn = listOfNotNull(
                "$hours hr".takeIf { hours > 0 },
                "$minutes min".takeIf { minutes > 0 },
            ).joinToString(" ")
            return if (offsetMinutes < 0) "$amountEn before" else "$amountEn after"
        }
        val amount = buildString {
            if (hours > 0) append("${hours}시간")
            if (minutes > 0) {
                if (hours > 0) append(' ')
                append("${minutes}분")
            }
        }
        return if (offsetMinutes < 0) "$amount 전" else "$amount 후"
    }

    /** 칩용 시각 문구. 13:00 → "오후 1시", 09:30 → "오전 9시 30분" */
    fun clockLabel(epochMillis: Long): String {
        val cal = Calendar.getInstance(Locale.KOREA).apply { timeInMillis = epochMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val period = if (hour < 12) "오전" else "오후"
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        if (!AppLanguage.isKorean) {
            // "1 PM", "9:30 AM"
            val periodEn = if (hour < 12) "AM" else "PM"
            return if (minute == 0) "$hour12 $periodEn" else "%d:%02d %s".format(hour12, minute, periodEn)
        }
        return if (minute == 0) "$period ${hour12}시" else "$period ${hour12}시 ${minute}분"
    }

    /** 알림 시각 제안 칩 문구. "1시간 전(오후 1시)에 알릴까요?" */
    fun leadSuggestionLabel(scheduledAt: Long, offsetMinutes: Int): String {
        val alarmAt = scheduledAt + offsetMinutes * 60_000L
        return tr(
            "${offsetLabel(offsetMinutes)}(${clockLabel(alarmAt)})에 알릴까요?",
            "Remind you ${offsetLabel(offsetMinutes)} (${clockLabel(alarmAt)})?",
        )
    }

    /** 제안 적용 후 칩 문구. "오후 1시에 알려드릴게요" */
    fun leadConfirmedLabel(scheduledAt: Long, offsetMinutes: Int): String {
        val alarmAt = scheduledAt + offsetMinutes * 60_000L
        return tr("${clockLabel(alarmAt)}에 알려드릴게요", "I'll remind you at ${clockLabel(alarmAt)}")
    }

    /** 시각 범위. 소요 시간이 있으면 "14:00–15:00", 없으면 "14:00" */
    fun timeRange(scheduledAt: Long, durationMinutes: Int?): String {
        val start = scheduledAt.toDisplayTime()
        if (durationMinutes == null || durationMinutes <= 0) return start
        val end = (scheduledAt + durationMinutes * 60_000L).toDisplayTime()
        return "$start–$end"
    }

    /** 날짜 포함 일정 문구. "오늘 14:00–15:00" */
    fun relativeRange(
        scheduledAt: Long,
        durationMinutes: Int?,
        now: Long = System.currentTimeMillis(),
    ): String {
        val base = RelativeDateFormatter.format(scheduledAt, now)
        if (durationMinutes == null || durationMinutes <= 0) return base
        val end = (scheduledAt + durationMinutes * 60_000L).toDisplayTime()
        return "$base–$end"
    }

    /**
     * 일정·알림 분리 문구. 알림 오프셋이 없으면 일정 시각만.
     * 예: "일정 14:00–15:00 · 알림 13:00"
     */
    fun scheduleAndAlarm(task: Task): String? {
        val scheduledAt = task.scheduledAt ?: return null
        val schedule = timeRange(scheduledAt, task.durationMinutes)
        val alarmAt = task.alarmAt()
        if (task.leadOffsetMinutes == null || alarmAt == null) return schedule
        return tr(
            "일정 $schedule · 알림 ${alarmAt.toDisplayTime()}",
            "Task $schedule · Reminder ${alarmAt.toDisplayTime()}",
        )
    }
}
