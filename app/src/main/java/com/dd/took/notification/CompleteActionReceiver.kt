package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.repository.TaskRepository
import com.dd.took.domain.usecase.CompleteTaskUseCase
import com.dd.took.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class CompleteActionReceiver : BroadcastReceiver() {

    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var completeTaskUseCase: CompleteTaskUseCase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId == -1L) return

        val pendingResult = goAsync()

        scope.launch {
            try {
                val task = taskRepository.getById(taskId)
                if (task != null &&
                    task.status != TaskStatus.COMPLETED &&
                    task.status != TaskStatus.DELETED
                ) {
                    // 앱 안에서 완료할 때와 같은 경로: 반복 일정 다음 회차 생성 + 완료 로그·통계
                    completeTaskUseCase(taskId, task.nagCount)
                }
                NotificationHelper.cancelNagNotification(context, taskId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
