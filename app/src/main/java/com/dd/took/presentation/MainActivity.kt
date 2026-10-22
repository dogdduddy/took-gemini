package com.dd.took.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dd.took.data.analytics.syncUserProperties
import com.dd.took.data.local.UserPreferences
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.repository.PremiumEntitlementRepository
import com.dd.took.domain.repository.TaskRepository
import com.dd.took.domain.usecase.LogEventUseCase
import com.dd.took.notification.NotificationHelper
import com.dd.took.presentation.common.BottomNavBar
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.presentation.navigation.Screen
import com.dd.took.presentation.navigation.TookNavGraph
import com.dd.took.util.SessionTracker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var logEventUseCase: LogEventUseCase
    @Inject lateinit var sessionTracker: SessionTracker
    @Inject lateinit var premiumEntitlementRepository: PremiumEntitlementRepository
    @Inject lateinit var taskRepository: TaskRepository
    @Inject lateinit var userPreferences: UserPreferences
    @Inject lateinit var analyticsLogger: AnalyticsLogger

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var navController: NavController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        sessionTracker.startNewSession()
        scope.launch {
            logEventUseCase { ts, sid ->
                LogEvent.AppOpened(timestamp = ts, sessionId = sid)
            }
            runCatching { premiumEntitlementRepository.refreshPurchases() }
            // Analytics 수집 게이팅 + 사용자 속성 동기화 (+ 기존 사용자 마이그레이션)
            runCatching {
                userPreferences.migrateAnalyticsEnabledIfNeeded()
                val settings = userPreferences.settings.first()
                val schedule = userPreferences.lifeSchedule.first()
                analyticsLogger.setCollectionEnabled(settings.analyticsEnabled)
                analyticsLogger.syncUserProperties(settings, schedule)
            }
        }

        val onboardingCompleted = runBlocking { userPreferences.getOnboardingCompletedSync() }
        val startScreen = intent?.getStringExtra("start_screen")
        val startDestination = when {
            !onboardingCompleted -> Screen.Onboarding.route
            startScreen == "buffer" -> Screen.Buffer.route
            startScreen == "settings" -> Screen.Settings.route
            else -> Screen.Capture.route
        }

        setContent {
            TookTheme {
                val navController = rememberNavController().also { this.navController = it }
                val colors = LocalTookColors.current
                val bufferedTasks by taskRepository.getBufferedTasks().collectAsState(initial = emptyList())
                val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
                val showBottomBar = currentRoute !in listOf(
                    Screen.Onboarding.route,
                    Screen.Help.route,
                    Screen.Schedule.route,
                )

                // 앱이 새로 실행될 때(onCreate) 딥링크 처리
                // navController가 준비된 후 첫 컴포지션에서 실행된다
                LaunchedEffect(Unit) {
                    handleDeeplink(intent)
                }

                // 화면 전환마다 screen_view 기록 (Firebase 예약 이벤트)
                LaunchedEffect(currentRoute) {
                    currentRoute?.let { route ->
                        analyticsLogger.logEvent(
                            AnalyticsEvents.SCREEN_VIEW,
                            mapOf(AnalyticsEvents.Param.SCREEN_NAME to route),
                        )
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = colors.bg,
                    bottomBar = {
                        if (showBottomBar) {
                            BottomNavBar(
                                navController = navController,
                                bufferCount = bufferedTasks.size,
                            )
                        }
                    },
                ) { innerPadding ->
                    Surface(
                        modifier = Modifier
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .statusBarsPadding(),
                        color = colors.bg,
                    ) {
                        TookNavGraph(
                            navController = navController,
                            startDestination = startDestination,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleDeeplink(intent)
    }

    private fun handleDeeplink(intent: android.content.Intent?) {
        val action = intent?.getStringExtra("deeplink_action") ?: return
        val nav = navController ?: return
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        when (action) {
            "reschedule" -> {
                // 캡처 화면으로 이동: 다가오는 일정 목록에서 해당 태스크의 시간을 재설정할 수 있다
                nav.navigate(Screen.Capture.route) {
                    popUpTo(nav.graph.startDestinationId) { inclusive = false }
                    launchSingleTop = true
                }
                if (taskId != -1L) NotificationHelper.cancelNagNotification(this, taskId)
            }
            "view_task" -> {
                nav.navigate(Screen.Capture.route) {
                    launchSingleTop = true
                }
            }
        }
    }
}
