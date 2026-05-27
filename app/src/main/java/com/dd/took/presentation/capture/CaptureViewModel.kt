package com.dd.took.presentation.capture

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd.took.data.local.UserPreferences
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.model.ParserType
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.repository.PlusSubscriptionRepository
import com.dd.took.domain.repository.TaskRepository
import com.dd.took.domain.usecase.CaptureResult
import com.dd.took.domain.usecase.CaptureTaskUseCase
import com.dd.took.domain.usecase.CompleteTaskUseCase
import com.dd.took.domain.usecase.DeleteTaskUseCase
import com.dd.took.domain.usecase.LogEventUseCase
import com.dd.took.domain.usecase.PreviewResult
import com.dd.took.domain.usecase.ShouldShowConsentPromptUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CaptureViewModel @Inject constructor(
    private val captureTaskUseCase: CaptureTaskUseCase,
    private val completeTaskUseCase: CompleteTaskUseCase,
    private val taskRepository: TaskRepository,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val logEventUseCase: LogEventUseCase,
    private val shouldShowConsentPromptUseCase: ShouldShowConsentPromptUseCase,
    private val userPreferences: UserPreferences,
    private val plusSubscriptionRepository: PlusSubscriptionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptureUiState())
    val uiState: StateFlow<CaptureUiState> = _uiState

    private val _consentAcceptedEvent = MutableSharedFlow<Unit>()
    val consentAcceptedEvent: SharedFlow<Unit> = _consentAcceptedEvent.asSharedFlow()

    private val _navigateToPaywallEvent = MutableSharedFlow<Unit>()
    val navigateToPaywallEvent: SharedFlow<Unit> = _navigateToPaywallEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            taskRepository.getRecentCaptured().collect { tasks ->
                _uiState.update { it.copy(recentTasks = tasks) }
            }
        }
        viewModelScope.launch {
            taskRepository.getUpcomingTasks().collect { tasks ->
                _uiState.update { it.copy(upcomingTasks = tasks) }
            }
        }
        viewModelScope.launch {
            taskRepository.getUpcomingCountBeyond().collect { count ->
                _uiState.update { it.copy(upcomingBeyondCount = count) }
            }
        }
        viewModelScope.launch {
            logEventUseCase { ts, sid ->
                LogEvent.ScreenViewed(timestamp = ts, sessionId = sid, screenName = "capture")
            }
        }
    }

    fun onInputChange(newValue: TextFieldValue) {
        _uiState.update { it.copy(inputText = newValue) }
    }

    // 칩을 눌러 텍스트를 주입할 때 호출됨
    fun onChipClick(text: String) {
        _uiState.update {
            it.copy(
                inputText = TextFieldValue(
                    text = text,
                    selection = TextRange(text.length) // 핵심: 커서를 텍스트 맨 끝으로 배치
                )
            )
        }
    }

    fun onSubmit() {
        val text = _uiState.value.inputText.text.trim()
        if (text.isBlank()) return

        _uiState.update { it.copy(inputText = TextFieldValue(""), isLoading = true) }

        viewModelScope.launch {
            val previewResult = captureTaskUseCase.preview(text)

            if (previewResult is PreviewResult.Parsed && previewResult.needsPlusPreview) {
                val todayCount = plusSubscriptionRepository.getTodayPreviewCount()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        pendingPlusInput = text,
                        pendingPlusPreviewCount = todayCount,
                        pendingPlusExceeded = todayCount >= DAILY_PREVIEW_LIMIT,
                    )
                }
            } else {
                val result = captureTaskUseCase.commit(text)
                handleCaptureResult(result)
            }
        }
    }

    private suspend fun handleCaptureResult(result: CaptureResult) {
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                feedback = when (result) {
                    is CaptureResult.Scheduled ->
                        CaptureFeedback.Scheduled(result.title, result.scheduledAt)
                    is CaptureResult.CompletedScheduled ->
                        CaptureFeedback.CompletedScheduled(result.title, result.scheduledAt)
                    is CaptureResult.Buffered ->
                        CaptureFeedback.Buffered(result.title)
                    is CaptureResult.ScheduledRecurring ->
                        CaptureFeedback.ScheduledRecurring(
                            result.title, result.scheduledAt, result.recurrenceDescription,
                        )
                    is CaptureResult.ScheduledWithPremiumHint ->
                        CaptureFeedback.ScheduledWithPremiumHint(
                            result.title, result.scheduledAt, result.hintMessage,
                        )
                    is CaptureResult.BufferedWithCalendarHint ->
                        CaptureFeedback.BufferedWithCalendarHint(result.title, result.hint)
                    is CaptureResult.BufferedWithPremiumCalendarHint ->
                        CaptureFeedback.BufferedWithPremiumCalendarHint(result.title)
                    is CaptureResult.Empty -> null
                },
            )
        }

        if (result !is CaptureResult.Empty) {
            // 피드백 배너(1.5초) + 자연스러운 간격(0.5초) 후 권유 조건 체크
            kotlinx.coroutines.delay(2000)
            if (!_uiState.value.showConsentPrompt && shouldShowConsentPromptUseCase()) {
                _uiState.update { it.copy(showConsentPrompt = true) }
            }
        }
    }

    fun onPreviewTryOnce() {
        val input = _uiState.value.pendingPlusInput ?: return
        viewModelScope.launch {
            plusSubscriptionRepository.incrementAndGetPreviewCount()
            _uiState.update { it.copy(pendingPlusInput = null, isLoading = true, feedback = null) }
            // usePremiumOverride=true: 이번 한 번은 Plus로 변환
            val result = captureTaskUseCase.commit(input, usePremiumOverride = true)
            handleCaptureResult(result)
        }
    }

    fun onPreviewSaveToBuffer() {
        val input = _uiState.value.pendingPlusInput ?: return
        viewModelScope.launch {
            taskRepository.saveBuffered(input, input, ParserType.MANUAL)
            _uiState.update {
                it.copy(
                    pendingPlusInput = null,
                    feedback = CaptureFeedback.Buffered(input),
                )
            }
        }
    }

    fun onPreviewDismiss() {
        _uiState.update { it.copy(pendingPlusInput = null) }
    }

    fun onNavigateToPaywallFromPreview() {
        viewModelScope.launch {
            _navigateToPaywallEvent.emit(Unit)
            _uiState.update { it.copy(pendingPlusInput = null) }
        }
    }

    fun onConsentAccepted() {
        viewModelScope.launch {
            userPreferences.recordConsentPromptAccepted()
            _uiState.update { it.copy(showConsentPrompt = false) }
            _consentAcceptedEvent.emit(Unit)
        }
    }

    fun onConsentDeclined() {
        viewModelScope.launch {
            userPreferences.recordConsentPromptDeclined()
            _uiState.update { it.copy(showConsentPrompt = false) }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedback = null) }
    }

    fun toggleUpcoming() {
        _uiState.update { it.copy(isUpcomingExpanded = !it.isUpcomingExpanded) }
    }

    fun showSnoozeSheet(taskId: Long) {
        _uiState.update { it.copy(snoozeSheetTaskId = taskId) }
    }

    fun dismissSnoozeSheet() {
        _uiState.update { it.copy(snoozeSheetTaskId = null) }
    }

    fun snoozeTask(taskId: Long, minutes: Int) {
        dismissSnoozeSheet()
        when {
            minutes == -2 -> {
                _uiState.update { it.copy(rescheduleSheetTaskId = taskId) }
            }
            minutes == -1 -> {
                viewModelScope.launch {
                    taskRepository.moveToBuffered(taskId)
                }
            }
            minutes > 0 -> {
                viewModelScope.launch {
                    taskRepository.snoozeTask(taskId, minutes)
                }
            }
        }
    }

    fun completeTask(taskId: Long, nagCount: Int = 0) {
        dismissSnoozeSheet()
        viewModelScope.launch {
            completeTaskUseCase(taskId, nagCount)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            deleteTaskUseCase(taskId)
        }
    }

    fun showRescheduleSheet(taskId: Long) {
        _uiState.update { it.copy(rescheduleSheetTaskId = taskId) }
    }

    fun dismissRescheduleSheet() {
        _uiState.update { it.copy(rescheduleSheetTaskId = null) }
    }

    fun rescheduleTask(taskId: Long, scheduledAt: Long) {
        dismissRescheduleSheet()
        viewModelScope.launch {
            val task = (uiState.value.recentTasks + uiState.value.upcomingTasks)
                .find { it.id == taskId }
            if (task?.status == TaskStatus.BUFFERED) {
                taskRepository.updateToScheduled(taskId, scheduledAt)
            } else {
                taskRepository.reschedule(taskId, scheduledAt)
            }
        }
    }

    fun stopRecurrence(taskId: Long) {
        viewModelScope.launch {
            taskRepository.stopRecurrence(taskId)
        }
    }

    fun deleteRecurrenceGroup(taskId: Long) {
        viewModelScope.launch {
            taskRepository.deleteRecurrenceGroup(taskId)
        }
    }

    fun startEditing(task: Task) {
        _uiState.update { it.copy(editingTask = task, editingText = task.parsedTitle) }
    }

    fun onEditTextChange(text: String) {
        _uiState.update { it.copy(editingText = text) }
    }

    fun submitEdit() {
        val task = _uiState.value.editingTask ?: return
        val newTitle = _uiState.value.editingText.trim()
        if (newTitle.isBlank()) return
        _uiState.update { it.copy(editingTask = null, editingText = "") }
        viewModelScope.launch {
            taskRepository.updateTitle(task.id, newTitle)
        }
    }

    fun cancelEdit() {
        _uiState.update { it.copy(editingTask = null, editingText = "") }
    }

    companion object {
        private const val DAILY_PREVIEW_LIMIT = 3
    }
}
