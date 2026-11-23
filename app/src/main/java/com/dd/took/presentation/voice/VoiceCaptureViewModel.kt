package com.dd.took.presentation.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd.took.domain.ai.ScheduleInterpreter
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.usecase.CaptureResult
import com.dd.took.domain.usecase.CaptureTaskUseCase
import com.dd.took.notification.toShortFeedback
import com.dd.took.util.tr
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

sealed interface VoiceCaptureState {
    /** 마이크 권한을 기다리는 중 */
    data object WaitingForPermission : VoiceCaptureState
    data object Recording : VoiceCaptureState
    /** 녹음을 클라우드 모델로 보내 해석하는 중 */
    data object Interpreting : VoiceCaptureState
    data class Done(val message: String, val transcript: String) : VoiceCaptureState
    data class Failed(val message: String) : VoiceCaptureState
}

@HiltViewModel
class VoiceCaptureViewModel @Inject constructor(
    private val scheduleInterpreter: ScheduleInterpreter,
    private val captureTaskUseCase: CaptureTaskUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow<VoiceCaptureState>(VoiceCaptureState.WaitingForPermission)
    val state: StateFlow<VoiceCaptureState> = _state

    fun onRecordingStarted() {
        _state.value = VoiceCaptureState.Recording
    }

    fun onFailed(message: String) {
        _state.value = VoiceCaptureState.Failed(message)
    }

    /** 녹음이 끝났다. 해석해서 일정으로 저장한다 */
    fun onRecorded(audio: ByteArray?, mimeType: String) {
        if (_state.value != VoiceCaptureState.Recording) return
        if (audio == null) {
            onFailed(tr("녹음이 너무 짧아요. 다시 말해 주세요", "That was too short. Please try again"))
            return
        }
        _state.value = VoiceCaptureState.Interpreting
        viewModelScope.launch {
            val voice = withContext(Dispatchers.IO) {
                withTimeoutOrNull(INTERPRET_TIMEOUT_MS) { scheduleInterpreter.interpretAudio(audio, mimeType) }
            }
            if (voice == null) {
                onFailed(
                    tr(
                        "음성을 해석하지 못했어요. 인터넷 연결과 설정의 '클라우드 AI 사용'을 확인해 주세요",
                        "Couldn't interpret the recording. Check your connection and 'Use cloud AI' in Settings",
                    ),
                )
                return@launch
            }
            val result = withContext(Dispatchers.IO) { captureTaskUseCase.commitMedia(voice, AnalyticsEvents.Source.VOICE) }
            _state.value = if (result is CaptureResult.Empty) {
                VoiceCaptureState.Failed(tr("말소리를 듣지 못했어요", "I didn't hear anything"))
            } else {
                VoiceCaptureState.Done(result.toShortFeedback(), voice.text)
            }
        }
    }

    private companion object {
        const val INTERPRET_TIMEOUT_MS = 20_000L
    }
}
