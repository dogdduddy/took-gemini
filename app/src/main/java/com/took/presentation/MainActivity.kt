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
import androidx.navigation.compose.rememberNavController
import com.took.domain.model.LogEvent
import com.took.domain.usecase.LogEventUseCase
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
                val navController = rememberNavController()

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
        // 딥링크 처리 (알림/위젯 탭)
    }
}
