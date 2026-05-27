package com.dd.took.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dd.took.data.local.entity.DailyPremiumPreviewUsageEntity
import com.dd.took.data.local.entity.PlusUsageStatsEntity

@Dao
interface PlusDao {

    // --- 일일 미리보기 카운터 ---

    @Query("SELECT * FROM daily_premium_preview_usage WHERE date = :date LIMIT 1")
    suspend fun getUsageForDate(date: String): DailyPremiumPreviewUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyUsage(entity: DailyPremiumPreviewUsageEntity)

    // --- Plus 사용량 이벤트 로그 ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsageEvent(event: PlusUsageStatsEntity)

    @Query("""
        SELECT COUNT(*) FROM plus_usage_stats_log
        WHERE event_type = :eventType AND timestamp >= :sinceMillis
    """)
    suspend fun countEventsSince(eventType: String, sinceMillis: Long): Int

    @Query("""
        SELECT COUNT(*) FROM plus_usage_stats_log
        WHERE event_type = 'TIME_PARSED_SUCCESS' AND timestamp >= :sinceMillis
    """)
    suspend fun countTimeParseSuccessSince(sinceMillis: Long): Int

    @Query("""
        SELECT COUNT(*) FROM plus_usage_stats_log
        WHERE event_type IN ('TIME_PARSED_SUCCESS', 'TIME_PARSED_FAIL') AND timestamp >= :sinceMillis
    """)
    suspend fun countTimeParseTotalSince(sinceMillis: Long): Int

    @Query("""
        SELECT day_of_week, COUNT(*) as cnt
        FROM plus_usage_stats_log
        WHERE timestamp >= :sinceMillis
        GROUP BY day_of_week
    """)
    suspend fun getDailyUsageCountsSince(sinceMillis: Long): List<DayCount>

    @Query("""
        SELECT expression, COUNT(*) as cnt
        FROM plus_usage_stats_log
        WHERE expression IS NOT NULL AND timestamp >= :sinceMillis
        GROUP BY expression
        ORDER BY cnt DESC
        LIMIT 1
    """)
    suspend fun getTopExpression(sinceMillis: Long): ExpressionCount?
}

data class DayCount(val day_of_week: Int, val cnt: Int)
data class ExpressionCount(val expression: String?, val cnt: Int)
