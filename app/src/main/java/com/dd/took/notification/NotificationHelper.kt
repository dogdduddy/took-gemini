package com.dd.took.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.dd.took.R
import com.dd.took.presentation.MainActivity
import com.dd.took.presentation.voice.VoiceCaptureActivity
import com.dd.took.util.tr

object NotificationHelper {
    const val CHANNEL_NAG = "nag_channel"
    const val CHANNEL_REVIEW = "night_review_channel"
    const val CHANNEL_QUICK_CAPTURE = "quick_capture_channel"

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_NAG_COUNT = "extra_nag_count"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val KEY_QUICK_CAPTURE_TEXT = "key_quick_capture_text"

    private const val NOTIFICATION_ID_QUICK_CAPTURE = 0xCAFE

    // PendingIntent request code offsets (per taskId)
    private const val RC_COMPLETE = 0
    private const val RC_SNOOZE_30 = 1
    private const val RC_SNOOZE_60 = 2
    private const val RC_BUFFER_MOVE = 3
    private const val RC_KEEP = 4
    private const val RC_RESCHEDULE = 5
    private const val RC_QUICK_CAPTURE = 0xCAFE
    private const val RC_QUICK_CAPTURE_DISMISSED = 0xCAFC
    private const val RC_QUICK_CAPTURE_VOICE = 0xCAFB

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val nagChannel = NotificationChannel(
            CHANNEL_NAG,
            tr("집요한 알림", "Persistent reminders"),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = tr("예약된 태스크가 완료될 때까지 반복 알림", "Repeats reminders until a scheduled task is done")
            enableVibration(true)
        }

        val reviewChannel = NotificationChannel(
            CHANNEL_REVIEW,
            tr("나이트 리뷰", "Night review"),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = tr("'나중에'에 쌓인 태스크 확인 알림", "Reminder to check the tasks piled up in 'Later'")
        }

        val quickCaptureChannel = NotificationChannel(
            CHANNEL_QUICK_CAPTURE,
            tr("빠른 캡처", "Quick capture"),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = tr("알림에서 바로 일정을 입력할 수 있어요", "Add tasks right from the notification")
            setShowBadge(false)
        }

        manager.createNotificationChannel(nagChannel)
        manager.createNotificationChannel(reviewChannel)
        manager.createNotificationChannel(quickCaptureChannel)
    }

    fun showNagNotification(
        context: Context,
        taskId: Long,
        title: String,
        nagCount: Int,
        snoozeCount: Int = 0,
    ) {
        val completePendingIntent = makeCompletePendingIntent(context, taskId, nagCount)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("action", "view_task")
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            (taskId * 10 + 9).toInt(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_NAG)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentIntent(tapPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        when {
            snoozeCount >= 5 -> {
                // 5회 이상: [버퍼로 이동] [유지]
                builder.setContentText(tr("몇 번이나 미뤘어요. 나중에 처리할까요?", "You've snoozed this several times. Handle it later?"))
                builder.addAction(
                    android.R.drawable.ic_menu_agenda,
                    tr("나중에로 옮기기", "Move to Later"),
                    makeBufferMovePendingIntent(context, taskId),
                )
                builder.addAction(
                    android.R.drawable.ic_menu_rotate,
                    tr("유지", "Keep"),
                    makeKeepPendingIntent(context, taskId),
                )
            }
            snoozeCount >= 3 -> {
                // 3-4회: [시간 재설정] [완료]
                builder.setContentText(tr("미루기 횟수: ${snoozeCount}회. 시간을 다시 정할까요?", "Snoozed ${snoozeCount} times. Set a new time?"))
                builder.addAction(
                    android.R.drawable.ic_menu_edit,
                    tr("시간 재설정", "Reschedule"),
                    makeReschedulePendingIntent(context, taskId),
                )
                builder.addAction(
                    android.R.drawable.ic_menu_send,
                    tr("완료", "Done"),
                    completePendingIntent,
                )
            }
            else -> {
                // 0-2회: [30분 뒤] [1시간 뒤] [완료]
                builder.setContentText(tr("완료하거나 미뤄주세요", "Mark it done or snooze it"))
                builder.addAction(
                    android.R.drawable.ic_popup_reminder,
                    tr("30분 뒤", "In 30 min"),
                    makeSnoozePendingIntent(context, taskId, 30),
                )
                builder.addAction(
                    android.R.drawable.ic_popup_reminder,
                    tr("1시간 뒤", "In 1 hour"),
                    makeSnoozePendingIntent(context, taskId, 60),
                )
                builder.addAction(
                    android.R.drawable.ic_menu_send,
                    tr("완료", "Done"),
                    completePendingIntent,
                )
            }
        }

        try {
            NotificationManagerCompat.from(context)
                .notify(taskId.toInt(), builder.build())
        } catch (_: SecurityException) {
            // 알림 권한 없음
        }
    }

    private fun makeCompletePendingIntent(context: Context, taskId: Long, nagCount: Int): PendingIntent {
        val intent = Intent(context, CompleteActionReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_NAG_COUNT, nagCount)
        }
        return PendingIntent.getBroadcast(
            context,
            (taskId * 10 + RC_COMPLETE).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun makeSnoozePendingIntent(context: Context, taskId: Long, minutes: Int): PendingIntent {
        val rcOffset = if (minutes == 30) RC_SNOOZE_30 else RC_SNOOZE_60
        val intent = Intent(context, SnoozeActionReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_SNOOZE_MINUTES, minutes)
        }
        return PendingIntent.getBroadcast(
            context,
            (taskId * 10 + rcOffset).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun makeBufferMovePendingIntent(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(context, BufferMoveActionReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            (taskId * 10 + RC_BUFFER_MOVE).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun makeKeepPendingIntent(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(context, KeepActionReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            (taskId * 10 + RC_KEEP).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun makeReschedulePendingIntent(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra("deeplink_action", "reschedule")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            (taskId * 10 + RC_RESCHEDULE).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** @param suggestionCount 미리 준비해 둔 정리 제안 수. 있으면 알림에서 알려 준다 */
    fun showNightReviewNotification(context: Context, bufferCount: Int, suggestionCount: Int = 0) {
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
            .setContentTitle(tr("나중에 ${bufferCount}개 항목이 있어요", "Items in Later: ${bufferCount}"))
            .setContentText(
                if (suggestionCount > 0) {
                    tr(
                        "언제 하면 좋을지 ${suggestionCount}개 제안을 준비했어요. 탭하여 확인하세요",
                        "${suggestionCount} time suggestions are ready. Tap to check",
                    )
                } else {
                    tr("탭하여 확인하세요", "Tap to check")
                },
            )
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

    // ── 빠른 캡처 상주 알림 ──────────────────────────────────────────────

    fun showQuickCaptureNotification(context: Context) {
        val notification = buildQuickCaptureNotification(
            context,
            title = "took",
            text = tr("탭하여 앱 열기 · 아래로 당겨서 바로 입력", "Tap to open the app · Pull down to type"),
        )
        try {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_QUICK_CAPTURE, notification)
        } catch (_: SecurityException) {
            // 알림 권한 없음
        }
    }

    fun showQuickCaptureResult(context: Context, message: String) {
        val notification = buildQuickCaptureNotification(
            context,
            title = message,
            text = tr("아래로 당겨서 다시 입력", "Pull down to type again"),
        )
        try {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_QUICK_CAPTURE, notification)
        } catch (_: SecurityException) {
            // 알림 권한 없음
        }
    }

    private fun buildQuickCaptureNotification(
        context: Context,
        title: String,
        text: String,
    ): android.app.Notification {
        val remoteInput = RemoteInput.Builder(KEY_QUICK_CAPTURE_TEXT)
            .setLabel(tr("일정을 입력하세요", "Enter a task"))
            .build()

        val replyIntent = Intent(context, QuickCaptureReceiver::class.java)
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            RC_QUICK_CAPTURE,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )

        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            tr("일정 입력", "Add task"),
            replyPendingIntent,
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false)
            .build()

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("start_screen", "capture")
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            RC_QUICK_CAPTURE + 1,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // 음성 버튼: 다른 화면 위에 음성 입력 화면을 띄운다
        val voicePendingIntent = PendingIntent.getActivity(
            context,
            RC_QUICK_CAPTURE_VOICE,
            VoiceCaptureActivity.intent(context, fromNotification = true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val voiceAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            tr("음성으로 입력", "Speak"),
            voicePendingIntent,
        ).build()

        // 사용자가 알림을 스와이프로 지웠을 때 5분 후 자동 복원
        val dismissIntent = Intent(context, QuickCaptureRestoreReceiver::class.java).apply {
            action = QuickCaptureRestoreReceiver.ACTION_DISMISSED
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            RC_QUICK_CAPTURE_DISMISSED,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, CHANNEL_QUICK_CAPTURE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(tapPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .addAction(replyAction)
            .addAction(voiceAction)
            .setSilent(true)
            .build()
    }

    fun cancelQuickCaptureNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_QUICK_CAPTURE)
    }
}
