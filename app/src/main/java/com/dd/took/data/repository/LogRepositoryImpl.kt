package com.dd.took.data.repository

import com.dd.took.BuildConfig
import com.dd.took.data.local.dao.LogDao
import com.dd.took.data.local.entity.LogEntity
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.repository.LogRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.adapters.PolymorphicJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LogRepositoryImpl @Inject constructor(
    private val logDao: LogDao,
    private val moshi: Moshi,
    // private val api: TookApi,  // TODO: 서버 준비 시 주입
) : LogRepository {

    override suspend fun log(event: LogEvent) {
        withContext(Dispatchers.IO) {
            try {
                val adapter = moshi.adapter(LogEvent::class.java)
                val json = adapter.toJson(event)
                logDao.insert(
                    LogEntity(
                        eventType = event::class.simpleName ?: "UNKNOWN",
                        eventData = json,
                        sessionId = event.sessionId,
                        timestamp = event.timestamp,
                    )
                )
            } catch (_: Exception) {
                // 로그 실패는 앱 동작에 영향 없음
            }
        }
    }

    override suspend fun uploadPendingLogs(): Result<Int> {
        if (!BuildConfig.ENABLE_SERVER_SYNC) {
            return Result.success(0)  // 서버 없으면 no-op
        }

        // TODO: 서버 준비되면 구현
        // val pending = logDao.getPendingLogs(limit = 100)
        // if (pending.isEmpty()) return Result.success(0)
        // return try {
        //     val response = api.uploadLogs(LogBatchRequest(pending.map { it.toDto() }))
        //     if (response.isSuccessful) {
        //         logDao.markUploaded(pending.map { it.id })
        //         Result.success(pending.size)
        //     } else {
        //         Result.failure(HttpException(response))
        //     }
        // } catch (e: Exception) {
        //     Result.failure(e)
        // }

        return Result.success(0)
    }

    override suspend fun cleanupOldLogs() = withContext(Dispatchers.IO) {
        val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
        logDao.deleteOldLogs(thirtyDaysAgo)
        logDao.deleteUploadedBefore(thirtyDaysAgo)
    }
}
