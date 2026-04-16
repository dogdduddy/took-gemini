package com.took.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.took.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Query("SELECT * FROM tasks WHERE status = 'BUFFERED' ORDER BY created_at DESC")
    fun getBufferedTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status = 'SCHEDULED' ORDER BY scheduled_at ASC")
    fun getScheduledTasks(): Flow<List<TaskEntity>>

    @Query("""
        SELECT * FROM tasks
        WHERE status != 'DELETED'
        ORDER BY created_at DESC
        LIMIT :limit
    """)
    fun getRecentTasks(limit: Int): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE status = 'SCHEDULED' AND scheduled_at IS NOT NULL")
    suspend fun getActiveScheduledTasks(): List<TaskEntity>

    @Query("UPDATE tasks SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("UPDATE tasks SET status = 'SCHEDULED', scheduled_at = :scheduledAt, calendar_event_id = :calendarEventId WHERE id = :id")
    suspend fun updateToScheduled(id: Long, scheduledAt: Long, calendarEventId: String?)

    @Query("UPDATE tasks SET status = 'COMPLETED', completed_at = :completedAt WHERE id = :id")
    suspend fun complete(id: Long, completedAt: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET status = 'DELETED' WHERE id = :id")
    suspend fun softDelete(id: Long)

    @Query("UPDATE tasks SET status = 'BUFFERED' WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("UPDATE tasks SET nag_count = nag_count + 1, last_nag_at = :now WHERE id = :id")
    suspend fun incrementNagCount(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET status = 'BUFFERED', scheduled_at = NULL WHERE id = :id")
    suspend fun moveToBuffered(id: Long)

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'BUFFERED'")
    suspend fun getBufferedCount(): Int
}
