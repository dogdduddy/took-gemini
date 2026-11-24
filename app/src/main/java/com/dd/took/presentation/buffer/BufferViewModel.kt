package com.dd.took.presentation.buffer

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.dd.took.domain.later.PrepareLaterSuggestionsUseCase
import com.dd.took.domain.later.LaterSuggestion
import com.dd.took.domain.later.LaterPlanRepository
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.analytics.AnalyticsEvents
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.model.Task
import com.dd.took.domain.usecase.DeleteTaskUseCase
import com.dd.took.domain.usecase.GetBufferedTasksUseCase
import com.dd.took.domain.usecase.LogEventUseCase
import com.dd.took.domain.usecase.ScheduleTaskUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class BufferUiState(
    val tasks: List<Task> = emptyList(),
    val isLoading: Boolean = false,
    val selectedTaskForPicker: Task? = null,
    /** 일정 id → AI가 준비해 둔 시간 제안 */
    val suggestions: Map<Long, LaterSuggestion> = emptyMap(),
    /** 아직 제안이 없는 일정에 대해 지금 제안을 준비하는 중 */
    val isPreparingSuggestions: Boolean = false,
)

@HiltViewModel
class BufferViewModel @Inject constructor(
    private val getBufferedTasks: GetBufferedTasksUseCase,
    private val scheduleTaskUseCase: ScheduleTaskUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val logEventUseCase: LogEventUseCase,
    private val laterPlanRepository: LaterPlanRepository,
    private val prepareLaterSuggestions: PrepareLaterSuggestionsUseCase,
    private val analyticsLogger: AnalyticsLogger,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BufferUiState())
    val uiState: StateFlow<BufferUiState> = _uiState

    private val _deletedTask = MutableSharedFlow<Task>()
    val deletedTask = _deletedTask.asSharedFlow()

    init {
        viewModelScope.launch {
            getBufferedTasks().collect { tasks ->
                _uiState.update { it.copy(tasks = tasks) }
            }
        }
        viewModelScope.launch {
            logEventUseCase { ts, sid ->
                LogEvent.ScreenViewed(timestamp = ts, sessionId = sid, screenName = "buffer")
            }
        }
        viewModelScope.launch {
            laterPlanRepository.observePending().collect { pending ->
                _uiState.update { state -> state.copy(suggestions = pending.associateBy { it.taskId }) }
            }
        }
        // 밤에 미리 준비하지 못한 일정이 있으면 화면을 여는 지금 준비한다. 이미 제안했거나 거절한 일정은 건너뛴다
        viewModelScope.launch {
            val nothingToPrepare = withContext(Dispatchers.IO) {
                runCatching { laterPlanRepository.tasksNeedingSuggestion(limit = 1).isEmpty() }.getOrDefault(true)
            }
            if (nothingToPrepare) return@launch
            _uiState.update { it.copy(isPreparingSuggestions = true) }
            runCatching { withContext(Dispatchers.IO) { prepareLaterSuggestions(inForeground = true) } }
            _uiState.update { it.copy(isPreparingSuggestions = false) }
        }
    }

    /** 제안한 시각으로 일정을 잡는다 */
    fun applySuggestion(taskId: Long) {
        val suggestion = _uiState.value.suggestions[taskId] ?: return
        viewModelScope.launch {
            scheduleTaskUseCase(taskId, suggestion.scheduledAt)
            laterPlanRepository.remove(taskId)
            analyticsLogger.logEvent(AnalyticsEvents.LATER_PLAN_APPLIED, emptyMap())
        }
    }

    /** 제안을 거절한다. 이 일정은 다시 제안하지 않는다 */
    fun declineSuggestion(taskId: Long) {
        viewModelScope.launch {
            laterPlanRepository.decline(taskId)
            analyticsLogger.logEvent(AnalyticsEvents.LATER_PLAN_DECLINED, emptyMap())
        }
    }

    fun openDateTimePicker(task: Task) {
        _uiState.update { it.copy(selectedTaskForPicker = task) }
    }

    fun closeDateTimePicker() {
        _uiState.update { it.copy(selectedTaskForPicker = null) }
    }

    fun scheduleWithTime(taskId: Long, scheduledAtMs: Long) {
        _uiState.update { it.copy(selectedTaskForPicker = null) }
        viewModelScope.launch {
            // DB 업데이트 + 알림 예약 + 캘린더 동기화가 모두 repository에서 처리됨
            scheduleTaskUseCase(taskId, scheduledAtMs)
        }
    }

    fun scheduleTomorrow10(task: Task) {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        scheduleWithTime(task.id, cal.timeInMillis)
    }

    fun scheduleWeekend(task: Task) {
        val cal = Calendar.getInstance()
        val todayDow = cal.get(Calendar.DAY_OF_WEEK)
        val daysToSat = (Calendar.SATURDAY - todayDow + 7) % 7
        val add = if (daysToSat == 0) 7 else daysToSat
        cal.add(Calendar.DAY_OF_MONTH, add)
        cal.set(Calendar.HOUR_OF_DAY, 10)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        scheduleWithTime(task.id, cal.timeInMillis)
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            deleteTaskUseCase(task.id)
            _deletedTask.emit(task)
        }
    }

    fun restoreTask(taskId: Long) {
        viewModelScope.launch {
            deleteTaskUseCase.restore(taskId)
        }
    }
}
