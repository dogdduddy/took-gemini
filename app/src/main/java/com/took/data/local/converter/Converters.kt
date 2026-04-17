package com.took.data.local.converter

import androidx.room.TypeConverter
import com.took.domain.model.CalendarSyncStatus
import com.took.domain.model.ParserType
import com.took.domain.model.TaskStatus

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
}
