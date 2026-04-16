package com.took.domain.repository

import com.took.domain.model.LogEvent

interface LogRepository {
    suspend fun log(event: LogEvent)
    suspend fun uploadPendingLogs(): Result<Int>
    suspend fun cleanupOldLogs()
}
