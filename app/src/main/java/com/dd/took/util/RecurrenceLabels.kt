package com.dd.took.util

import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.RecurrenceType
import kotlinx.datetime.DayOfWeek

/** 반복 규칙 표시 문구. "매일", "매주 월·수요일", "격주 화요일", "매달 10일", "매달 말일" */
object RecurrenceLabels {

    fun describe(rule: RecurrenceRule): String = when (rule.type) {
        RecurrenceType.DAILY -> tr("매일", "Every day")
        RecurrenceType.WEEKLY -> describeWeekly(rule.daysOfWeek, rule.interval)
        RecurrenceType.MONTHLY -> describeMonthly(listOf(rule.dayOfMonth))
    }

    /**
     * 요일마다 규칙이 따로 있는 "매주 월, 수" 같은 일정을 한 문구로 합친다.
     * 규칙이 없으면 null.
     */
    fun describeAll(rules: List<RecurrenceRule>): String? {
        if (rules.isEmpty()) return null
        if (rules.any { it.type == RecurrenceType.DAILY }) return tr("매일", "Every day")
        val first = rules.first()
        return when {
            rules.all { it.type == RecurrenceType.WEEKLY && it.interval == first.interval } ->
                describeWeekly(rules.flatMap { it.daysOfWeek }.toSet(), first.interval)
            rules.all { it.type == RecurrenceType.MONTHLY } ->
                describeMonthly(rules.map { it.dayOfMonth }.distinct().sorted())
            else -> tr(describe(first) + " 외", describe(first) + " and more")
        }
    }

    private fun describeMonthly(days: List<Int>): String = tr(
        "매달 " + days.joinToString("·") { dayOfMonthLabel(it) },
        "Every month on " + days.joinToString(", ") { dayOfMonthLabelEn(it) },
    )

    private fun describeWeekly(days: Set<DayOfWeek>, interval: Int): String {
        val sorted = days.sortedBy { it.value }
        if (!AppLanguage.isKorean) {
            val prefixEn = if (interval == 1) "Every" else "Every other"
            return when {
                sorted.isEmpty() -> "$prefixEn week"
                days == WEEKEND -> "$prefixEn weekend"
                days == WEEKDAYS -> "$prefixEn weekday"
                else -> "$prefixEn " + sorted.joinToString(", ") { dayNameEn(it) }
            }
        }
        val prefix = if (interval == 1) "매주" else "격주"
        val names = sorted.map { dayName(it) }
        return when {
            names.isEmpty() -> prefix
            days == WEEKEND -> "$prefix 주말"
            days == WEEKDAYS -> "$prefix 평일"
            else -> "$prefix ${names.joinToString("·")}요일"
        }
    }

    private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    private val WEEKDAYS = setOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
    )

    private fun dayOfMonthLabel(day: Int): String = if (day >= 31) "말일" else "${day}일"

    private fun dayOfMonthLabelEn(day: Int): String = if (day >= 31) "the last day" else "day $day"

    private fun dayName(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "월"
        DayOfWeek.TUESDAY -> "화"
        DayOfWeek.WEDNESDAY -> "수"
        DayOfWeek.THURSDAY -> "목"
        DayOfWeek.FRIDAY -> "금"
        DayOfWeek.SATURDAY -> "토"
        DayOfWeek.SUNDAY -> "일"
        else -> ""
    }

    private fun dayNameEn(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
        DayOfWeek.SUNDAY -> "Sun"
        else -> ""
    }
}
