package com.dd.took.domain.parser

import java.util.Calendar

class LifeSegmentResolver(
    private val schedule: LifeSchedule,
    private val isPremium: Boolean = false,
) {
    fun resolve(input: String): SegmentMatch? {
        val today = Calendar.getInstance()
        val dayOfWeek = today.get(Calendar.DAY_OF_WEEK)

        for (segment in LifeSegment.entries) {
            val sortedPatterns = segment.triggerPatterns.sortedByDescending { it.length }
            for (pattern in sortedPatterns) {
                val index = input.indexOf(pattern)
                if (index == -1) continue

                val resolvedTime = resolveTime(segment) ?: continue

                val offset = TimeOffsetParser.parse(input)
                val finalHour: Int
                val finalMinute: Int
                if (offset != null) {
                    val totalMinutes = resolvedTime.hour * 60 + resolvedTime.minute + offset.offsetMinutes
                    val adjusted = if (totalMinutes < 0) totalMinutes + 24 * 60 else totalMinutes
                    finalHour = (adjusted / 60) % 24
                    finalMinute = adjusted % 60
                } else {
                    finalHour = resolvedTime.hour
                    finalMinute = resolvedTime.minute
                }

                val resolvedDate = if (segment.activeDays.isNotEmpty() && dayOfWeek !in segment.activeDays) {
                    findNextActiveDay(today, segment.activeDays)
                } else {
                    today
                }

                val cal = resolvedDate.clone() as Calendar
                cal.set(Calendar.HOUR_OF_DAY, finalHour)
                cal.set(Calendar.MINUTE, finalMinute)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)

                if (cal.timeInMillis <= System.currentTimeMillis()) {
                    if (segment.activeDays.isNotEmpty()) {
                        val nextDay = findNextActiveDay(today, segment.activeDays)
                        cal.set(Calendar.YEAR, nextDay.get(Calendar.YEAR))
                        cal.set(Calendar.MONTH, nextDay.get(Calendar.MONTH))
                        cal.set(Calendar.DAY_OF_MONTH, nextDay.get(Calendar.DAY_OF_MONTH))
                    } else {
                        cal.add(Calendar.DAY_OF_MONTH, 1)
                    }
                }

                var title = extractTitle(input, pattern, index)
                if (offset != null) {
                    title = TimeOffsetParser.removeOffset(title, offset.matchedText)
                    if (title.isBlank()) title = input.trim()
                }

                return SegmentMatch(
                    segment = segment,
                    matchedPattern = pattern,
                    matchRange = index until (index + pattern.length),
                    scheduledAt = cal.timeInMillis,
                    title = title,
                    isPremiumAccuracy = isPremium && segment.isPremium,
                )
            }
        }
        return null
    }

    fun containsTrigger(input: String): Boolean =
        LifeSegment.entries.any { segment ->
            segment.triggerPatterns.any { pattern -> input.contains(pattern) }
        }

    fun stripTrigger(input: String): String {
        for (segment in LifeSegment.entries) {
            for (pattern in segment.triggerPatterns) {
                val index = input.indexOf(pattern)
                if (index != -1) return extractTitle(input, pattern, index)
            }
        }
        return input
    }

    private fun resolveTime(segment: LifeSegment): HourMinute? {
        val hasCommute = isPremium && schedule.commuteMinutes > 0

        return when (segment) {
            LifeSegment.WAKE_UP -> if (isPremium) {
                HourMinute(schedule.wakeUpHour, schedule.wakeUpMinute)
            } else {
                subtractMinutes(schedule.workStartHour, schedule.workStartMinute, 30)
            }

            LifeSegment.COMMUTE_TO_WORK -> if (hasCommute) {
                subtractMinutes(schedule.workStartHour, schedule.workStartMinute, schedule.commuteMinutes)
            } else {
                subtractMinutes(schedule.workStartHour, schedule.workStartMinute, 30)
            }

            LifeSegment.WORK_START -> HourMinute(schedule.workStartHour, schedule.workStartMinute)

            LifeSegment.MORNING -> {
                val morning = addMinutes(schedule.workStartHour, schedule.workStartMinute, 60)
                if (morning.hour >= 12) HourMinute(11, 0) else morning
            }

            LifeSegment.LUNCH -> if (isPremium) {
                HourMinute(schedule.lunchHour, schedule.lunchMinute)
            } else {
                HourMinute(12, 0)
            }

            LifeSegment.AFTERNOON -> HourMinute(14, 0)

            LifeSegment.WORK_END -> HourMinute(schedule.workEndHour, schedule.workEndMinute)

            LifeSegment.COMMUTE_HOME -> HourMinute(schedule.workEndHour, schedule.workEndMinute)

            LifeSegment.ARRIVE_HOME -> if (hasCommute) {
                addMinutes(schedule.workEndHour, schedule.workEndMinute, schedule.commuteMinutes)
            } else {
                addMinutes(schedule.workEndHour, schedule.workEndMinute, 30)
            }

            LifeSegment.DINNER -> if (isPremium) {
                HourMinute(schedule.dinnerHour, schedule.dinnerMinute)
            } else {
                addMinutes(schedule.workEndHour, schedule.workEndMinute, 60)
            }

            LifeSegment.BEDTIME -> if (isPremium) {
                HourMinute(schedule.bedtimeHour, schedule.bedtimeMinute)
            } else {
                HourMinute(23, 0)
            }
        }
    }

    private fun extractTitle(input: String, pattern: String, matchIndex: Int): String {
        var result = input
        val endIndex = matchIndex + pattern.length
        var extendedEnd = endIndex
        while (extendedEnd < result.length && result[extendedEnd] == ' ') {
            extendedEnd++
        }
        result = result.removeRange(matchIndex, extendedEnd)
        result = result.replace(Regex("\\s+"), " ").trim()
        return if (result.isBlank()) input.trim() else result
    }

    private data class HourMinute(val hour: Int, val minute: Int)

    private fun addMinutes(hour: Int, minute: Int, add: Int): HourMinute {
        val total = hour * 60 + minute + add
        return HourMinute((total / 60) % 24, total % 60)
    }

    private fun subtractMinutes(hour: Int, minute: Int, sub: Int): HourMinute {
        var total = hour * 60 + minute - sub
        if (total < 0) total += 24 * 60
        return HourMinute((total / 60) % 24, total % 60)
    }

    private fun findNextActiveDay(from: Calendar, activeDays: Set<Int>): Calendar {
        val cal = from.clone() as Calendar
        cal.add(Calendar.DAY_OF_MONTH, 1)
        repeat(7) {
            if (cal.get(Calendar.DAY_OF_WEEK) in activeDays) return cal
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return (from.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
    }
}

data class SegmentMatch(
    val segment: LifeSegment,
    val matchedPattern: String,
    val matchRange: IntRange,
    val scheduledAt: Long,
    val title: String,
    val isPremiumAccuracy: Boolean,
)
