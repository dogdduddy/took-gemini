package com.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.took.data.local.TookDatabase
import com.took.domain.model.TaskStatus
import com.took.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class CompleteActionReceiver : BroadcastReceiver() {

    @Inject lateinit var database: TookDatabase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        val nagCount = intent.getIntExtra(NotificationHelper.EXTRA_NAG_COUNT, 0)
        if (taskId == -1L) return

        val pendingResult = goAsync()

        scope.launch {
            try {
                val task = database.taskDao().getById(taskId)
                if (task != null &&
                    task.status != TaskStatus.COMPLETED &&
                    task.status != TaskStatus.DELETED
                ) {
                    database.taskDao().complete(taskId)
                }
                NagScheduler.cancelNag(context, taskId)
                NotificationHelper.cancelNagNotification(context, taskId)
                WidgetUpdater.update(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
