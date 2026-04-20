package com.took.presentation.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.took.domain.usecase.CaptureResult
import com.took.domain.usecase.CaptureTaskUseCase
import com.took.domain.repository.TaskRepository
import com.took.domain.model.LogEvent
import com.took.domain.usecase.LogEventUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedback = null) }
    }

    fun showSnoozeSheet(taskId: Long) {
        _uiState.update { it.copy(snoozeSheetTaskId = taskId) }
    }

    fun dismissSnoozeSheet() {
        _uiState.update { it.copy(snoozeSheetTaskId = null) }
    }

    fun snoozeTask(taskId: Long, minutes: Int) {
        dismissSnoozeSheet()
        if (minutes <= 0) return // 버퍼 이동/재설정은 별도 처리
        viewModelScope.launch {
            taskRepository.snoozeTask(taskId, minutes)
        }
    }

    fun completeTask(taskId: Long) {
        dismissSnoozeSheet()
        viewModelScope.launch {
            taskRepository.complete(taskId)
        }
    }
}
