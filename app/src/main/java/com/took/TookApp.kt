package com.took

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.took.notification.CalendarSyncRetryWorker
import com.took.notification.LogUploadWorker
import com.took.notification.NightReviewWorker
import com.took.notification.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TookApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()

        NotificationHelper.createChannels(this)

        // 나이트 리뷰 WorkManager 등록 (기본 22:00)
        NightReviewWorker.schedule(this, hour = 22, minute = 0)

        // 로그 업로드 WorkManager 등록 (서버 준비 전까지 no-op)
        LogUploadWorker.schedule(this)

        // 캘린더 동기화 실패 재시도 (네트워크 연결 시 30분마다)
        CalendarSyncRetryWorker.schedule(this)
    }
}
