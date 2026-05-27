package com.dd.took.presentation.onboarding

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd.took.data.local.UserPreferences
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
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState

    private val _navigateToHome = MutableSharedFlow<Unit>()
    val navigateToHome: SharedFlow<Unit> = _navigateToHome.asSharedFlow()

    fun goToPage2() {
        _uiState.update { it.copy(currentPage = 1) }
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
            _navigateToHome.emit(Unit)
        }
    }
}