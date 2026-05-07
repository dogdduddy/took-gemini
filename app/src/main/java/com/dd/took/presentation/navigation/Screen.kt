package com.dd.took.presentation.navigation

sealed class Screen(val route: String) {
    data object Capture : Screen("capture")
    data object Buffer : Screen("buffer")
    data object Settings : Screen("settings")
}
