package com.dd.took.data.local.converter

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.dd.took.domain.model.CalendarSyncStatus
import com.dd.took.domain.model.ParserType
import com.dd.took.domain.model.RecurrenceRule
import com.dd.took.domain.model.TaskStatus

class Converters {

    @TypeConverter
    fun fromTaskStatus(status: TaskStatus): String = status.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus = TaskStatus.valueOf(value)

    @TypeConverter
    fun fromParserType(type: ParserType): String = type.name

    @TypeConverter
    fun toParserType(value: String): ParserType = ParserType.valueOf(value)

    @TypeConverter
    fun fromCalendarSyncStatus(status: CalendarSyncStatus): String = status.name

    @TypeConverter
    fun toCalendarSyncStatus(value: String): CalendarSyncStatus = CalendarSyncStatus.valueOf(value)

    @TypeConverter
    fun fromRecurrenceRule(json: String?): RecurrenceRule? {
        if (json == null) return null
        return try {
            recurrenceRuleAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    @TypeConverter
    fun toRecurrenceRule(rule: RecurrenceRule?): String? {
        if (rule == null) return null
        return recurrenceRuleAdapter.toJson(rule)
    }

    companion object {
        private val moshi = Moshi.Builder().build()
        private val recurrenceRuleAdapter = moshi.adapter(RecurrenceRule::class.java)
    }
}
