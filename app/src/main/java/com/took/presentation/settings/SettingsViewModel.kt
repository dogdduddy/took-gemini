package com.took.presentation.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.took.data.local.UserPreferences
import com.took.data.local.UserSettings
import com.took.data.remote.calendar.CalendarApiClient
import com.took.notification.NightReviewWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val isCalendarConnected: Boolean = false,
    val calendarAccountName: String? = null,
    val showNightReviewTimePicker: Boolean = false,
    val showNagIntervalPicker: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val calendarApiClient: CalendarApiClient,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    init {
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
    }

    fun getCalendarSignInIntent(): Intent = calendarApiClient.getSignInIntent()

    fun onCalendarSignInResult(context: Context, resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK) {
            val account = calendarApiClient.getConnectedAccountName()
            viewModelScope.launch {
                userPreferences.setCalendarConnected(true, account)
            }
        }
    }

    fun disconnectCalendar() {
        viewModelScope.launch {
            calendarApiClient.signOut()
            userPreferences.setCalendarConnected(false)
        }
    }

    fun setNightReviewTime(hour: Int, minute: Int, context: Context) {
        viewModelScope.launch {
            userPreferences.setNightReviewTime(hour, minute)
            NightReviewWorker.schedule(context, hour, minute)
            _uiState.update { it.copy(showNightReviewTimePicker = false) }
        }
    }

    fun setNagInterval(minutes: Int) {
        viewModelScope.launch {
            userPreferences.setNagInterval(minutes)
            _uiState.update { it.copy(showNagIntervalPicker = false) }
        }
    }

    fun showNightReviewPicker() = _uiState.update { it.copy(showNightReviewTimePicker = true) }
    fun hideNightReviewPicker() = _uiState.update { it.copy(showNightReviewTimePicker = false) }
    fun showNagIntervalPicker() = _uiState.update { it.copy(showNagIntervalPicker = true) }
    fun hideNagIntervalPicker() = _uiState.update { it.copy(showNagIntervalPicker = false) }
}
