package com.dd.took.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.dd.took.presentation.buffer.BufferListScreen
import com.dd.took.presentation.capture.CaptureScreen
import com.dd.took.presentation.help.HelpScreen
import com.dd.took.presentation.onboarding.OnboardingScreen
import com.dd.took.presentation.plus.PlusCelebrationScreen
import com.dd.took.presentation.plus.PlusPaywallScreen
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
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onComplete = {
                    navController.navigate(Screen.Capture.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                },
            )
        }
        composable(Screen.Capture.route) {
            CaptureScreen(
                onNavigateToPaywall = { navController.navigate(Screen.PlusPaywall.route) },
            )
        }
        composable(Screen.Buffer.route) {
            BufferListScreen()
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateToPaywall = { navController.navigate(Screen.PlusPaywall.route) },
                onNavigateToHelp = { navController.navigate(Screen.Help.route) }
            )
        }
        composable(Screen.Help.route) {
            HelpScreen(onNavigateUp = { navController.navigateUp() })
        }
        composable(Screen.PlusPaywall.route) {
            PlusPaywallScreen(
                onBack = { navController.popBackStack() },
                onPurchaseSuccess = {
                    navController.navigate(Screen.PlusCelebration.route) {
                        popUpTo(Screen.PlusPaywall.route) { inclusive = true }
                    }
                },
            )
        }
        composable(Screen.PlusCelebration.route) {
            PlusCelebrationScreen(
                onFinish = {
                    navController.navigate(Screen.Capture.route) {
                        popUpTo(Screen.PlusCelebration.route) { inclusive = true }
                    }
                },
            )
        }
    }
}
