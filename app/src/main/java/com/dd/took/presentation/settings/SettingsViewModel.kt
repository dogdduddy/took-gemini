package com.dd.took.presentation.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.BillingClient
import com.dd.took.BuildConfig
import com.dd.took.data.local.UserPreferences
import com.dd.took.data.local.UserSettings
import com.dd.took.data.remote.calendar.CalendarApiClient
import com.dd.tookparser.LifeSchedule
import com.dd.took.domain.repository.PremiumEntitlementRepository
import com.dd.took.notification.NightReviewScheduler
import com.dd.took.notification.NotificationHelper
import com.dd.took.notification.QuickCaptureRestoreReceiver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val lifeSchedule: LifeSchedule = LifeSchedule(),
    val isPremium: Boolean = BuildConfig.PREMIUM_DEBUG_UNLOCK,
    val isDebugPremiumUnlock: Boolean = BuildConfig.PREMIUM_DEBUG_UNLOCK,
    val isPurchaseInProgress: Boolean = false,
    val premiumMessage: String? = null,
    val isCalendarConnected: Boolean = false,
    val calendarAccountName: String? = null,
    val calendarMessage: String? = null,
    val showNightReviewTimePicker: Boolean = false,
    val showNagIntervalPicker: Boolean = false,
    val showWorkStartPicker: Boolean = false,
    val showWorkEndPicker: Boolean = false,
    val showCommuteInput: Boolean = false,
    val showLunchPicker: Boolean = false,
    val showDinnerPicker: Boolean = false,
    val showWakeUpPicker: Boolean = false,
    val showBedtimePicker: Boolean = false,
    val showPremiumDialog: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val calendarApiClient: CalendarApiClient,
    private val premiumEntitlementRepository: PremiumEntitlementRepository,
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
        viewModelScope.launch {
            userPreferences.lifeSchedule.collect { schedule ->
                _uiState.update { it.copy(lifeSchedule = schedule) }
            }
        }
        viewModelScope.launch {
            premiumEntitlementRepository.isPremium.collect { premium ->
                _uiState.update { it.copy(isPremium = premium) }
            }
        }
        viewModelScope.launch {
            runCatching { premiumEntitlementRepository.refreshPurchases() }
        }
    }

    fun getCalendarSignInIntent(): Intent = calendarApiClient.getSignInIntent()

    fun onCalendarSignInResult(resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK) {
            _uiState.update { it.copy(calendarMessage = "캘린더 연결이 취소되었어요.") }
            return
        }

        val result = calendarApiClient.parseSignInResult(data)
        viewModelScope.launch {
            userPreferences.setCalendarConnected(
                connected = result.connected,
                accountName = result.accountName,
                accountSub = result.accountSub,
            )
            _uiState.update {
                it.copy(
                    calendarMessage = if (result.connected) {
                        "캘린더가 연결되었어요."
                    } else {
                        result.errorMessage ?: "캘린더 연결에 실패했어요."
                    },
                )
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
            NightReviewScheduler.schedule(context, hour, minute)
            _uiState.update { it.copy(showNightReviewTimePicker = false) }
        }
    }

    fun setNagInterval(minutes: Int) {
        viewModelScope.launch {
            userPreferences.setNagInterval(minutes)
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
            _uiState.update { it.copy(showWorkEndPicker = false) }
        }
    }

    fun setCommuteMinutes(minutes: Int) {
        viewModelScope.launch {
            userPreferences.setCommuteMinutes(minutes)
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
        }
    }

    fun setAnonymousLogCollection(enabled: Boolean) {
        viewModelScope.launch {
            userPreferences.setAnonymousLogCollection(enabled)
        }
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
    fun showPremiumDialog() = _uiState.update { it.copy(showPremiumDialog = true) }
    fun hidePremiumDialog() = _uiState.update { it.copy(showPremiumDialog = false, premiumMessage = null) }

    fun launchPremiumPurchase(activity: Activity) {
        if (BuildConfig.PREMIUM_DEBUG_UNLOCK) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPurchaseInProgress = true, premiumMessage = null) }
            val result = runCatching {
                premiumEntitlementRepository.launchPurchase(activity)
            }.getOrElse {
                _uiState.update {
                    it.copy(
                        isPurchaseInProgress = false,
                        premiumMessage = "결제 서비스를 사용할 수 없어요. 잠시 후 다시 시도해 주세요.",
                    )
                }
                return@launch
            }
            val message = when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> "Google Play 결제 화면에서 구독을 완료해 주세요."
                BillingClient.BillingResponseCode.USER_CANCELED -> "구독이 취소되었어요."
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> "이미 프리미엄 권한이 활성화되어 있어요."
                BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> "프리미엄 상품을 찾을 수 없어요. Play Console 설정을 확인해 주세요."
                BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> "이 기기에서는 Google Play 결제를 사용할 수 없어요."
                else -> "구독을 시작하지 못했어요. (${result.responseCode})"
            }
            _uiState.update {
                it.copy(
                    isPurchaseInProgress = false,
                    premiumMessage = message,
                    showPremiumDialog = result.responseCode != BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED,
                )
            }
        }
    }
}
