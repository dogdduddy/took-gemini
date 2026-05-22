package com.dd.took.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_premium_preview_usage")
data class DailyPremiumPreviewUsageEntity(
    @PrimaryKey
    @ColumnInfo(name = "date")
    val date: String, // "yyyy-MM-dd" KST

    @ColumnInfo(name = "count")
    val count: Int = 0,

    @ColumnInfo(name = "last_used_at")
    val lastUsedAt: Long = 0L,
)
