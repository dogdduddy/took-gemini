package com.dd.took.util

import com.dd.took.domain.model.RecurrenceRule
import com.dd.took.domain.model.RecurrenceType
import java.util.Calendar

object RecurrenceCalculator {

    /**
     * Returns the next scheduled time for the rule, strictly after [from].
     * Used both in TimeParser (first occurrence) and TaskRepository (next after completion).
     */
    fun nextOccurrence(rule: RecurrenceRule, from: Calendar): Long {
        val cal = from.clone() as Calendar
        cal.set(Calendar.HOUR_OF_DAY, rule.hour)
        cal.set(Calendar.MINUTE, rule.minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        return when (rule.type) {
            RecurrenceType.DAILY -> nextDaily(cal, from, rule)
            RecurrenceType.WEEKLY -> nextWeekly(cal, from, rule)
            RecurrenceType.MONTHLY -> nextMonthly(cal, from, rule)
        }
    }

    private fun nextDaily(cal: Calendar, from: Calendar, rule: RecurrenceRule): Long {
        if (cal.timeInMillis <= from.timeInMillis) {
            cal.add(Calendar.DAY_OF_MONTH, rule.interval)
        }
        return cal.timeInMillis
    }

    private fun nextWeekly(cal: Calendar, from: Calendar, rule: RecurrenceRule): Long {
        if (rule.daysOfWeek.isEmpty()) {
            cal.add(Calendar.WEEK_OF_YEAR, rule.interval)
            return cal.timeInMillis
        }

        // Search forward up to 7 days for the next active day of week
        for (offset in 0..6) {
            val checkCal = (from.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, offset)
                set(Calendar.HOUR_OF_DAY, rule.hour)
                set(Calendar.MINUTE, rule.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (checkCal.get(Calendar.DAY_OF_WEEK) in rule.daysOfWeek
                && checkCal.timeInMillis > from.timeInMillis
            ) {
                return checkCal.timeInMillis
            }
        }

        // No active day in the next 7 days (shouldn't happen if daysOfWeek is non-empty)
        // Fall back to interval weeks ahead
        cal.add(Calendar.WEEK_OF_YEAR, rule.interval)
        while (cal.get(Calendar.DAY_OF_WEEK) !in rule.daysOfWeek) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis
    }

    private fun nextMonthly(cal: Calendar, from: Calendar, rule: RecurrenceRule): Long {
        cal.set(Calendar.DAY_OF_MONTH, rule.dayOfMonth.coerceIn(1, 28))
        if (cal.timeInMillis <= from.timeInMillis) {
            cal.add(Calendar.MONTH, rule.interval)
            cal.set(Calendar.DAY_OF_MONTH, rule.dayOfMonth.coerceIn(1, 28))
        }
        return cal.timeInMillis
    }
}
