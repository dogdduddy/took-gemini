package com.dd.took.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "plus_usage_stats_log")
data class PlusUsageStatsEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String = UUID.randomUUID().toString(),

    @ColumnInfo(name = "event_type")
    val eventType: String,

    @ColumnInfo(name = "expression")
    val expression: String? = null,

    @ColumnInfo(name = "mapped_time")
    val mappedTime: String? = null,

    @ColumnInfo(name = "day_of_week")
    val dayOfWeek: Int = 0, // java.time.DayOfWeek.value (1=MON...7=SUN)

    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis(),
)
