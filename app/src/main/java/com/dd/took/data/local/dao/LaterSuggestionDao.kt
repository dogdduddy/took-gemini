package com.dd.took.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dd.took.data.local.entity.LaterSuggestionEntity
import com.dd.took.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LaterSuggestionDao {

    @Query("SELECT * FROM later_suggestions WHERE status = 'PENDING'")
    fun observePending(): Flow<List<LaterSuggestionEntity>>

    /** "나중에"에 있고 아직 제안·거절·건너뜀 기록이 없는 일정. 오래 쌓인 것부터 */
    @Query(
        """
        SELECT * FROM tasks
        WHERE status = 'BUFFERED'
          AND id NOT IN (SELECT task_id FROM later_suggestions)
        ORDER BY created_at ASC
        LIMIT :limit
        """,
    )
    suspend fun tasksNeedingSuggestion(limit: Int): List<TaskEntity>

    /** 최근에 완료한 일정. 비슷한 일을 실제로 언제 끝냈는지 참고하는 데 쓴다 */
    @Query(
        """
        SELECT * FROM tasks
        WHERE status = 'COMPLETED' AND completed_at IS NOT NULL
        ORDER BY completed_at DESC
        LIMIT :limit
        """,
    )
    suspend fun recentCompleted(limit: Int): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(suggestions: List<LaterSuggestionEntity>)

    @Query("UPDATE later_suggestions SET status = 'DECLINED' WHERE task_id = :taskId")
    suspend fun decline(taskId: Long)

    @Query("DELETE FROM later_suggestions WHERE task_id = :taskId")
    suspend fun delete(taskId: Long)

    /** 제안한 시각이 이미 지난 제안과, 하루 넘게 지난 건너뜀 기록을 지워 다시 제안할 수 있게 한다. 거절 기록은 남긴다 */
    @Query(
        """
        DELETE FROM later_suggestions
        WHERE (status = 'PENDING' AND scheduled_at < :now)
           OR (status = 'SKIPPED' AND created_at < :skippedBefore)
        """,
    )
    suspend fun clearStale(now: Long, skippedBefore: Long)

    /** 지금 "나중에"에 있는 일정 중 보여 줄 제안이 있는 것의 수 */
    @Query(
        """
        SELECT COUNT(*) FROM later_suggestions
        WHERE status = 'PENDING'
          AND task_id IN (SELECT id FROM tasks WHERE status = 'BUFFERED')
        """,
    )
    suspend fun pendingCountForLater(): Int
}
