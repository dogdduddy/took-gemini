package com.dd.took.util

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** 입력 미리보기 칩 문구 */
object CapturePreviewLabels {

    private const val DAY_NAMES = "월화수목금토일"

    /**
     * 날짜 칩. 가까운 날은 "오늘(수)", "내일(목)", "모레(금)",
     * 그 밖에는 "11월 9일(월)", 다른 해면 "2027년 1월 5일(화)".
     */
    fun dateChip(
        epochMillis: Long,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val dow = DAY_NAMES[date.dayOfWeek.value - 1]
        return when (ChronoUnit.DAYS.between(today, date)) {
            0L -> "오늘($dow)"
            1L -> "내일($dow)"
            2L -> "모레($dow)"
            else -> if (date.year == today.year) {
                "${date.monthValue}월 ${date.dayOfMonth}일($dow)"
            } else {
                "${date.year}년 ${date.monthValue}월 ${date.dayOfMonth}일($dow)"
            }
        }
    }

    /**
     * 시간 칩. "오후 9:00", 소요 시간이 있으면 "오후 2:00–4:00",
     * 오전·오후가 바뀌면 "오전 11:00–오후 1:00".
     */
    fun timeChip(
        epochMillis: Long,
        durationMinutes: Int? = null,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val start = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
        val startLabel = "${period(start.hour)} ${clock(start.hour, start.minute)}"
        if (durationMinutes == null || durationMinutes <= 0) return startLabel
        val end = start.plusMinutes(durationMinutes.toLong())
        val endLabel = if (period(end.hour) == period(start.hour)) {
            clock(end.hour, end.minute)
        } else {
            "${period(end.hour)} ${clock(end.hour, end.minute)}"
        }
        return "$startLabel–$endLabel"
    }

    private fun period(hour: Int): String = if (hour < 12) "오전" else "오후"

    private fun clock(hour: Int, minute: Int): String {
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return "%d:%02d".format(hour12, minute)
    }
}
