package com.dd.took.presentation.onboarding

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd.took.data.local.UserPreferences
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.notification.NotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val analyticsLogger: AnalyticsLogger,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState

    private val _navigateToHome = MutableSharedFlow<Unit>()
    val navigateToHome: SharedFlow<Unit> = _navigateToHome.asSharedFlow()

    init {
        analyticsLogger.logEvent(AnalyticsEvents.ONBOARDING_START)
    }

    fun toggleAnalyticsConsent() {
        _uiState.update { it.copy(analyticsConsentChecked = !it.analyticsConsentChecked) }
    }

    fun toggleLogConsent() {
        _uiState.update { it.copy(logConsentChecked = !it.logConsentChecked) }
    }

    /** 동의 페이지(0) → 가치 소개 페이지(1). 필수 동의가 체크된 경우에만 호출된다. */
    fun proceedFromConsent() {
        val logOptIn = _uiState.value.logConsentChecked
        viewModelScope.launch {
            userPreferences.setAnalyticsEnabled(true)
            userPreferences.setAnonymousLogCollection(logOptIn)
            analyticsLogger.setCollectionEnabled(true)
            analyticsLogger.logEvent(
                AnalyticsEvents.ONBOARDING_CONSENT,
                mapOf(AnalyticsEvents.Param.LOG_OPT_IN to logOptIn.toString()),
            )
        }
        _uiState.update { it.copy(currentPage = 1) }
    }

    /** 가치 소개 페이지(1) → 알림 권한 페이지(2). */
    fun goToNotificationPage() {
        _uiState.update { it.copy(currentPage = 2) }
    }

    fun skip() {
        completeOnboarding(notificationGranted = false)
    }

    fun completeOnboarding(notificationGranted: Boolean) {
        viewModelScope.launch {
            userPreferences.setOnboardingCompleted(true)
            if (notificationGranted) {
                userPreferences.setQuickCaptureEnabled(true)
                NotificationHelper.showQuickCaptureNotification(context)
            }
            analyticsLogger.logEvent(
                AnalyticsEvents.PERMISSION_RESULT,
                mapOf(
                    AnalyticsEvents.Param.TYPE to AnalyticsEvents.PermissionType.NOTIFICATION,
                    AnalyticsEvents.Param.GRANTED to notificationGranted.toString(),
                ),
            )
            analyticsLogger.logEvent(AnalyticsEvents.ONBOARDING_COMPLETE)
            _navigateToHome.emit(Unit)
        }
    }
}
