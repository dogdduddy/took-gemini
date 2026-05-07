package com.dd.took.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dd.took.data.local.TookDatabase
import com.dd.took.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BufferMoveActionReceiver : BroadcastReceiver() {

    @Inject lateinit var database: TookDatabase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId == -1L) return

        val pendingResult = goAsync()

        scope.launch {
            try {
                database.taskDao().moveToBuffered(taskId)
                NagScheduler.cancelNag(context, taskId)
                NotificationHelper.cancelNagNotification(context, taskId)
                WidgetUpdater.update(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
