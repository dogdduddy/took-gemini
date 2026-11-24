package com.dd.took.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * "나중에"에 있는 일정 하나에 대한 AI의 시간 제안.
 * 일정당 한 줄. 사용자가 거절하면 DECLINED로 남겨 다시 제안하지 않는다.
 */
@Entity(tableName = "later_suggestions")
data class LaterSuggestionEntity(
    @PrimaryKey @ColumnInfo(name = "task_id") val taskId: Long,
    @ColumnInfo(name = "time_expression") val timeExpression: String,
    @ColumnInfo(name = "scheduled_at") val scheduledAt: Long,
    @ColumnInfo(name = "reason") val reason: String,
    /** PENDING(보여 줄 제안), DECLINED(거절함), SKIPPED(모델이 제안하지 못함, 하루 뒤 다시 시도) */
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
) {
    companion object {
        const val PENDING = "PENDING"
        const val DECLINED = "DECLINED"
        const val SKIPPED = "SKIPPED"
    }
}
