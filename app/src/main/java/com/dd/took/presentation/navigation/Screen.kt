package com.dd.took.presentation.navigation

sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Capture : Screen("capture")
    data object Buffer : Screen("buffer")
    data object Settings : Screen("settings")
    data object PlusPaywall : Screen("plus_paywall")
    data object PlusCelebration : Screen("plus_celebration")
    data object Help : Screen("help")
}
