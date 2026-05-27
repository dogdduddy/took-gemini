package com.dd.took.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dd.took.domain.repository.PlusSubscriptionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class TrialTrackingWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val plusSubscriptionRepository: PlusSubscriptionRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // 실제 카드 표시는 CaptureScreen 진입 시 처리.
        // 워커는 상태만 미리 계산해 두기 위한 훅.
        // TrialState는 이미 DataStore에 저장되어 있으므로
        // 화면 진입 시 ViewModel에서 직접 읽어 처리함.
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "trial_tracking"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<TrialTrackingWorker>(
                repeatInterval = 24,
                repeatIntervalTimeUnit = TimeUnit.HOURS,
            )
                .setConstraints(Constraints.NONE)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request,
                )
        }
    }
}
