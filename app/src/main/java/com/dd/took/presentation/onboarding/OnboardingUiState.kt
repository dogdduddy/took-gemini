package com.dd.took.presentation.onboarding

data class OnboardingUiState(
    val currentPage: Int = 0,
    /** [필수] 익명 사용 통계(Firebase Analytics) 수집 동의. */
    val analyticsConsentChecked: Boolean = false,
    /** [선택] 입력 내용 익명 수집(Firestore 로그) 동의. */
    val logConsentChecked: Boolean = false,
)
