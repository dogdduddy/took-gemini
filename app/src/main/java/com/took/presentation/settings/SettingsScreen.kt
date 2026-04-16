package com.took.presentation.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.took.presentation.common.theme.TookTheme

private val NAG_INTERVALS = listOf(1, 3, 5, 10, 15)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val calendarSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.onCalendarSignInResult(context, result.resultCode, result.data)
    }

    val hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(16.dp))

        // 알림 권한
        SectionHeader("알림")
        ListItem(
            headlineContent = { Text("알림 권한") },
            supportingContent = {
                Text(
                    if (hasNotificationPermission) "허용됨"
                    else "거부됨 — 탭하여 설정 열기",
                    color = if (hasNotificationPermission)
                        MaterialTheme.colorScheme.secondary
                    else
                        MaterialTheme.colorScheme.error,
                )
            },
            modifier = if (!hasNotificationPermission) Modifier.clickable {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).also {
                    it.data = Uri.fromParts("package", context.packageName, null)
                    context.startActivity(it)
                }
            } else Modifier,
        )

        Divider()

        // 나이트 리뷰
        SectionHeader("나이트 리뷰")
        ListItem(
            headlineContent = { Text("리뷰 시각") },
            supportingContent = {
                val h = uiState.settings.nightReviewHour
                val m = uiState.settings.nightReviewMinute
                Text("%02d:%02d".format(h, m))
            },
            modifier = Modifier.clickable { viewModel.showNightReviewPicker() },
        )

        Divider()

        // 집요한 알림 간격
        SectionHeader("집요한 알림")
        ListItem(
            headlineContent = { Text("반복 간격") },
            supportingContent = { Text("${uiState.settings.nagIntervalMinutes}분") },
            modifier = Modifier.clickable { viewModel.showNagIntervalPicker() },
        )

        Divider()

        // Google Calendar
        SectionHeader("Google 캘린더")
        ListItem(
            headlineContent = { Text("캘린더 연동") },
            supportingContent = {
                if (uiState.isCalendarConnected) {
                    Text("연결됨: ${uiState.calendarAccountName ?: ""}")
                } else {
                    Text("연결되지 않음")
                }
            },
            trailingContent = {
                if (uiState.isCalendarConnected) {
                    OutlinedButton(onClick = viewModel::disconnectCalendar) { Text("해제") }
                } else {
                    Button(
                        onClick = {
                            calendarSignInLauncher.launch(viewModel.getCalendarSignInIntent())
                        }
                    ) { Text("연결") }
                }
            },
        )

        Spacer(Modifier.height(32.dp))
    }

    // 나이트 리뷰 시간 선택
    if (uiState.showNightReviewTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = uiState.settings.nightReviewHour,
            initialMinute = uiState.settings.nightReviewMinute,
        )
        AlertDialog(
            onDismissRequest = viewModel::hideNightReviewPicker,
            title = { Text("나이트 리뷰 시각") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setNightReviewTime(timeState.hour, timeState.minute, context)
                }) { Text("확인") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::hideNightReviewPicker) { Text("취소") }
            },
        )
    }

    // 집요한 알림 간격 선택
    if (uiState.showNagIntervalPicker) {
        AlertDialog(
            onDismissRequest = viewModel::hideNagIntervalPicker,
            title = { Text("반복 간격") },
            text = {
                Column {
                    NAG_INTERVALS.forEach { min ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setNagInterval(min) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.settings.nagIntervalMinutes == min,
                                onClick = { viewModel.setNagInterval(min) },
                            )
                            Text("${min}분")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::hideNagIntervalPicker) { Text("닫기") }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    TookTheme {
        Surface {
            Column(Modifier.fillMaxSize()) {
                Text("설정 화면 Preview", Modifier.padding(16.dp))
            }
        }
    }
}
