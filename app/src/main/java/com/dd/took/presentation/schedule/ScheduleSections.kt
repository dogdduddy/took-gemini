package com.dd.took.presentation.schedule

import com.dd.took.domain.model.Task
import com.dd.took.util.AppLanguage
import com.dd.took.util.tr
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** 전체 일정 화면의 한 묶음: '지난 일정' 또는 한 달 */
data class ScheduleSection(
    val key: String,
    val title: String,
    val isPast: Boolean,
    val days: List<ScheduleDay>,
) {
    val taskCount: Int get() = days.sumOf { it.tasks.size }
}

/** 같은 날짜의 일정 묶음 */
data class ScheduleDay(
    val key: String,
    /** "오늘" · "내일" · "모레" 또는 "10월 5일 (월)" */
    val label: String,
    /** 보조 표시: 가까운 날은 날짜, 3일 이후는 "D-n", 지난 날짜는 없음 */
    val caption: String?,
    val tasks: List<Task>,
)

/**
 * 예약된 일정을 날짜별로 묶는다. 오늘 이전 날짜는 '지난 일정' 하나로, 오늘부터는 월별 섹션으로 나눈다.
 * [now]·[zone]을 주입할 수 있어 단위 테스트에서 시각을 고정할 수 있다.
 */
fun buildScheduleSections(
    tasks: List<Task>,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): List<ScheduleSection> {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val tasksByDate = tasks
        .mapNotNull { task -> task.scheduledAt?.let { it to task } }
        .sortedBy { (scheduledAt, _) -> scheduledAt }
        .groupBy(
            keySelector = { (scheduledAt, _) -> Instant.ofEpochMilli(scheduledAt).atZone(zone).toLocalDate() },
            valueTransform = { (_, task) -> task },
        )

    val (pastDays, upcomingDays) = tasksByDate.entries.partition { it.key.isBefore(today) }

    val sections = mutableListOf<ScheduleSection>()
    if (pastDays.isNotEmpty()) {
        sections += ScheduleSection(
            key = "past",
            title = tr("지난 일정", "Past tasks"),
            isPast = true,
            days = pastDays.map { (date, dayTasks) -> scheduleDay(date, dayTasks, today) },
        )
    }
    upcomingDays.groupBy { YearMonth.from(it.key) }.forEach { (month, days) ->
        sections += ScheduleSection(
            key = "month-$month",
            title = if (month.year == today.year) {
                tr("${month.monthValue}월", month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH))
            } else {
                tr(
                    "${month.year}년 ${month.monthValue}월",
                    "${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${month.year}",
                )
            },
            isPast = false,
            days = days.map { (date, dayTasks) -> scheduleDay(date, dayTasks, today) },
        )
    }
    return sections
}

private fun scheduleDay(date: LocalDate, tasks: List<Task>, today: LocalDate): ScheduleDay {
    val dayDiff = ChronoUnit.DAYS.between(today, date)
    val dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.SHORT, if (AppLanguage.isKorean) Locale.KOREAN else Locale.ENGLISH)
    val monthName = date.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    val dateText = if (date.year == today.year) {
        tr("${date.monthValue}월 ${date.dayOfMonth}일 ($dayOfWeek)", "$dayOfWeek, $monthName ${date.dayOfMonth}")
    } else {
        tr(
            "${date.year}년 ${date.monthValue}월 ${date.dayOfMonth}일 ($dayOfWeek)",
            "$dayOfWeek, $monthName ${date.dayOfMonth}, ${date.year}",
        )
    }
    val (label, caption) = when {
        dayDiff < 0 -> dateText to null
        dayDiff == 0L -> tr("오늘", "Today") to dateText
        dayDiff == 1L -> tr("내일", "Tomorrow") to dateText
        dayDiff == 2L -> tr("모레", "In 2 days") to dateText
        else -> dateText to "D-$dayDiff"
    }
    return ScheduleDay(key = "day-$date", label = label, caption = caption, tasks = tasks)
}
