package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.repository.TaskRepository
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
                    // TaskRepository.complete()가 반복 일정 다음 인스턴스 생성을 처리한다
                    taskRepository.complete(taskId)
                }
                NotificationHelper.cancelNagNotification(context, taskId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
