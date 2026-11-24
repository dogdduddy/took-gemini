package com.dd.took.presentation.settings

import com.dd.took.data.ai.OnDeviceModelProbe
import com.dd.took.BuildConfig
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.text.selection.SelectionContainer
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import com.dd.took.ai.AppCheckInstaller
import com.dd.took.domain.ai.AiStatus
import com.dd.took.domain.ai.OnDeviceState
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.graphics.Color
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.donation.DonationLinks
import com.dd.took.presentation.common.TimeScrollPicker
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.Links
import com.dd.took.util.tr

private val NAG_INTERVALS = listOf(1, 3, 5, 10, 15)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onNavigateToHelp: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val colors = LocalTookColors.current
    var showDonationSheet by remember { mutableStateOf(false) }

    val calendarSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.onCalendarSignInResult(result.resultCode, result.data)
    }

    var hasCalendarReadPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val calendarReadPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCalendarReadPermission = granted
        viewModel.onPermissionResult(AnalyticsEvents.PermissionType.CALENDAR, granted)
    }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    // 빠른 캡처 토글 ON 시 알림 권한이 없으면 권한 요청 → 허용 시 자동 ON
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted
        viewModel.onPermissionResult(AnalyticsEvents.PermissionType.NOTIFICATION, granted)
        if (granted) {
            viewModel.setQuickCaptureEnabled(true, context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(8.dp))

        SettingsSection(tr("알림", "Notifications")) {
            SettingsRow(
                label = tr("알림 권한", "Notification permission"),
                value = if (hasNotificationPermission) tr("허용됨", "Allowed") else tr("거부됨", "Denied"),
                last = true,
                onClick = if (!hasNotificationPermission) {
                    {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).also {
                                it.data = Uri.fromParts("package", context.packageName, null)
                                context.startActivity(it)
                            }
                        }
                    }
                } else null,
            )
        }

        SettingsSection(tr("빠른 일정 등록", "Quick capture")) {
            SettingsToggleRow(
                label = tr("알림에서 바로 입력", "Type in the notification"),
                description = if (!hasNotificationPermission) {
                    tr("알림 권한이 필요해요", "Notification permission is required")
                } else {
                    tr("상단바에서 바로 일정을 입력할 수 있어요", "Add tasks right from the status bar")
                },
                checked = uiState.settings.quickCaptureEnabled,
                last = true,
                onCheckedChange = { enabled ->
                    if (enabled && !hasNotificationPermission) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).also {
                                it.data = Uri.fromParts("package", context.packageName, null)
                                context.startActivity(it)
                            }
                        }
                    } else {
                        viewModel.setQuickCaptureEnabled(enabled, context)
                    }
                },
            )
        }

        SettingsSection(tr("'나중에' 알림", "'Later' reminder")) {
            SettingsRow(
                label = tr("알림 시각", "Reminder time"),
                value = "%02d:%02d".format(
                    uiState.settings.nightReviewHour,
                    uiState.settings.nightReviewMinute,
                ),
                last = true,
                onClick = viewModel::showNightReviewPicker,
            )
        }

        SettingsSection(tr("집요한 알림", "Persistent reminders")) {
            SettingsRow(
                label = tr("반복 간격", "Repeat interval"),
                value = tr("${uiState.settings.nagIntervalMinutes}분", "${uiState.settings.nagIntervalMinutes} min"),
                last = true,
                onClick = viewModel::showNagIntervalPicker,
            )
        }

        SettingsSection(tr("생활 패턴", "Daily routine")) {
            SettingsRow(
                label = tr("출근 시각", "Work start"),
                value = "%02d:%02d".format(
                    uiState.lifeSchedule.workStartHour,
                    uiState.lifeSchedule.workStartMinute,
                ),
                onClick = viewModel::showWorkStartPicker,
            )
            SettingsRow(
                label = tr("퇴근 시각", "Work end"),
                value = "%02d:%02d".format(
                    uiState.lifeSchedule.workEndHour,
                    uiState.lifeSchedule.workEndMinute,
                ),
                onClick = viewModel::showWorkEndPicker,
            )
            SettingsRow(
                label = tr("통근 시간", "Commute"),
                value = uiState.lifeSchedule.commuteMinutes.takeIf { it > 0 }?.let { tr("${it}분", "${it} min") } ?: tr("미설정", "Not set"),
                onClick = viewModel::showCommuteInput,
            )
            SettingsRow(
                label = tr("점심 시각", "Lunch"),
                value = "%02d:%02d".format(uiState.lifeSchedule.lunchHour, uiState.lifeSchedule.lunchMinute),
                onClick = viewModel::showLunchPicker,
            )
            SettingsRow(
                label = tr("저녁 시각", "Dinner"),
                value = "%02d:%02d".format(uiState.lifeSchedule.dinnerHour, uiState.lifeSchedule.dinnerMinute),
                onClick = viewModel::showDinnerPicker,
            )
            SettingsRow(
                label = tr("기상 시각", "Wake-up"),
                value = "%02d:%02d".format(uiState.lifeSchedule.wakeUpHour, uiState.lifeSchedule.wakeUpMinute),
                onClick = viewModel::showWakeUpPicker,
            )
            SettingsRow(
                label = tr("취침 시각", "Bedtime"),
                value = "%02d:%02d".format(uiState.lifeSchedule.bedtimeHour, uiState.lifeSchedule.bedtimeMinute),
                last = true,
                onClick = viewModel::showBedtimePicker,
            )
        }

        SettingsSection(tr("캘린더", "Calendar")) {
            SettingsRow(
                label = tr("Google 캘린더 연동", "Connect Google Calendar"),
                value = if (uiState.isCalendarConnected) tr("연결됨", "Connected") else tr("연결 안 됨", "Not connected"),
                last = true,
                onClick = {
                    if (hasCalendarReadPermission) {
                        if (uiState.isCalendarConnected) {
                            viewModel.disconnectCalendar()
                        } else {
                            calendarSignInLauncher.launch(viewModel.getCalendarSignInIntent())
                        }
                    } else {
                        calendarReadPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    }
                },
            )
        }

        SettingsSection(tr("AI 해석", "AI interpretation")) {
            SettingsRow(
                label = tr("기기 안의 AI", "On-device AI"),
                value = onDeviceAiLabel(uiState.aiStatus),
            )
// 디버그 빌드: 온디바이스 모델 범주별 상태와 오류를 그대로 보여 준다
            if (BuildConfig.DEBUG) {
                var diagnosis by remember { mutableStateOf<String?>(null) }
                val diagnosisScope = rememberCoroutineScope()
                SettingsRow(
                    label = tr("온디바이스 진단", "On-device diagnostics"),
                    value = tr("눌러서 확인", "Tap to check"),
                    onClick = {
                        diagnosis = tr("확인 중…", "Checking…")
                        diagnosisScope.launch {
                            diagnosis = OnDeviceModelProbe.probe().joinToString("\n\n") {
                                "${it.option}\nstatus: ${it.status}\nmodel: ${it.modelName ?: "-"}"
                            } + "\n\n${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
                        }
                    },
                )
                diagnosis?.let { text ->
                    AlertDialog(
                        onDismissRequest = { diagnosis = null },
                        title = { Text(tr("온디바이스 진단", "On-device diagnostics")) },
                        text = { SelectionContainer { Text(text, style = MaterialTheme.typography.bodySmall) } },
                        confirmButton = {
                            TextButton(onClick = { diagnosis = null }) { Text(tr("닫기", "Close")) }
                        },
                    )
                }
            }
            // 디버그 빌드: App Check 디버그 토큰을 눌러서 복사 (Firebase 콘솔에 등록해야 클라우드 호출이 통과한다)
            val debugToken = remember { AppCheckInstaller.debugToken(context) }
            if (debugToken != null) {
                SettingsRow(
                    label = tr("App Check 디버그 토큰", "App Check debug token"),
                    value = tr("눌러서 복사", "Tap to copy"),
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("App Check debug token", debugToken))
                        Toast.makeText(context, tr("복사했어요", "Copied"), Toast.LENGTH_SHORT).show()
                    },
                )
            }
                        SettingsToggleRow(
                label = tr("클라우드 AI 사용", "Use cloud AI"),
                description = tr(
                    "기기 안의 AI(Gemini Nano)를 쓸 수 없거나 그 답이 확인을 통과하지 못했을 때 입력한 문장을 Google의 Gemini로 보내 해석합니다. " +
                        "밤마다 '나중에' 정리 제안을 준비할 때는 그 일정들의 제목과 비슷한 과거 일정 몇 개도 보냅니다. " +
                        "캘린더 일정과 생활 패턴은 보내지 않고 기기 안에서만 계산합니다. " +
                        "끄면 기기 안의 AI와 기본 파서만 씁니다.",
                    "When on-device AI (Gemini Nano) is unavailable, or its answer fails the on-device check, the sentence you type is sent to Google's Gemini for interpretation. " +
                        "When preparing the nightly suggestions for Later, the titles of those tasks and a few similar past tasks are sent too. " +
                        "Your calendar and daily routine are never sent and are computed only on your device. " +
                        "When off, only on-device AI and the basic parser are used.",
                ),
                checked = uiState.settings.cloudAiEnabled,
                last = true,
                onCheckedChange = viewModel::setCloudAiEnabled,
            )
        }

        SettingsSection(tr("사용 패턴 수집", "Usage data")) {
            SettingsToggleRow(
                label = tr("익명 데이터 수집", "Anonymous data collection"),
                description = tr(
                    "입력하신 일정 문장을 익명으로 수집해서 파서 개선에 사용합니다. " +
                        "전화번호, 이메일, 카드번호, 주민번호는 자동으로 가려지지만 " +
                        "이름·장소 등 그 밖의 내용은 그대로 수집됩니다. " +
                        "계정·기기 정보와 연결하지 않으며 3개월 뒤 삭제합니다.",
                    "The task sentences you type are collected anonymously and used to improve the parser. " +
                        "Phone numbers, emails, card numbers and resident registration numbers are masked automatically, " +
                        "but anything else, such as names and places, is collected as is. " +
                        "Nothing is linked to your account or device, and the data is deleted after 3 months.",
                ),
                checked = uiState.settings.anonymousLogCollectionEnabled,
                last = true,
                onCheckedChange = { enabled ->
                    viewModel.setAnonymousLogCollection(enabled)
                },
            )
        }

        SettingsSection(tr("지원", "Support")) {
            SettingsRow(
                label = tr("자주 묻는 질문", "FAQ"),
                value = "",
                onClick = onNavigateToHelp,
            )
            SettingsRow(
                label = tr("개인정보 처리방침", "Privacy policy"),
                value = "",
                onClick = { openExternalLink(context, Links.PRIVACY_POLICY) },
            )
            SettingsRow(
                label = tr("☕ 개발자에게 커피 한 잔", "☕ Buy the developer a coffee"),
                value = "",
                last = true,
                onClick = {
                    viewModel.onDonationSheetOpened()
                    showDonationSheet = true
                },
            )
        }

        Spacer(Modifier.height(32.dp))
    }

    if (showDonationSheet) {
        DonationBottomSheet(
            onDismiss = { showDonationSheet = false },
            onDonate = viewModel::onDonationClicked,
        )
    }

    // 나이트 리뷰 시간 선택
    if (uiState.showNightReviewTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = uiState.settings.nightReviewHour,
            initialMinute = uiState.settings.nightReviewMinute,
        )
        AlertDialog(
            onDismissRequest = viewModel::hideNightReviewPicker,
            title = { Text(tr("'나중에' 알림 시각'", "'Later' reminder time")) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setNightReviewTime(timeState.hour, timeState.minute, context)
                }) { Text(tr("확인", "OK")) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::hideNightReviewPicker) { Text(tr("취소", "Cancel")) }
            },
        )
    }

    // 집요한 알림 간격 선택
    if (uiState.showNagIntervalPicker) {
        AlertDialog(
            onDismissRequest = viewModel::hideNagIntervalPicker,
            title = { Text(tr("반복 간격", "Repeat interval")) },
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
                            Text(tr("${min}분", "${min} min"))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::hideNagIntervalPicker) { Text(tr("닫기", "Close")) }
            },
        )
    }

    // 출근 시각 선택
    if (uiState.showWorkStartPicker) {
        TimePickerBottomSheet(
            title = tr("출근 시각", "Work start"),
            initialHour = uiState.lifeSchedule.workStartHour,
            initialMinute = uiState.lifeSchedule.workStartMinute,
            onDismiss = viewModel::hideWorkStartPicker,
            onConfirm = { h, m -> viewModel.setWorkStart(h, m) },
        )
    }

    // 퇴근 시각 선택
    if (uiState.showWorkEndPicker) {
        TimePickerBottomSheet(
            title = tr("퇴근 시각", "Work end"),
            initialHour = uiState.lifeSchedule.workEndHour,
            initialMinute = uiState.lifeSchedule.workEndMinute,
            onDismiss = viewModel::hideWorkEndPicker,
            onConfirm = { h, m -> viewModel.setWorkEnd(h, m) },
        )
    }

    // 통근 시간 입력
    if (uiState.showCommuteInput) {
        CommuteMinutesBottomSheet(
            initialMinutes = uiState.lifeSchedule.commuteMinutes,
            onDismiss = viewModel::hideCommuteInput,
            onConfirm = { viewModel.setCommuteMinutes(it) },
        )
    }

    // 점심 시간 선택
    if (uiState.showLunchPicker) {
        TimePickerBottomSheet(
            title = tr("점심 시간", "Lunch time"),
            initialHour = uiState.lifeSchedule.lunchHour,
            initialMinute = uiState.lifeSchedule.lunchMinute,
            onDismiss = viewModel::hideLunchPicker,
            onConfirm = { h, m -> viewModel.setLunchTime(h, m) },
        )
    }

    // 저녁 식사 선택
    if (uiState.showDinnerPicker) {
        TimePickerBottomSheet(
            title = tr("저녁 식사", "Dinner time"),
            initialHour = uiState.lifeSchedule.dinnerHour,
            initialMinute = uiState.lifeSchedule.dinnerMinute,
            onDismiss = viewModel::hideDinnerPicker,
            onConfirm = { h, m -> viewModel.setDinnerTime(h, m) },
        )
    }

    // 기상 시각 선택
    if (uiState.showWakeUpPicker) {
        TimePickerBottomSheet(
            title = tr("기상 시각", "Wake-up"),
            initialHour = uiState.lifeSchedule.wakeUpHour,
            initialMinute = uiState.lifeSchedule.wakeUpMinute,
            onDismiss = viewModel::hideWakeUpPicker,
            onConfirm = { h, m -> viewModel.setWakeUpTime(h, m) },
        )
    }

    // 취침 시각 선택
    if (uiState.showBedtimePicker) {
        TimePickerBottomSheet(
            title = tr("취침 시각", "Bedtime"),
            initialHour = uiState.lifeSchedule.bedtimeHour,
            initialMinute = uiState.lifeSchedule.bedtimeMinute,
            onDismiss = viewModel::hideBedtimePicker,
            onConfirm = { h, m -> viewModel.setBedtimeTime(h, m) },
        )
    }

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerBottomSheet(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    var selectedHour by remember { mutableIntStateOf(initialHour) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            TimeScrollPicker(
                initialHour = selectedHour,
                initialMinute = selectedMinute,
                onTimeSelected = { h, m ->
                    selectedHour = h
                    selectedMinute = m
                },
                minuteInterval = 1,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onConfirm(selectedHour, selectedMinute) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(tr("확인", "OK"))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommuteMinutesBottomSheet(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var minutes by remember { mutableIntStateOf(initialMinutes) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = tr("통근 시간", "Commute"),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            CommuteMinutesInput(
                currentMinutes = minutes,
                onMinutesChange = { minutes = it },
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onConfirm(minutes) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(tr("확인", "OK"))
            }
        }
    }
}

@Composable
private fun CommuteMinutesInput(
    currentMinutes: Int,
    onMinutesChange: (Int) -> Unit,
) {
    var text by remember {
        mutableStateOf(if (currentMinutes > 0) currentMinutes.toString() else "")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(tr("통근 시간", "Commute"), modifier = Modifier.weight(1f))
        OutlinedTextField(
            value = text,
            onValueChange = { newValue ->
                val filtered = newValue.filter { it.isDigit() }.take(3)
                text = filtered
                onMinutesChange(filtered.toIntOrNull() ?: 0)
            },
            modifier = Modifier.width(96.dp),
            placeholder = { Text(tr("분", "min")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            suffix = { Text(tr("분", "min")) },
        )
    }
}

@Composable
private fun PremiumListItem(
    title: String,
    supportingText: String,
    isPremium: Boolean,
    onPremiumTap: () -> Unit,
    onLockedTap: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(if (isPremium) title else "🔒 $title") },
        supportingContent = { Text(supportingText) },
        modifier = Modifier.clickable { if (isPremium) onPremiumTap() else onLockedTap() },
    )
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalTookColors.current
    Column(modifier = Modifier.padding(bottom = 20.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textMuted,
            modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
        )
        Surface(
            color = colors.bgCard,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsRow(
    label: String,
    value: String,
    premium: Boolean = false,
    last: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalTookColors.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = onClick != null) { onClick?.invoke() }
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text,
                )
                if (premium) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = tr("프리미엄", "Premium"),
                        tint = colors.textMuted,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val amber = Color(0xFFD97706)
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (premium) amber else colors.textSec,
                    fontWeight = if (premium) FontWeight.SemiBold else FontWeight.Normal,
                )
                if (onClick != null) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        if (!last) {
            HorizontalDivider(color = colors.border)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    last: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalTookColors.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    uncheckedThumbColor = colors.textMuted,
                    uncheckedTrackColor = colors.bgMuted,
                    uncheckedBorderColor = colors.border,
                ),
            )
        }
        if (!last) {
            HorizontalDivider(color = colors.border)
        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DonationBottomSheet(
    onDismiss: () -> Unit,
    onDonate: (method: String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalTookColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = tr("개발자에게 커피 한 잔 ☕", "Buy the developer a coffee ☕"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tr("후원은 순수한 응원이에요. 다만 개발자의 원동력이 됩니다!", "Donations are purely a show of support. They do keep the developer going!"),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
            Spacer(Modifier.height(8.dp))
            DonationOptionRow(
                label = tr("토스로 보내기", "Send with Toss"),
                onClick = {
                    onDonate(AnalyticsEvents.DonationMethod.TOSS)
                    openExternalLink(context, DonationLinks.TOSS)
                    onDismiss()
                },
            )
            DonationOptionRow(
                label = tr("카카오페이로 보내기", "Send with KakaoPay"),
                onClick = {
                    onDonate(AnalyticsEvents.DonationMethod.KAKAO_PAY)
                    openExternalLink(context, DonationLinks.KAKAO_PAY)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun DonationOptionRow(label: String, onClick: () -> Unit) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgMuted,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }
}

private fun openExternalLink(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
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

/** 설정에 보여 줄 온디바이스 모델 상태 */
internal fun onDeviceAiLabel(status: AiStatus): String = when (status.onDeviceState) {
    OnDeviceState.CHECKING -> tr("확인 중", "Checking")
    OnDeviceState.AVAILABLE -> status.onDeviceModel ?: tr("사용 중", "In use")
    OnDeviceState.DOWNLOADING -> tr("모델 받는 중", "Downloading model")
    OnDeviceState.UNAVAILABLE -> tr("이 기기는 지원하지 않음", "Not supported on this device")
}
