package com.dd.took.presentation.navigation

sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Capture : Screen("capture")
    data object Buffer : Screen("buffer")
    data object Schedule : Screen("schedule")
    data object Settings : Screen("settings")
    data object Help : Screen("help")
}
