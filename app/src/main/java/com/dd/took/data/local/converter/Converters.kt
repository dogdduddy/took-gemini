package com.dd.took.data.local.converter

import androidx.room.TypeConverter
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.dd.took.domain.model.CalendarSyncStatus
import com.dd.took.domain.model.ParserType
import com.dd.took.domain.model.TaskStatus
import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.RecurrenceType
import kotlinx.datetime.DayOfWeek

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
        private val recurrenceRuleAdapter = RecurrenceRuleJsonAdapter()
    }
}

private class RecurrenceRuleJsonAdapter : JsonAdapter<RecurrenceRule>() {
    override fun fromJson(reader: JsonReader): RecurrenceRule? {
        var type: RecurrenceType? = null
        var interval = 1
        val daysOfWeek = mutableSetOf<DayOfWeek>()
        var dayOfMonth = 0
        var hour = 0
        var minute = 0

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "type" -> type = runCatching { RecurrenceType.valueOf(reader.nextString()) }.getOrNull()
                "interval" -> interval = reader.nextInt()
                "daysOfWeek" -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        runCatching { DayOfWeek.valueOf(reader.nextString()) }.getOrNull()
                            ?.let { daysOfWeek.add(it) }
                    }
                    reader.endArray()
                }
                "dayOfMonth" -> dayOfMonth = reader.nextInt()
                "hour" -> hour = reader.nextInt()
                "minute" -> minute = reader.nextInt()
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return type?.let { RecurrenceRule(it, interval, daysOfWeek, dayOfMonth, hour, minute) }
    }

    override fun toJson(writer: JsonWriter, value: RecurrenceRule?) {
        if (value == null) { writer.nullValue(); return }
        writer.beginObject()
        writer.name("type").value(value.type.name)
        writer.name("interval").value(value.interval)
        writer.name("daysOfWeek")
        writer.beginArray()
        value.daysOfWeek.forEach { writer.value(it.name) }
        writer.endArray()
        writer.name("dayOfMonth").value(value.dayOfMonth)
        writer.name("hour").value(value.hour)
        writer.name("minute").value(value.minute)
        writer.endObject()
    }
}
