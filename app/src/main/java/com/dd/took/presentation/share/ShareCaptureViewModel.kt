package com.dd.took.presentation.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd.took.domain.ai.ScheduleInterpreter
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.usecase.CaptureResult
import com.dd.took.domain.usecase.CaptureTaskUseCase
import com.dd.took.notification.toShortFeedback
import com.dd.took.util.tr
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import javax.inject.Inject

sealed interface ShareCaptureState {
    data object Interpreting : ShareCaptureState
    /** @param note 이미지에서 읽은 한 줄 메모 또는 공유받은 문장 */
    data class Done(val message: String, val note: String) : ShareCaptureState
    data class Failed(val message: String) : ShareCaptureState
}

/** 다른 앱에서 공유한 이미지(스크린샷)나 글을 일정으로 등록한다 */
@HiltViewModel
class ShareCaptureViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scheduleInterpreter: ScheduleInterpreter,
    private val captureTaskUseCase: CaptureTaskUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow<ShareCaptureState>(ShareCaptureState.Interpreting)
    val state: StateFlow<ShareCaptureState> = _state
    private var started = false

    /** 공유받은 글: 앱에서 입력한 것과 같은 경로(온디바이스 우선, 클라우드 폴백)로 등록한다 */
    fun captureText(text: String) {
        if (started) return
        started = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                captureTaskUseCase.commit(text, source = AnalyticsEvents.Source.SHARE)
            }
            _state.value = result.toState(note = text.trim())
        }
    }

    /** 공유받은 이미지: 클라우드 Gemini가 읽어 일정 하나를 찾는다 */
    fun captureImage(uri: Uri) {
        if (started) return
        started = true
        viewModelScope.launch {
            val jpeg = withContext(Dispatchers.IO) { runCatching { loadAsJpeg(uri) }.getOrNull() }
            if (jpeg == null) {
                _state.value = ShareCaptureState.Failed(tr("이미지를 열 수 없어요", "Couldn't open the image"))
                return@launch
            }
            val media = withContext(Dispatchers.IO) {
                withTimeoutOrNull(INTERPRET_TIMEOUT_MS) { scheduleInterpreter.interpretImage(jpeg, "image/jpeg") }
            }
            if (media == null) {
                _state.value = ShareCaptureState.Failed(
                    tr(
                        "이미지에서 일정을 찾지 못했어요. 인터넷 연결과 설정의 '클라우드 AI 사용'을 확인해 주세요",
                        "Couldn't find a task in the image. Check your connection and 'Use cloud AI' in Settings",
                    ),
                )
                return@launch
            }
            val result = withContext(Dispatchers.IO) {
                captureTaskUseCase.commitMedia(media, AnalyticsEvents.Source.SHARE)
            }
            _state.value = result.toState(note = media.text)
        }
    }

    fun onNothingShared() {
        _state.value = ShareCaptureState.Failed(tr("등록할 내용이 없어요", "There is nothing to add"))
    }

    private fun CaptureResult.toState(note: String): ShareCaptureState =
        if (this is CaptureResult.Empty) {
            ShareCaptureState.Failed(tr("등록할 내용이 없어요", "There is nothing to add"))
        } else {
            ShareCaptureState.Done(toShortFeedback(), note)
        }

    /** 긴 변이 [MAX_IMAGE_SIDE] 이하가 되도록 줄여 JPEG로 만든다. 원본 파일은 건드리지 않는다 */
    private fun loadAsJpeg(uri: Uri): ByteArray? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // 크기만 잴 때 decodeStream은 성공해도 null을 돌려준다. 읽혔는지는 아래 outWidth/outHeight로 판단한다
        (resolver.openInputStream(uri) ?: return null).use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_IMAGE_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return null
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            bitmap.recycle()
            out.toByteArray()
        }
    }

    private companion object {
        const val INTERPRET_TIMEOUT_MS = 25_000L
        const val MAX_IMAGE_SIDE = 2_048
    }
}
