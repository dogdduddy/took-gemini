package com.dd.took.presentation.settings

import com.dd.took.data.ai.FirebaseScheduleInterpreter
import com.dd.took.domain.ai.AiStatus
import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd.took.data.local.UserPreferences
import com.dd.took.data.local.UserSettings
import com.dd.took.data.remote.calendar.CalendarApiClient
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.tookparser.LifeSchedule
import com.dd.took.notification.NightReviewScheduler
import com.dd.took.notification.NotificationHelper
import com.dd.took.notification.QuickCaptureRestoreReceiver
import com.dd.took.util.tr
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val lifeSchedule: LifeSchedule = LifeSchedule(),
    val isCalendarConnected: Boolean = false,
    val calendarAccountName: String? = null,
    val calendarMessage: String? = null,
    val aiStatus: AiStatus = AiStatus(),
    val showNightReviewTimePicker: Boolean = false,
    val showNagIntervalPicker: Boolean = false,
    val showWorkStartPicker: Boolean = false,
    val showWorkEndPicker: Boolean = false,
    val showCommuteInput: Boolean = false,
    val showLunchPicker: Boolean = false,
    val showDinnerPicker: Boolean = false,
    val showWakeUpPicker: Boolean = false,
    val showBedtimePicker: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val calendarApiClient: CalendarApiClient,
    private val analyticsLogger: AnalyticsLogger,
    private val scheduleInterpreter: FirebaseScheduleInterpreter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    init {
        viewModelScope.launch {
            scheduleInterpreter.status.collect { status ->
                _uiState.update { it.copy(aiStatus = status) }
            }
        }
        viewModelScope.launch {
            userPreferences.settings.collect { settings ->
                _uiState.update {
                    it.copy(
                        settings = settings,
                        isCalendarConnected = settings.isCalendarConnected,
                        calendarAccountName = settings.calendarAccountName,
                    )
                }
            }
        }
        viewModelScope.launch {
            userPreferences.lifeSchedule.collect { schedule ->
                _uiState.update { it.copy(lifeSchedule = schedule) }
            }
        }
    }

    private fun logLifePattern(field: String) {
        analyticsLogger.logEvent(
            AnalyticsEvents.SETTING_LIFE_PATTERN,
            mapOf(AnalyticsEvents.Param.FIELD to field),
        )
        analyticsLogger.setUserProperty(
            AnalyticsEvents.UserProperty.LIFE_PATTERN_SET, true.toString(),
        )
    }

    fun getCalendarSignInIntent(): Intent = calendarApiClient.getSignInIntent()

    fun onCalendarSignInResult(resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK) {
            _uiState.update { it.copy(calendarMessage = tr("캘린더 연결이 취소되었어요.", "Calendar connection was canceled.")) }
            return
        }

        val result = calendarApiClient.parseSignInResult(data)
        viewModelScope.launch {
            userPreferences.setCalendarConnected(
                connected = result.connected,
                accountName = result.accountName,
                accountSub = result.accountSub,
            )
            analyticsLogger.logEvent(
                AnalyticsEvents.SETTING_CALENDAR,
                mapOf(AnalyticsEvents.Param.CONNECTED to result.connected.toString()),
            )
            analyticsLogger.setUserProperty(
                AnalyticsEvents.UserProperty.CALENDAR_CONNECTED,
                result.connected.toString(),
            )
            _uiState.update {
                it.copy(
                    calendarMessage = if (result.connected) {
                        tr("캘린더가 연결되었어요.", "Calendar connected.")
                    } else {
                        result.errorMessage ?: tr("캘린더 연결에 실패했어요.", "Couldn't connect the calendar.")
                    },
                )
            }
        }
    }

    fun disconnectCalendar() {
        viewModelScope.launch {
            calendarApiClient.signOut()
            userPreferences.setCalendarConnected(false)
            analyticsLogger.logEvent(
                AnalyticsEvents.SETTING_CALENDAR,
                mapOf(AnalyticsEvents.Param.CONNECTED to false.toString()),
            )
            analyticsLogger.setUserProperty(
                AnalyticsEvents.UserProperty.CALENDAR_CONNECTED,
                false.toString(),
            )
        }
    }

    fun setNightReviewTime(hour: Int, minute: Int, context: Context) {
        viewModelScope.launch {
            userPreferences.setNightReviewTime(hour, minute)
            NightReviewScheduler.schedule(context, hour, minute)
            analyticsLogger.logEvent(
                AnalyticsEvents.SETTING_NIGHT_REVIEW,
                mapOf(
                    AnalyticsEvents.Param.HOUR to hour.toString(),
                    AnalyticsEvents.Param.MINUTE to minute.toString(),
                ),
            )
            analyticsLogger.setUserProperty(
                AnalyticsEvents.UserProperty.NIGHT_REVIEW_HOUR, hour.toString(),
            )
            _uiState.update { it.copy(showNightReviewTimePicker = false) }
        }
    }

    fun setNagInterval(minutes: Int) {
        viewModelScope.launch {
            userPreferences.setNagInterval(minutes)
            analyticsLogger.logEvent(
                AnalyticsEvents.SETTING_NAG_INTERVAL,
                mapOf(AnalyticsEvents.Param.MINUTES to minutes.toString()),
            )
            analyticsLogger.setUserProperty(
                AnalyticsEvents.UserProperty.NAG_INTERVAL_MIN, minutes.toString(),
            )
            _uiState.update { it.copy(showNagIntervalPicker = false) }
        }
    }

    fun setWorkStart(hour: Int, minute: Int) {
        viewModelScope.launch {
            val current = userPreferences.getLifeScheduleSync()
            userPreferences.setBasicSchedule(
                workStartHour = hour,
                workStartMinute = minute,
                workEndHour = current.workEndHour,
                workEndMinute = current.workEndMinute,
            )
            logLifePattern("work")
            _uiState.update { it.copy(showWorkStartPicker = false) }
        }
    }

    fun setWorkEnd(hour: Int, minute: Int) {
        viewModelScope.launch {
            val current = userPreferences.getLifeScheduleSync()
            userPreferences.setBasicSchedule(
                workStartHour = current.workStartHour,
                workStartMinute = current.workStartMinute,
                workEndHour = hour,
                workEndMinute = minute,
            )
            logLifePattern("work")
            _uiState.update { it.copy(showWorkEndPicker = false) }
        }
    }

    fun setCommuteMinutes(minutes: Int) {
        viewModelScope.launch {
            userPreferences.setCommuteMinutes(minutes)
            logLifePattern("commute")
            _uiState.update { it.copy(showCommuteInput = false) }
        }
    }

    fun setLunchTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            val current = userPreferences.getLifeScheduleSync()
            userPreferences.setMealTimes(
                lunchHour = hour,
                lunchMinute = minute,
                dinnerHour = current.dinnerHour,
                dinnerMinute = current.dinnerMinute,
            )
            logLifePattern("meal")
            _uiState.update { it.copy(showLunchPicker = false) }
        }
    }

    fun setDinnerTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            val current = userPreferences.getLifeScheduleSync()
            userPreferences.setMealTimes(
                lunchHour = current.lunchHour,
                lunchMinute = current.lunchMinute,
                dinnerHour = hour,
                dinnerMinute = minute,
            )
            logLifePattern("meal")
            _uiState.update { it.copy(showDinnerPicker = false) }
        }
    }

    fun setWakeUpTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            val current = userPreferences.getLifeScheduleSync()
            userPreferences.setSleepTimes(
                wakeUpHour = hour,
                wakeUpMinute = minute,
                bedtimeHour = current.bedtimeHour,
                bedtimeMinute = current.bedtimeMinute,
            )
            logLifePattern("sleep")
            _uiState.update { it.copy(showWakeUpPicker = false) }
        }
    }

    fun setBedtimeTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            val current = userPreferences.getLifeScheduleSync()
            userPreferences.setSleepTimes(
                wakeUpHour = current.wakeUpHour,
                wakeUpMinute = current.wakeUpMinute,
                bedtimeHour = hour,
                bedtimeMinute = minute,
            )
            logLifePattern("sleep")
            _uiState.update { it.copy(showBedtimePicker = false) }
        }
    }

    fun setQuickCaptureEnabled(enabled: Boolean, context: Context) {
        viewModelScope.launch {
            userPreferences.setQuickCaptureEnabled(enabled)
            if (enabled) {
                NotificationHelper.showQuickCaptureNotification(context)
            } else {
                NotificationHelper.cancelQuickCaptureNotification(context)
                QuickCaptureRestoreReceiver.cancelRestore(context)
            }
            analyticsLogger.logEvent(
                AnalyticsEvents.SETTING_QUICK_CAPTURE,
                mapOf(AnalyticsEvents.Param.ENABLED to enabled.toString()),
            )
            analyticsLogger.setUserProperty(
                AnalyticsEvents.UserProperty.QUICK_CAPTURE_ENABLED, enabled.toString(),
            )
        }
    }

    fun setCloudAiEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setCloudAiEnabled(enabled) }
    }

    fun setAnonymousLogCollection(enabled: Boolean) {
        viewModelScope.launch {
            userPreferences.setAnonymousLogCollection(enabled)
            analyticsLogger.logEvent(
                AnalyticsEvents.SETTING_LOG_COLLECTION,
                mapOf(AnalyticsEvents.Param.ENABLED to enabled.toString()),
            )
            analyticsLogger.setUserProperty(
                AnalyticsEvents.UserProperty.LOG_COLLECTION_ENABLED, enabled.toString(),
            )
        }
    }

    fun onPermissionResult(type: String, granted: Boolean) {
        analyticsLogger.logEvent(
            AnalyticsEvents.PERMISSION_RESULT,
            mapOf(
                AnalyticsEvents.Param.TYPE to type,
                AnalyticsEvents.Param.GRANTED to granted.toString(),
            ),
        )
    }

    fun onDonationSheetOpened() {
        analyticsLogger.logEvent(AnalyticsEvents.DONATION_SHEET_OPENED)
    }

    fun onDonationClicked(method: String) {
        analyticsLogger.logEvent(
            AnalyticsEvents.DONATION_CLICKED,
            mapOf(AnalyticsEvents.Param.METHOD to method),
        )
    }

    fun showNightReviewPicker() = _uiState.update { it.copy(showNightReviewTimePicker = true) }
    fun hideNightReviewPicker() = _uiState.update { it.copy(showNightReviewTimePicker = false) }
    fun showNagIntervalPicker() = _uiState.update { it.copy(showNagIntervalPicker = true) }
    fun hideNagIntervalPicker() = _uiState.update { it.copy(showNagIntervalPicker = false) }
    fun showWorkStartPicker() = _uiState.update { it.copy(showWorkStartPicker = true) }
    fun hideWorkStartPicker() = _uiState.update { it.copy(showWorkStartPicker = false) }
    fun showWorkEndPicker() = _uiState.update { it.copy(showWorkEndPicker = true) }
    fun hideWorkEndPicker() = _uiState.update { it.copy(showWorkEndPicker = false) }
    fun showCommuteInput() = _uiState.update { it.copy(showCommuteInput = true) }
    fun hideCommuteInput() = _uiState.update { it.copy(showCommuteInput = false) }
    fun showLunchPicker() = _uiState.update { it.copy(showLunchPicker = true) }
    fun hideLunchPicker() = _uiState.update { it.copy(showLunchPicker = false) }
    fun showDinnerPicker() = _uiState.update { it.copy(showDinnerPicker = true) }
    fun hideDinnerPicker() = _uiState.update { it.copy(showDinnerPicker = false) }
    fun showWakeUpPicker() = _uiState.update { it.copy(showWakeUpPicker = true) }
    fun hideWakeUpPicker() = _uiState.update { it.copy(showWakeUpPicker = false) }
    fun showBedtimePicker() = _uiState.update { it.copy(showBedtimePicker = true) }
    fun hideBedtimePicker() = _uiState.update { it.copy(showBedtimePicker = false) }
}
