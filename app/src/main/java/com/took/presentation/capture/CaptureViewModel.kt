package com.took.presentation.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.took.domain.usecase.CaptureResult
import com.took.domain.usecase.CaptureTaskUseCase
import com.took.domain.repository.TaskRepository
import com.took.domain.model.LogEvent
import com.took.domain.usecase.LogEventUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CaptureViewModel @Inject constructor(
    private val captureTaskUseCase: CaptureTaskUseCase,
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptureUiState())
    val uiState: StateFlow<CaptureUiState> = _uiState

    // 알림 스케줄러 이벤트: Pair(taskId, scheduledAt)
    private val _scheduleEvent = MutableSharedFlow<Pair<Long, Long>>()
    val scheduleEvent = _scheduleEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            taskRepository.getRecentCaptured(10).collect { tasks ->
                _uiState.update { it.copy(recentTasks = tasks) }
            }
        }
        viewModelScope.launch {
            logEventUseCase { ts, sid ->
                LogEvent.ScreenViewed(timestamp = ts, sessionId = sid, screenName = "capture")
            }
        }
    }

    fun onInputChange(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun onSubmit() {
        val text = _uiState.value.inputText.trim()
        if (text.isBlank()) return

        // 입력창 즉시 클리어 (3초 내 저장 목표)
        _uiState.update { it.copy(inputText = "", isLoading = true, feedback = null) }

        viewModelScope.launch {
            val result = captureTaskUseCase(text)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    feedback = when (result) {
                        is CaptureResult.Scheduled ->
                            CaptureFeedback.Scheduled(result.title, result.scheduledAt)
                        is CaptureResult.Buffered ->
                            CaptureFeedback.Buffered(result.title)
                        is CaptureResult.Empty -> null
                    },
                )
            }
            // SCHEDULED → 알림 스케줄 이벤트 발행
            if (result is CaptureResult.Scheduled) {
                _scheduleEvent.emit(Pair(result.id, result.scheduledAt))
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedback = null) }
    }
}
