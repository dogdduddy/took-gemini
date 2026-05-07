package com.dd.took.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.dd.took.presentation.buffer.BufferListScreen
import com.dd.took.presentation.capture.CaptureScreen
import com.dd.took.presentation.settings.SettingsScreen

@Composable
fun TookNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Capture.route,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable(Screen.Capture.route) {
            CaptureScreen()
        }
        composable(Screen.Buffer.route) {
            BufferListScreen()
        }
        composable(Screen.Settings.route) {
            SettingsScreen()
        }
    }
}
