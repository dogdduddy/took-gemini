package com.dd.took.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dd.took.data.local.dao.TaskDao
import com.dd.took.data.repository.TaskRepositoryImpl
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class CalendarSyncRetryWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val taskDao: TaskDao,
    private val taskRepository: TaskRepositoryImpl,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val failedTasks = taskDao.getCalendarSyncFailedTasks()
        if (failedTasks.isEmpty()) return Result.success()

        failedTasks.forEach { task ->
            taskRepository.syncToCalendar(task.id)
        }

        return Result.success()
    }

    companion object {
        const val WORK_NAME = "calendar_sync_retry"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<CalendarSyncRetryWorker>(
                30, TimeUnit.MINUTES,
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    // 앱을 켤 때마다 주기를 처음부터 다시 세지 않도록 기존 예약을 유지한다
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request,
                )
        }
    }
}
