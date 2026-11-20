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
                append("서비스 이용을 위해,\n")
            }
            withStyle(SpanStyle(color = colors.accent)) {
                append("동의가 필요해요.")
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
            text = "개인정보처리방침 보기",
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
            title = "[필수] 개인정보 처리방침 동의",
            description = "화면 조회, 기능 사용 같은 앱 이용 통계를 수집해요. 입력한 내용은 포함되지 않아요.",
        )

        Spacer(Modifier.height(12.dp))

        ConsentCheckRow(
            checked = logChecked,
            onToggle = onToggleLog,
            title = "[선택] 일정 인식(파서) 품질 개선 동의",
            description = "입력한 문장을 익명으로 수집해 자동 등록 기능을 개선해요. 설정에서 언제든 끌 수 있어요.",
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "*선택 동의 시 전화번호·이메일·카드번호·주민번호는 자동으로 가려요. " +
                "이름·장소처럼 문장에 적은 그 밖의 내용은 그대로 수집돼요.",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Normal
            ),
            color = colors.textSec,
        )

        Spacer(Modifier.weight(1f))

        PageIndicator(pageCount = 3, currentPage = 0)

        Spacer(Modifier.height(16.dp))

        OnboardingPrimaryButton(
            label = "동의하고 시작하기",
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
                append("머릿속에 떠오른 일정,\n")
            }
            withStyle(SpanStyle(color = colors.accent)) {
                append("톡 던지면 끝.")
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
            text = "한 줄 입력하면 앱이 알아서 시간을 찾아 일정에 등록 해요.",
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
            color = colors.textSec,
        )

        Spacer(Modifier.height(28.dp))

        ExampleCard(
            rows = listOf(
                "내일 3시 치과" to "내일 15:00",
                "퇴근하고 마트" to "오늘 19:00",
                "뚜띠 간식" to "\"다음에\"에 저장",
            ),
        )

        Spacer(Modifier.weight(1f))

        PageIndicator(pageCount = 3, currentPage = 1)

        Spacer(Modifier.height(16.dp))

        OnboardingPrimaryButton(label = "다음", onClick = onNext)

        OnboardingGhostButton(label = "건너뛰기", onClick = onSkip)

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
                append("앱 안 열고\n")
            }
            withStyle(SpanStyle(color = colors.accent)) {
                append("알림창에서 바로 입력")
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
            text = "머릿속에 떠오르면 알림창을 내려 한 줄 적으세요. 지워도 5분 뒤 자동 복원되니, 실수로 사라질 걱정 없어요.",
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
            color = colors.textSec,
        )

        Spacer(Modifier.weight(1f))

        PageIndicator(pageCount = 3, currentPage = 2)

        Spacer(Modifier.height(16.dp))

        OnboardingPrimaryButton(
            label = "알림 허용",
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    // Android 12 이하는 알림 권한 불필요 → 바로 ON 처리
                    onComplete(true)
                }
            },
        )

        OnboardingGhostButton(label = "나중에", onClick = onSkip)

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
                text = "방금 전 · 알림창",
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
                    text = "지금",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "톡 던지세요 — 입력하면 자동 정리",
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
                        text = "탭하면 입력창이 열려요",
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