package com.dd.took

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import com.dd.took.ai.AppCheckInstaller
import com.dd.took.data.ai.FirebaseScheduleInterpreter
import com.dd.took.data.ai.OnDeviceModelProbe
import com.dd.took.data.local.UserPreferences
import com.dd.took.data.local.dao.TaskDao
import com.dd.took.data.remote.calendar.CalendarApiClient
import com.dd.took.notification.CalendarSyncRetryWorker
import com.dd.took.notification.LogUploadWorker
import com.dd.took.notification.NagScheduler
import com.dd.took.notification.NightReviewWorker
import com.dd.took.notification.NightReviewScheduler
import com.dd.took.notification.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class TookApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var userPreferences: UserPreferences
    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var calendarApiClient: CalendarApiClient
    @Inject lateinit var scheduleInterpreter: FirebaseScheduleInterpreter

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()

        // Firebase AI Logic 호출보다 먼저 App Check 제공업체를 설치한다.
        AppCheckInstaller.install(this)
        if (BuildConfig.DEBUG) {
            // 기기가 지원하는 온디바이스 모델을 Logcat(TookAI)에 남긴다.
            scope.launch { OnDeviceModelProbe.logProbe() }
        }
        // 온디바이스 모델을 확인하고, 받을 수 있으면 받아 두고, 있으면 미리 올려 둔다.
        scheduleInterpreter.prepare()

        NotificationHelper.createChannels(this)

        // 기존 WorkManager 기반 나이트 리뷰를 정리하고 저장된 설정으로 정확한 알람을 등록한다.
        WorkManager.getInstance(this).apply {
            cancelUniqueWork(NightReviewWorker.WORK_NAME)
            pruneWork()
        }
        scope.launch {
            val settings = userPreferences.settings.first()
            NightReviewScheduler.schedule(
                this@TookApp,
                settings.nightReviewHour,
                settings.nightReviewMinute,
            )
        }

        // 백업 복원·강제 종료 뒤에는 일정은 남아 있어도 알람이 사라진다.
        // 알람이 빠진 예약 일정만 다시 등록한다 (진행 중인 알림 주기는 건드리지 않음).
        scope.launch {
            runCatching {
                NagScheduler.restoreAlarms(
                    context = this@TookApp,
                    tasks = taskDao.getActiveScheduledTasks(),
                    onlyMissing = true,
                )
            }
        }

        // 백업에서 복원된 설정은 "캘린더 연결됨"인데 Google 로그인 상태는 복원되지 않는다.
        // 실제로 연결돼 있지 않으면 표시를 바로잡아 다시 연결하도록 한다.
        scope.launch {
            runCatching {
                val settings = userPreferences.settings.first()
                if (settings.isCalendarConnected && !calendarApiClient.isConnected()) {
                    userPreferences.setCalendarConnected(false)
                }
            }
        }

        // 빠른 캡처 상주 알림 (설정에 따라)
        scope.launch {
            val settings = userPreferences.settings.first()
            if (settings.quickCaptureEnabled) {
                NotificationHelper.showQuickCaptureNotification(this@TookApp)
            }
        }

        // 로그 업로드 WorkManager 등록 (서버 준비 전까지 no-op)
        LogUploadWorker.schedule(this)

        // 캘린더 동기화 실패 재시도 (네트워크 연결 시 30분마다)
        CalendarSyncRetryWorker.schedule(this)
    }
}
