package com.took.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.took.R
import com.took.presentation.MainActivity

object NotificationHelper {
    const val CHANNEL_NAG = "nag_channel"
    const val CHANNEL_REVIEW = "night_review_channel"

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_NAG_COUNT = "extra_nag_count"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val nagChannel = NotificationChannel(
            CHANNEL_NAG,
            "집요한 알림",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "예약된 태스크가 완료될 때까지 반복 알림"
            enableVibration(true)
        }

        val reviewChannel = NotificationChannel(
            CHANNEL_REVIEW,
            "나이트 리뷰",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "버퍼에 쌓인 태스크 확인 알림"
        }

        manager.createNotificationChannel(nagChannel)
        manager.createNotificationChannel(reviewChannel)
    }

    fun showNagNotification(context: Context, taskId: Long, title: String, nagCount: Int) {
        val completeIntent = Intent(context, CompleteActionReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_NAG_COUNT, nagCount)
        }
        val completePendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_NAG)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText("완료 버튼을 눌러 처리하세요")
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(
                android.R.drawable.ic_menu_send,
                "완료",
                completePendingIntent,
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(taskId.toInt(), notification)
        } catch (_: SecurityException) {
            // 알림 권한 없음
        }
    }

    fun showNightReviewNotification(context: Context, bufferCount: Int) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("start_screen", "buffer")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REVIEW)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("버퍼에 ${bufferCount}개 항목이 있어요")
            .setContentText("탭하여 확인하세요")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(0xDEAD, notification)
        } catch (_: SecurityException) {
            // 알림 권한 없음
        }
    }

    fun cancelNagNotification(context: Context, taskId: Long) {
        NotificationManagerCompat.from(context).cancel(taskId.toInt())
    }
}
