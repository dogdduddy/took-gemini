package com.dd.took.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dd.took.domain.later.PrepareLaterSuggestionsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * 나이트 리뷰 알림 전에 "나중에" 정리 제안을 미리 준비한다.
 * 백그라운드에서는 온디바이스 추론이 안 되므로 클라우드 모델을 쓴다. 그래서 네트워크가 있을 때만 돈다.
 * 실패하거나 늦어지면 사용자가 "나중에"를 열 때 준비한다.
 */
@HiltWorker
class LaterPlanWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val prepareLaterSuggestions: PrepareLaterSuggestionsUseCase,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        runCatching { prepareLaterSuggestions(inForeground = false) }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "later_plan_prepare"

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<LaterPlanWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
