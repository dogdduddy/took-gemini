package com.took.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.took.domain.model.LogEvent
import com.took.domain.usecase.LogEventUseCase
import com.took.notification.NotificationHelper
import com.took.presentation.common.BottomNavBar
import com.took.presentation.common.theme.TookTheme
import com.took.presentation.navigation.TookNavGraph
import com.took.presentation.navigation.Screen
import com.took.util.SessionTracker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var logEventUseCase: LogEventUseCase
    @Inject lateinit var sessionTracker: SessionTracker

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
        }

        // 딥링크에서 시작 화면 결정
        val startScreen = intent?.getStringExtra("start_screen")
        val startDestination = when (startScreen) {
            "buffer" -> Screen.Buffer.route
            "settings" -> Screen.Settings.route
            else -> Screen.Capture.route
        }

        setContent {
            TookTheme {
                val navController = rememberNavController().also { this.navController = it }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = { BottomNavBar(navController) },
                ) { innerPadding ->
                    Surface(modifier = Modifier.padding(innerPadding)) {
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

    private fun handleDeeplink(intent: android.content.Intent) {
        val action = intent.getStringExtra("deeplink_action") ?: return
        val nav = navController ?: return
        when (action) {
            "reschedule" -> {
                // 버퍼 화면으로 이동해 시간을 다시 설정
                nav.navigate(Screen.Buffer.route) {
                    launchSingleTop = true
                }
                // 알림 취소
                val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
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
