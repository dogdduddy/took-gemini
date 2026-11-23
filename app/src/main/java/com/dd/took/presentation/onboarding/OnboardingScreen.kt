package com.dd.took.presentation.onboarding

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.Links
import com.dd.took.util.tr

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel(),
    onComplete: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = LocalTookColors.current

    LaunchedEffect(Unit) {
        viewModel.navigateToHome.collect { onComplete() }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.bg,
    ) {
        AnimatedContent(
            targetState = uiState.currentPage,
            transitionSpec = {
                (slideInHorizontally { it } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it } + fadeOut())
            },
            label = "onboarding_page",
        ) { page ->
            when (page) {
                0 -> OnboardingConsentPage(
                    analyticsChecked = uiState.analyticsConsentChecked,
                    logChecked = uiState.logConsentChecked,
                    onToggleAnalytics = viewModel::toggleAnalyticsConsent,
                    onToggleLog = viewModel::toggleLogConsent,
                    onNext = viewModel::proceedFromConsent,
                )
                1 -> OnboardingValuePage(
                    onNext = viewModel::goToNotificationPage,
                    onSkip = viewModel::skip,
                )
                else -> OnboardingNotificationPage(
                    onComplete = { granted -> viewModel.completeOnboarding(notificationGranted = granted) },
                    onSkip = viewModel::skip,
                )
            }
        }
    }
}

@Composable
private fun OnboardingConsentPage(
    analyticsChecked: Boolean,
    logChecked: Boolean,
    onToggleAnalytics: () -> Unit,
    onToggleLog: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = LocalTookColors.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(48.dp))

        val headlineText = buildAnnotatedString {
            withStyle(SpanStyle(color = colors.text)) {
                append(tr("서비스 이용을 위해,\n", "To use the service,\n"))
            }
            withStyle(SpanStyle(color = colors.accent)) {
                append(tr("동의가 필요해요.", "we need your consent."))
            }
        }
        Text(
            text = headlineText,
            style = TextStyle(
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 36.sp,
            ),
        )


        Spacer(Modifier.weight(1f))

        Text(
            text = tr("개인정보처리방침 보기", "View privacy policy"),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
            ),
            color = colors.accent,
            modifier = Modifier
                .clickable { openLink(context, Links.PRIVACY_POLICY) }
                .padding(vertical = 4.dp),
        )

        Spacer(Modifier.height(20.dp))

        ConsentCheckRow(
            checked = analyticsChecked,
            onToggle = onToggleAnalytics,
            title = tr("[필수] 개인정보 처리방침 동의", "[Required] Agree to the privacy policy"),
            description = tr("화면 조회, 기능 사용 같은 앱 이용 통계를 수집해요. 입력한 내용은 포함되지 않아요.", "We collect app usage statistics such as screen views and feature use. What you type is not included."),
        )

        Spacer(Modifier.height(12.dp))

        ConsentCheckRow(
            checked = logChecked,
            onToggle = onToggleLog,
            title = tr("[선택] 일정 인식(파서) 품질 개선 동의", "[Optional] Help improve task recognition (parser)"),
            description = tr("입력한 문장을 익명으로 수집해 자동 등록 기능을 개선해요. 설정에서 언제든 끌 수 있어요.", "We collect the sentences you type anonymously to improve automatic scheduling. You can turn this off anytime in Settings."),
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = tr(
                "*선택 동의 시 전화번호·이메일·카드번호·주민번호는 자동으로 가려요. " +
                    "이름·장소처럼 문장에 적은 그 밖의 내용은 그대로 수집돼요.",
                "*If you opt in, phone numbers, emails, card numbers and resident registration numbers are masked automatically. " +
                    "Anything else you write, such as names and places, is collected as is.",
            ),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Normal
            ),
            color = colors.textSec,
        )

        Spacer(Modifier.weight(1f))

        PageIndicator(pageCount = 3, currentPage = 0)

        Spacer(Modifier.height(16.dp))

        OnboardingPrimaryButton(
            label = tr("동의하고 시작하기", "Agree and start"),
            onClick = onNext,
            enabled = analyticsChecked,
        )

        Spacer(Modifier.height(44.dp))
    }
}

@Composable
private fun ConsentCheckRow(
    checked: Boolean,
    onToggle: () -> Unit,
    title: String,
    description: String,
) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgMuted,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.accent,
                    uncheckedColor = colors.textMuted,
                    checkmarkColor = colors.white,
                ),
            )
            Column(modifier = Modifier.padding(top = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.text,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = colors.textSec,
                )
            }
        }
    }
}

private fun openLink(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}

@Composable
private fun OnboardingValuePage(
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = LocalTookColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(48.dp))

        val headlineText = buildAnnotatedString {
            withStyle(SpanStyle(color = colors.text)) {
                append(tr("머릿속에 떠오른 일정,\n", "Whatever comes to mind,\n"))
            }
            withStyle(SpanStyle(color = colors.accent)) {
                append(tr("톡 던지면 끝.", "toss it in and you're done."))
            }
        }
        Text(
            text = headlineText,
            style = TextStyle(
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 36.sp,
            ),
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = tr("한 줄 입력하면 앱이 알아서 시간을 찾아 일정에 등록 해요.", "Type one line and the app finds the time and adds it to your schedule."),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
            color = colors.textSec,
        )

        Spacer(Modifier.height(28.dp))

        ExampleCard(
            rows = listOf(
                tr("내일 3시 치과", "dentist tomorrow 3pm") to tr("내일 15:00", "Tomorrow 15:00"),
                tr("퇴근하고 마트", "groceries after work") to tr("오늘 19:00", "Today 19:00"),
                tr("뚜띠 간식", "treats for Tutti") to tr("\"다음에\"에 저장", "Saved to \"Later\""),
            ),
        )

        Spacer(Modifier.weight(1f))

        PageIndicator(pageCount = 3, currentPage = 1)

        Spacer(Modifier.height(16.dp))

        OnboardingPrimaryButton(label = tr("다음", "Next"), onClick = onNext)

        OnboardingGhostButton(label = tr("건너뛰기", "Skip"), onClick = onSkip)

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun OnboardingNotificationPage(
    onComplete: (granted: Boolean) -> Unit,
    onSkip: () -> Unit,
) {
    val colors = LocalTookColors.current
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        val actualGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        onComplete(actualGranted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(32.dp))

        NotificationPreviewCard()

        Spacer(Modifier.height(28.dp))

        val headlineText = buildAnnotatedString {
            withStyle(SpanStyle(color = colors.text)) {
                append(tr("앱 안 열고\n", "Without opening the app,\n"))
            }
            withStyle(SpanStyle(color = colors.accent)) {
                append(tr("알림창에서 바로 입력", "type right in the notification shade"))
            }
        }
        Text(
            text = headlineText,
            style = TextStyle(
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 36.sp,
            ),
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = tr("머릿속에 떠오르면 알림창을 내려 한 줄 적으세요. 지워도 5분 뒤 자동 복원되니, 실수로 사라질 걱정 없어요.", "When something comes to mind, pull down the notification shade and type one line. Even if you dismiss it, it comes back after 5 minutes, so you won't lose it by accident."),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
            color = colors.textSec,
        )

        Spacer(Modifier.weight(1f))

        PageIndicator(pageCount = 3, currentPage = 2)

        Spacer(Modifier.height(16.dp))

        OnboardingPrimaryButton(
            label = tr("알림 허용", "Allow notifications"),
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    // Android 12 이하는 알림 권한 불필요 → 바로 ON 처리
                    onComplete(true)
                }
            },
        )

        OnboardingGhostButton(label = tr("나중에", "Later"), onClick = onSkip)

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun NotificationPreviewCard() {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgMuted,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = tr("방금 전 · 알림창", "Just now · Notification shade"),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier.size(22.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = colors.accent,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "T",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.white,
                        )
                    }
                }
                Text(
                    text = "Took",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSec,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = tr("지금", "now"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr("톡 던지세요 — 입력하면 자동 정리", "Toss it in. We sort it out automatically"),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text,
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                color = colors.bg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("탭하면 입력창이 열려요", "Tap to open the input box"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                    )
                    Text(
                        text = "→",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExampleCard(rows: List<Pair<String, String>>) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgCard,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            rows.forEachIndexed { index, (input, output) ->
                if (index > 0) {
                    DashedDivider(color = colors.border)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = input,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.text,
                    )
                    Text(
                        text = "→ $output",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun DashedDivider(color: androidx.compose.ui.graphics.Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        drawLine(
            color = color,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f),
        )
    }
}

@Composable
private fun PageIndicator(pageCount: Int, currentPage: Int) {
    val colors = LocalTookColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        repeat(pageCount) { index ->
            val isActive = index == currentPage
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(if (isActive) 16.dp else 6.dp)
                    .background(
                        color = if (isActive) colors.accent else colors.textMuted,
                        shape = RoundedCornerShape(3.dp),
                    ),
            )
        }
    }
}

@Composable
private fun OnboardingPrimaryButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = LocalTookColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.white,
            disabledContainerColor = colors.textMuted,
            disabledContentColor = colors.white,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun OnboardingGhostButton(label: String, onClick: () -> Unit) {
    val colors = LocalTookColors.current
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSec,
        )
    }
}

@PreviewLightDark
@Composable
private fun OnboardingConsentPagePreview() {
    TookTheme {
        Surface(color = LocalTookColors.current.bg) {
            OnboardingConsentPage(
                analyticsChecked = true,
                logChecked = false,
                onToggleAnalytics = {},
                onToggleLog = {},
                onNext = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun OnboardingValuePagePreview() {
    TookTheme {
        Surface(color = LocalTookColors.current.bg) {
            OnboardingValuePage(onNext = {}, onSkip = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun OnboardingNotificationPagePreview() {
    TookTheme {
        Surface(color = LocalTookColors.current.bg) {
            OnboardingNotificationPage(onComplete = { _ -> }, onSkip = {})
        }
    }
}