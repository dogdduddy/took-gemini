package com.dd.took.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RecurrenceRule(
    val type: RecurrenceType,
    val interval: Int = 1,
    val daysOfWeek: Set<Int> = emptySet(),
    val dayOfMonth: Int = 0,
    val hour: Int,
    val minute: Int,
)

enum class RecurrenceType {
    DAILY, WEEKLY, MONTHLY,
}
