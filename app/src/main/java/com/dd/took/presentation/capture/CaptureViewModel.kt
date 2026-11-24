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
import com.dd.took.domain.repository.TaskRepository
import com.dd.took.domain.usecase.CaptureDraft
import com.dd.took.domain.usecase.CaptureDraftEditor
import com.dd.took.domain.usecase.CaptureResult
import com.dd.took.domain.usecase.CaptureTaskUseCase
import com.dd.took.domain.usecase.scheduledTime
import com.dd.took.domain.usecase.title
import com.dd.took.domain.usecase.CompleteTaskUseCase
import com.dd.took.domain.usecase.DeleteTaskUseCase
import com.dd.took.domain.usecase.LogEventUseCase
import com.dd.took.domain.usecase.ShouldShowConsentPromptUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject

private const val PREVIEW_DEBOUNCE_MS = 300L

/** 기본 파서 미리보기를 띄운 뒤, 입력이 이만큼 더 멈춰 있으면 AI로 다시 해석한다 */
private const val AI_PREVIEW_IDLE_MS = 500L

@HiltViewModel
class CaptureViewModel @Inject constructor(
    private val captureTaskUseCase: CaptureTaskUseCase,
    private val completeTaskUseCase: CompleteTaskUseCase,
    private val taskRepository: TaskRepository,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val logEventUseCase: LogEventUseCase,
    private val shouldShowConsentPromptUseCase: ShouldShowConsentPromptUseCase,
    private val userPreferences: UserPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptureUiState())
    private var previewJob: Job? = null
    val uiState: StateFlow<CaptureUiState> = _uiState

    private val _consentAcceptedEvent = MutableSharedFlow<Unit>()
    val consentAcceptedEvent: SharedFlow<Unit> = _consentAcceptedEvent.asSharedFlow()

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
        // 미리보기를 고치는 중에는 원문을 바꿀 수 없다
        if (_uiState.value.isDraftLocked) return
        val textChanged = newValue.text != _uiState.value.inputText.text
        _uiState.update { it.copy(inputText = newValue) }
        if (textChanged) schedulePreview(newValue.text)
    }

    // 칩을 눌러 텍스트를 주입할 때 호출됨
    fun onChipClick(text: String) {
        if (_uiState.value.isDraftLocked) return
        _uiState.update {
            it.copy(
                inputText = TextFieldValue(
                    text = text,
                    selection = TextRange(text.length) // 핵심: 커서를 텍스트 맨 끝으로 배치
                )
            )
        }
        schedulePreview(text, debounce = false)
    }

    fun onSubmit() {
        val state = _uiState.value
        val text = state.inputText.text.trim()
        if (text.isBlank()) return
        // 잠금 상태면 사용자가 고친 미리보기 그대로 저장한다
        val editedDraft = state.draft?.takeIf { state.isDraftLocked }
        // AI가 여러 할 일로 나눈 미리보기를 보고 보낸 경우: 본 그대로 한 번에 저장한다
        val splitDrafts = state.splitDrafts.takeIf {
            !state.isDraftLocked && it.isNotEmpty() && it.first().rawInput == text
        }
        // AI가 해석한 미리보기를 보고 보냈거나 "하나로 등록"을 고른 경우: 다시 해석하지 않고 본 그대로 저장한다
        val shownDraft = state.draft?.takeIf {
            !state.isDraftLocked && it.rawInput == text &&
                (it.source != ParserType.LOCAL || state.splitDismissed)
        }

        cancelPreview()
        _uiState.update {
            it.copy(
                inputText = TextFieldValue(""),
                isLoading = true,
                draft = null,
                isDraftLocked = false,
                draftSheet = null,
                splitDrafts = emptyList(),
                splitDismissed = false,
            )
        }

        viewModelScope.launch {
            val result = when {
                editedDraft != null -> captureTaskUseCase.commitDraft(editedDraft)
                splitDrafts != null -> captureTaskUseCase.commitDrafts(splitDrafts)
                shownDraft != null -> captureTaskUseCase.commitDraft(shownDraft, edited = false)
                else -> captureTaskUseCase.commit(text)
            }
            handleCaptureResult(result)
        }
    }

    // ── 입력 미리보기 ──────────────────────────────────────────────

    /**
     * 입력이 멈추면 파싱해서 미리보기를 갱신한다. 캘린더 조회가 있을 수 있어 IO에서 돌린다.
     * 1) 기본 파서 결과를 바로 띄우고 2) 입력이 조금 더 멈춰 있으면 AI 해석으로 바꾼다.
     */
    private fun schedulePreview(text: String, debounce: Boolean = true) {
        cancelPreview()
        // 입력이 바뀌면 이전 문장에 대한 나누기 결과는 버린다
        _uiState.update { it.copy(splitDrafts = emptyList(), splitDismissed = false) }
        if (text.isBlank()) {
            _uiState.update { it.copy(draft = null) }
            return
        }
        previewJob = viewModelScope.launch {
            if (debounce) delay(PREVIEW_DEBOUNCE_MS)
            val draft = loadDraft(text)
            _uiState.update { state ->
                // 그사이 입력이 바뀌었거나 사용자가 미리보기를 고치기 시작했으면 버린다
                if (state.isDraftLocked || state.inputText.text != text) state
                else state.copy(draft = draft)
            }

            delay(AI_PREVIEW_IDLE_MS)
            _uiState.update { it.copy(isAiInterpreting = true) }
            val aiDrafts = withContext(Dispatchers.IO) {
                runCatching { captureTaskUseCase.previewDraftsWithAi(text) }.getOrNull()
            }
            _uiState.update { state ->
                when {
                    state.isDraftLocked || state.inputText.text != text -> state
                    // AI가 쓸 만한 답을 내지 못했으면 기본 파서 미리보기를 그대로 둔다
                    aiDrafts.isNullOrEmpty() -> state.copy(isAiInterpreting = false)
                    // 서로 다른 할 일 여러 개: 목록으로 보여 준다. 기본 파서 초안은 "하나로 등록"용으로 남겨 둔다
                    aiDrafts.size > 1 -> state.copy(splitDrafts = aiDrafts, isAiInterpreting = false)
                    else -> state.copy(draft = aiDrafts.single(), isAiInterpreting = false)
                }
            }
        }
    }

    /** AI가 나눈 여러 할 일 대신 입력 전체를 일정 하나로 등록하기로 한다 */
    fun onMergeSplit() {
        _uiState.update { it.copy(splitDrafts = emptyList(), splitDismissed = true) }
    }

    /** 진행 중인 미리보기(기본 파서·AI)를 멈춘다 */
    private fun cancelPreview() {
        previewJob?.cancel()
        _uiState.update { it.copy(isAiInterpreting = false) }
    }

    private suspend fun loadDraft(text: String): CaptureDraft? = withContext(Dispatchers.IO) {
        runCatching { captureTaskUseCase.previewDraft(text) }.getOrNull()
    }

    /**
     * 미리보기를 고치기 시작: 원문 입력창을 잠근다.
     * 디바운스 중이라 미리보기가 지금 원문과 다르면 먼저 다시 파싱한다.
     */
    private fun lockDraftThen(action: (CaptureDraft) -> Unit = {}) {
        val state = _uiState.value
        val draft = state.draft ?: return
        val text = state.inputText.text.trim()
        if (state.isDraftLocked || draft.rawInput == text) {
            cancelPreview()
            _uiState.update { it.copy(isDraftLocked = true) }
            action(draft)
            return
        }
        cancelPreview()
        previewJob = viewModelScope.launch {
            val fresh = loadDraft(text) ?: return@launch
            _uiState.update { it.copy(draft = fresh, isDraftLocked = true) }
            action(fresh)
        }
    }

    fun onDraftDateClick(index: Int) = lockDraftThen { draft ->
        if (index in draft.occurrences.indices) {
            _uiState.update { it.copy(draftSheet = DraftSheet.Date(index)) }
        }
    }

    fun onDraftTimeClick() = lockDraftThen { draft ->
        if (draft.hasTime) _uiState.update { it.copy(draftSheet = DraftSheet.Time) }
    }

    fun onDraftAddTimeClick() = lockDraftThen {
        _uiState.update { it.copy(draftSheet = DraftSheet.DateTime) }
    }

    fun onDraftTitleFocused() = lockDraftThen()

    fun onDraftTitleChange(title: String) {
        if (_uiState.value.draft == null) return
        lockDraftThen()
        _uiState.update { state -> state.copy(draft = state.draft?.copy(title = title)) }
    }

    fun dismissDraftSheet() {
        _uiState.update { it.copy(draftSheet = null) }
    }

    /** 날짜 시트에서 고른 날짜 (시각은 유지) */
    fun onDraftDateSelected(index: Int, millis: Long) {
        val date = Instant.fromEpochMilliseconds(millis)
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
        _uiState.update { state ->
            state.copy(
                draft = state.draft?.let { CaptureDraftEditor.changeDate(it, index, date) },
                draftSheet = null,
            )
        }
    }

    /** 시간 시트에서 고른 시각. 모든 날짜에 적용 */
    fun onDraftTimeSelected(millis: Long) {
        val time = Instant.fromEpochMilliseconds(millis)
            .toLocalDateTime(TimeZone.currentSystemDefault()).time
        _uiState.update { state ->
            state.copy(
                draft = state.draft?.let { CaptureDraftEditor.changeTime(it, time.hour, time.minute) },
                draftSheet = null,
            )
        }
    }

    /** 시간 없는 입력에 날짜·시간 추가 */
    fun onDraftDateTimeSelected(millis: Long) {
        _uiState.update { state ->
            state.copy(
                draft = state.draft?.let { CaptureDraftEditor.setDateTime(it, millis) },
                draftSheet = null,
            )
        }
    }

    /** ✕: 미리보기 수정을 버리고 원문 입력으로 돌아간다 */
    fun discardDraftEdits() {
        _uiState.update { it.copy(isDraftLocked = false, draftSheet = null) }
        schedulePreview(_uiState.value.inputText.text, debounce = false)
    }

    private suspend fun handleCaptureResult(result: CaptureResult) {
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                feedback = when (result) {
                    is CaptureResult.Scheduled ->
                        CaptureFeedback.Scheduled(result.title, result.scheduledAt, result.durationMinutes)
                    is CaptureResult.CompletedScheduled ->
                        CaptureFeedback.CompletedScheduled(result.title, result.scheduledAt)
                    is CaptureResult.Buffered ->
                        CaptureFeedback.Buffered(result.title)
                    is CaptureResult.ScheduledRecurring ->
                        CaptureFeedback.ScheduledRecurring(
                            result.title, result.scheduledAt, result.recurrenceDescription,
                            result.durationMinutes,
                        )
                    is CaptureResult.ScheduledWithPremiumHint ->
                        CaptureFeedback.ScheduledWithPremiumHint(
                            result.title, result.scheduledAt, result.hintMessage,
                            result.durationMinutes,
                        )
                    is CaptureResult.MultiScheduled ->
                        CaptureFeedback.MultiScheduled(
                            title = result.title,
                            count = result.scheduledTimes.size,
                            recurrenceDescription = result.recurrenceDescription,
                            distinctItems = if (result.titles.toSet().size > 1) {
                                result.titles.zip(result.scheduledTimes)
                            } else emptyList(),
                        )
                    is CaptureResult.BufferedWithCalendarHint ->
                        CaptureFeedback.BufferedWithCalendarHint(result.title, result.hint)
                    is CaptureResult.BufferedWithPremiumCalendarHint ->
                        CaptureFeedback.BufferedWithPremiumCalendarHint(result.title)
                    is CaptureResult.Batch -> CaptureFeedback.Batch(
                        result.results.mapNotNull { item -> item.title()?.let { it to item.scheduledTime() } },
                    )
                    is CaptureResult.Empty -> null
                },
                leadSuggestion = leadSuggestionOf(result),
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

    /** 캡처 결과에서 알림 시각 제안을 꺼낸다. 미래 일정에만 적용 */
    private fun leadSuggestionOf(result: CaptureResult): LeadSuggestionUi? {
        val now = System.currentTimeMillis()
        return when (result) {
            is CaptureResult.Scheduled -> result.suggestedLeadOffsetMinutes?.let {
                LeadSuggestionUi(listOf(result.id), it, result.scheduledAt)
            }
            is CaptureResult.ScheduledRecurring -> result.suggestedLeadOffsetMinutes?.let {
                LeadSuggestionUi(listOf(result.id), it, result.scheduledAt)
            }
            is CaptureResult.ScheduledWithPremiumHint -> result.suggestedLeadOffsetMinutes?.let {
                LeadSuggestionUi(listOf(result.id), it, result.scheduledAt)
            }
            is CaptureResult.MultiScheduled -> result.suggestedLeadOffsetMinutes?.let { offset ->
                val future = result.ids.zip(result.scheduledTimes).filter { it.second > now }
                if (future.isEmpty()) null
                else LeadSuggestionUi(future.map { it.first }, offset, future.minOf { it.second })
            }
            else -> null
        }
    }

    /** 알림 시각 제안 칩 탭: 오프셋 저장 + 알림 재스케줄 */
    fun applyLeadSuggestion() {
        val suggestion = _uiState.value.leadSuggestion ?: return
        if (suggestion.confirmed) return
        _uiState.update { it.copy(leadSuggestion = suggestion.copy(confirmed = true)) }
        viewModelScope.launch {
            suggestion.taskIds.forEach { id ->
                taskRepository.updateLeadOffset(id, suggestion.offsetMinutes)
            }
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
        _uiState.update { it.copy(feedback = null, leadSuggestion = null) }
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

}
