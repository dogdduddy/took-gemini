package com.dd.took.presentation.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dd.took.notification.NotificationHelper
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.tr
import com.dd.took.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

/**
 * 어디서든 뜨는 음성 입력 화면. 상단 알림바의 음성 버튼이나 앱 안의 마이크 버튼으로 연다.
 * 열리자마자 녹음을 시작하고, 끝내면 클라우드 Gemini가 받아쓰고 해석해 일정으로 등록한다.
 */
@AndroidEntryPoint
class VoiceCaptureActivity : ComponentActivity() {

    private val viewModel: VoiceCaptureViewModel by viewModels()
    private lateinit var recorder: VoiceRecorder
    private var recording = false

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startRecording()
            } else {
                viewModel.onFailed(tr("음성 입력에는 마이크 권한이 필요해요", "Voice input needs the microphone permission"))
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        recorder = VoiceRecorder(applicationContext)
        val fromNotification = intent.getBooleanExtra(EXTRA_FROM_NOTIFICATION, false)

        setContent {
            TookTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()

                // 너무 길어지지 않게 자동으로 끝낸다
                LaunchedEffect(state) {
                    when (val current = state) {
                        VoiceCaptureState.Recording -> {
                            delay(MAX_RECORDING_MS)
                            finishRecording()
                        }
                        is VoiceCaptureState.Done -> {
                            if (fromNotification) {
                                NotificationHelper.showQuickCaptureResult(this@VoiceCaptureActivity, current.message)
                            }
                            WidgetUpdater.update(this@VoiceCaptureActivity)
                            delay(RESULT_VISIBLE_MS)
                            finish()
                        }
                        else -> Unit
                    }
                }

                VoiceCaptureSheet(
                    state = state,
                    onDone = ::finishRecording,
                    onCancel = ::finish,
                )
            }
        }

        if (savedInstanceState == null) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                startRecording()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun startRecording() {
        runCatching { recorder.start() }
            .onSuccess {
                recording = true
                viewModel.onRecordingStarted()
            }
            .onFailure {
                viewModel.onFailed(tr("마이크를 사용할 수 없어요", "The microphone isn't available"))
            }
    }

    private fun finishRecording() {
        if (!recording) return
        recording = false
        viewModel.onRecorded(recorder.stop(), VoiceRecorder.MIME_TYPE)
    }

    override fun onStop() {
        super.onStop()
        // 화면을 벗어나면 녹음을 버린다
        if (recording) {
            recording = false
            recorder.cancel()
            finish()
        }
    }

    companion object {
        private const val EXTRA_FROM_NOTIFICATION = "from_notification"
        private const val MAX_RECORDING_MS = 30_000L
        private const val RESULT_VISIBLE_MS = 1_800L

        fun intent(context: Context, fromNotification: Boolean = false): Intent =
            Intent(context, VoiceCaptureActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra(EXTRA_FROM_NOTIFICATION, fromNotification)
            }
    }
}

@Composable
private fun VoiceCaptureSheet(
    state: VoiceCaptureState,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = LocalTookColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            color = colors.bgCard,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(12.dp)
                // 카드 안쪽을 눌러도 닫히지 않게 한다
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (state) {
                    VoiceCaptureState.Interpreting ->
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(36.dp))
                    else -> Icon(
                        Icons.Default.Mic,
                        contentDescription = null,
                        tint = if (state == VoiceCaptureState.Recording) colors.accent else colors.textMuted,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Text(
                    text = headline(state),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = detail(state),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (state) {
                        VoiceCaptureState.Recording -> {
                            TextButton(onClick = onCancel) { Text(tr("취소", "Cancel"), color = colors.textMuted) }
                            Button(
                                onClick = onDone,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            ) { Text(tr("다 말했어요", "Done"), color = colors.white) }
                        }
                        is VoiceCaptureState.Failed, VoiceCaptureState.WaitingForPermission ->
                            TextButton(onClick = onCancel) { Text(tr("닫기", "Close"), color = colors.textMuted) }
                        else -> Unit
                    }
                }
            }
        }
    }
}

internal fun headline(state: VoiceCaptureState): String = when (state) {
    VoiceCaptureState.WaitingForPermission -> tr("마이크 권한을 확인하는 중", "Checking microphone permission")
    VoiceCaptureState.Recording -> tr("듣고 있어요", "Listening")
    VoiceCaptureState.Interpreting -> tr("일정으로 바꾸는 중", "Turning it into a task")
    is VoiceCaptureState.Done -> state.message
    is VoiceCaptureState.Failed -> state.message
}

internal fun detail(state: VoiceCaptureState): String = when (state) {
    VoiceCaptureState.Recording -> tr("예: \"내일 퇴근하고 장보기\"", "For example: \"groceries tomorrow after work\"")
    VoiceCaptureState.Interpreting -> tr("Gemini · 클라우드에서 해석", "Gemini · interpreted in the cloud")
    is VoiceCaptureState.Done -> state.transcript.takeIf { it.isNotBlank() }?.let { "\"$it\"" }.orEmpty()
    else -> ""
}
