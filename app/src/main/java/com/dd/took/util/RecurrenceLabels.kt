package com.dd.took.util

import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.RecurrenceType
import kotlinx.datetime.DayOfWeek

/** 반복 규칙 표시 문구. "매일", "매주 월·수요일", "격주 화요일", "매달 10일", "매달 말일" */
object RecurrenceLabels {

    fun describe(rule: RecurrenceRule): String = when (rule.type) {
        RecurrenceType.DAILY -> "매일"
        RecurrenceType.WEEKLY -> describeWeekly(rule.daysOfWeek, rule.interval)
        RecurrenceType.MONTHLY -> "매달 ${dayOfMonthLabel(rule.dayOfMonth)}"
    }

    /**
     * 요일마다 규칙이 따로 있는 "매주 월, 수" 같은 일정을 한 문구로 합친다.
     * 규칙이 없으면 null.
     */
    fun describeAll(rules: List<RecurrenceRule>): String? {
        if (rules.isEmpty()) return null
        if (rules.any { it.type == RecurrenceType.DAILY }) return "매일"
        val first = rules.first()
        return when {
            rules.all { it.type == RecurrenceType.WEEKLY && it.interval == first.interval } ->
                describeWeekly(rules.flatMap { it.daysOfWeek }.toSet(), first.interval)
            rules.all { it.type == RecurrenceType.MONTHLY } -> {
                val days = rules.map { it.dayOfMonth }.distinct().sorted()
                "매달 " + days.joinToString("·") { dayOfMonthLabel(it) }
            }
            else -> describe(first) + " 외"
        }
    }

    private fun describeWeekly(days: Set<DayOfWeek>, interval: Int): String {
        val prefix = if (interval == 1) "매주" else "격주"
        val names = days.sortedBy { it.value }.map { dayName(it) }
        val nameSet = names.toSet()
        return when {
            nameSet.isEmpty() -> prefix
            nameSet == setOf("토", "일") -> "$prefix 주말"
            nameSet == setOf("월", "화", "수", "목", "금") -> "$prefix 평일"
            else -> "$prefix ${names.joinToString("·")}요일"
        }
    }

    private fun dayOfMonthLabel(day: Int): String = if (day >= 31) "말일" else "${day}일"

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
}
