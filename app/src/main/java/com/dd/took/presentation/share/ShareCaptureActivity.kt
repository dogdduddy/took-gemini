package com.dd.took.presentation.share

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dd.took.presentation.common.CaptureOverlayCard
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.tr
import com.dd.took.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

/**
 * 다른 앱의 공유 메뉴에서 Took을 고르면 뜨는 화면.
 * 스크린샷 같은 이미지는 클라우드 Gemini가 읽어 일정으로 등록하고, 글은 앱에서 입력한 것처럼 등록한다.
 */
@AndroidEntryPoint
class ShareCaptureActivity : ComponentActivity() {

    private val viewModel: ShareCaptureViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val imageUri = sharedImageUri(intent)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        when {
            intent.action != Intent.ACTION_SEND -> viewModel.onNothingShared()
            imageUri != null -> viewModel.captureImage(imageUri)
            !text.isNullOrBlank() -> viewModel.captureText(text)
            else -> viewModel.onNothingShared()
        }

        setContent {
            TookTheme {
                val colors = LocalTookColors.current
                val state by viewModel.state.collectAsStateWithLifecycle()

                LaunchedEffect(state) {
                    if (state is ShareCaptureState.Done) {
                        WidgetUpdater.update(this@ShareCaptureActivity)
                        delay(RESULT_VISIBLE_MS)
                        finish()
                    }
                }

                CaptureOverlayCard(
                    headline = when (val current = state) {
                        ShareCaptureState.Interpreting -> tr("일정으로 바꾸는 중", "Turning it into a task")
                        is ShareCaptureState.Done -> current.message
                        is ShareCaptureState.Failed -> current.message
                    },
                    detail = when (val current = state) {
                        ShareCaptureState.Interpreting -> if (imageUri != null) "Gemini" else ""
                        is ShareCaptureState.Done -> current.note.takeIf { it.isNotBlank() }?.let { "\"$it\"" }.orEmpty()
                        is ShareCaptureState.Failed -> ""
                    },
                    onDismiss = ::finish,
                    leading = {
                        when (state) {
                            ShareCaptureState.Interpreting ->
                                CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(36.dp))
                            is ShareCaptureState.Done -> Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(36.dp),
                            )
                            is ShareCaptureState.Failed -> Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    },
                    buttons = {
                        if (state is ShareCaptureState.Failed) {
                            TextButton(onClick = ::finish) { Text(tr("닫기", "Close"), color = colors.textMuted) }
                        }
                    },
                )
            }
        }
    }

    private fun sharedImageUri(intent: Intent): Uri? {
        if (intent.type?.startsWith("image/") != true) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    private companion object {
        const val RESULT_VISIBLE_MS = 2_000L
    }
}
