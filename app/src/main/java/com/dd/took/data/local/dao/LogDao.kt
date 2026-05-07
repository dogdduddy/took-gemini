package com.dd.took.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.dd.took.data.local.entity.LogEntity

@Dao
interface LogDao {
    @Insert
    suspend fun insert(log: LogEntity): Long

    @Query("SELECT * FROM logs WHERE uploaded = 0 ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getPendingLogs(limit: Int = 100): List<LogEntity>

    @Query("UPDATE logs SET uploaded = 1, uploaded_at = :now WHERE id IN (:ids)")
    suspend fun markUploaded(ids: List<Long>, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM logs WHERE uploaded = 1 AND uploaded_at < :threshold")
    suspend fun deleteUploadedBefore(threshold: Long)

    @Query("DELETE FROM logs WHERE timestamp < :threshold")
    suspend fun deleteOldLogs(threshold: Long)

    @Query("SELECT * FROM logs ORDER BY timestamp DESC")
    suspend fun getAll(): List<LogEntity>
}
