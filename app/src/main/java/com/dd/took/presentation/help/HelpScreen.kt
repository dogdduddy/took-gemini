package com.dd.took.presentation.help

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.BuildConfig
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.tr

// ─── 데이터 정의 ────────────────────────────────────────────────────────────

private data class SectionDef(
    val id: String,
    val icon: String,
    val title: String,
    val isPlus: Boolean = false,
    val initiallyExpanded: Boolean = false,
)

private val sections = listOf(
    // 일정|미루기
    SectionDef("input", "✏️", tr("일정은 어떻게 입력하나요?", "How do I add a task?"), initiallyExpanded = true),
    SectionDef("buffer", "📥", tr("\"나중에\"는 뭔가요?", "What is \"Later\"?")),
    SectionDef("snooze", "⏭️", tr("미루기를 자주 누르면 어떻게 되나요?", "What happens if I snooze a lot?")),
    SectionDef("life_pattern", "💬", tr("'점심에', '자기 전' 같은 표현이 인식 안 돼요", "Phrases like 'at lunch' or 'before bed' aren't recognized")),
    // 알림
    SectionDef("nag_stop", "🔔", tr("알림이 자꾸 와요. 어떻게 멈춰요?", "Reminders keep coming. How do I stop them?")),
    SectionDef("quick_capture", "🔕", tr("상단바 알림을 끄고 싶어요", "I want to turn off the status bar notification")),
    SectionDef("noti_late", "⚡", tr("알림이 잘 안 와요 / 늦게 와요", "Reminders don't arrive / arrive late")),
    // 캘린더 연동 및 확장 기능
    SectionDef("calendar_connect", "📅", tr("캘린더 연동이 안 돼요", "I can't connect my calendar")),
    SectionDef("calendar_other", "📆", tr("구글 캘린더 말고 다른 캘린더는 안 되나요?", "Can I use a calendar other than Google Calendar?")),
    SectionDef("repeat", "🔁", tr("반복 일정을 만들고 싶어요", "I want to create a repeating task")),
    SectionDef("widget", "📱", tr("위젯을 추가하면 뭐가 좋나요?", "Why add the widget?")),
    // 기타
    SectionDef("anon_data", "🔐", tr("익명 데이터 수집은 뭔가요?", "What is Anonymous data collection?")),
    SectionDef("donation", "☕", tr("후원하면 뭔가 혜택이 있나요?", "Do I get anything for donating?")),
)

// ─── 메인 화면 ───────────────────────────────────────────────────────────────

@Composable
fun HelpScreen(
    onNavigateUp: () -> Unit,
    viewModel: HelpViewModel = hiltViewModel(),
) {
    val colors = LocalTookColors.current
    val context = LocalContext.current
    var expandedIndex by rememberSaveable { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.bg,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onNavigateUp) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("뒤로가기", "Back"),
                        tint = colors.text,
                    )
                }
                Text(
                    text = tr("자주 묻는 질문", "FAQ"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.size(48.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Spacer(Modifier.height(4.dp))

                sections.forEachIndexed { index, section ->
                    HelpCard(
                        section = section,
                        isExpanded = index == expandedIndex,
                        onToggle = {
                            val nowExpanded = expandedIndex != index
                            expandedIndex = if (nowExpanded) index else -1
                            if (nowExpanded) viewModel.onFaqExpanded(section.id, section.title)
                        },
                        context = context,
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("그래도 해결이 안 되면  ", "Still need help?  "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSec,
                    )
                    Text(
                        text = tr("문의하기", "Contact us"),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                        modifier = Modifier.clickable {
                            viewModel.onContactClicked()
                            openInquiryMail(context)
                        },
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ─── 카드 레이아웃 ────────────────────────────────────────────────────────────

@Composable
private fun HelpCard(
    section: SectionDef,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    context: Context,
) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgCard,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(text = section.icon, style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.text,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (section.isPlus) PlusBadge()
                }
                Text(
                    text = if (isExpanded) "▲" else "▼",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }

            if (isExpanded) {
                HorizontalDivider(
                    color = colors.border.copy(alpha = 0.5f),
                    thickness = 0.5.dp,
                )
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    SectionContent(id = section.id, context = context)
                }
            }
        }
    }
}

// ─── 섹션 콘텐츠 디스패처 ─────────────────────────────────────────────────────

@Composable
private fun SectionContent(id: String, context: Context) {
    when (id) {
        // 일정|미루기
        "input" -> InputContent()
        "buffer" -> BufferContent()
        "snooze" -> SnoozeContent()
        "life_pattern" -> LifePatternContent()
        // 알림
        "nag_stop" -> NagStopContent()
        "quick_capture" -> QuickCaptureContent()
        "noti_late" -> NotiLateContent(context)
        // 캘린더 연동 및 확장 기능
        "calendar_connect" -> CalendarConnectContent(context)
        "calendar_other" -> CalendarOtherContent(context)
        "repeat" -> RepeatContent()
        "widget" -> WidgetContent()
        // 구독|결제
        "plus_pricing" -> PlusPricingContent()
        "free_trial" -> FreeTrialContent()
        "beta_lifetime" -> BetaLifetimeContent()
        "resubscribe" -> ResubscribeContent()
        "refund" -> RefundContent()
        // 기타
        "anon_data" -> AnonDataContent()
        "donation" -> DonationContent()
    }
}

/**
 * 간격 포맷
 * - 기본 간격 : 12.dp
 * - 헤더 상단 간격 : 14.dp
 * - 헤더 하단 간격 : 4.dp
 * - 카드 하단 간격 : 8.dp
 * - 마지막 한마디 간격 : 16.dp
 */
private val default_spacing = 12.dp
private val header_top = 14.dp
private val header_bottom = 4.dp
private val card_bottom = 8.dp
private val last_spacing = 16.dp

// ─── 섹션 1: 일정 입력 ────────────────────────────────────────────────────────

@Composable
private fun InputContent() {
    BodyText(tr("떠오른 그대로 한 줄로 적으면 돼요.", "Just type it in one line, the way it comes to mind."))
    Spacer(Modifier.height(default_spacing))
    HelpExampleCard(
        rows = listOf(
            Triple(tr("내일 3시 치과", "dentist tomorrow 3pm"), tr("내일 15:00", "Tomorrow 15:00"), false),
            Triple(tr("퇴근하고 마트", "groceries after work"), tr("퇴근 시간", "Work end time"), false),
            Triple(tr("점심에 약 먹기", "take meds at lunch"), tr("점심 시간", "Lunch time"), false),
            Triple(tr("다이소 가기", "go to Daiso"), tr("📥 나중에", "📥 Later"), false),
        ),
    )
    Spacer(Modifier.height(card_bottom))
    BodyText(tr("시간 표현이 있으면 → 시간에 맞게 일정 등록\n시간 표현이 없으면 → \"나중에\"에 저장", "If there is a time → scheduled for that time\nIf there is no time → saved to \"Later\""))
}

// ─── 섹션 2: 나중에 ───────────────────────────────────────────────────────────

@Composable
private fun BufferContent() {
    BodyText(
        tr("**시간을 정하지 못한 일정**이 모이는 공간이에요.", "It's where **tasks without a set time** are kept.")
    )
    Spacer(Modifier.height(default_spacing))
    HelpExampleCard(
        rows = listOf(
            Triple(tr("오후 4시 회의", "meeting at 4pm"), tr("오후 4시 일정 등록", "Scheduled for 4 PM"), false),
            Triple(tr("출근하고 장부 정리", "update the books after getting to work"), tr("출근 시간(오전 9시) 일정 등록", "Scheduled for work start (9 AM)"), false),
            Triple(tr("고유가 피해지원금 조건 알아보기", "look up fuel relief fund eligibility"), tr("\"나중에\"에 저장", "Saved to \"Later\""), false),
        ),
    )
    Spacer(Modifier.height(card_bottom))
    BodyText(tr("\"나중에\"에 저장된 일정은 매일 정해둔 시각(기본 **22:00**)에 몇 개의 일정이 쌓였는지 알려드려요.", "Every day at a set time (default **22:00**), Took tells you how many tasks have piled up in \"Later\"."))
    Spacer(Modifier.height(header_top))
    SubHeading(tr("\"나중에\"에서 할 수 있는 일:", "What you can do in \"Later\":"))
    Spacer(Modifier.height(header_bottom))
    BulletItem(tr("시간 직접 설정", "Set a time yourself"))
    BulletItem(tr("빠른 시간 선택: \"내일 10시\" · \"주말\" 버튼으로 한 번에", "Quick time picks: one tap on the \"Tomorrow 10am\" or \"Weekend\" button"))
    BulletItem(tr("삭제", "Delete"))
    Spacer(Modifier.height(last_spacing))
    BodyText(tr("알림 시각은 **설정 → '나중에' 알림** 에서 변경할 수 있어요.", "You can change the reminder time in **Settings → 'Later' reminder**."))
}

// ─── 섹션 3: 미루기 ───────────────────────────────────────────────────────────

@Composable
private fun SnoozeContent() {
    BodyText(tr("툭은 미루기 횟수를 기억해두고, 무리해서 끌고 가지 않도록 옵션을 바꿔드려요.", "Took remembers how many times you snooze and changes the options so a task doesn't drag on forever."))
    Spacer(Modifier.height(default_spacing))
    SnoozeTable()
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("20번까지 미루면 자동으로 \"나중에\"로 가요. 오늘은 못 한 일, 자책하지 말고 나중에 다시 만나요.", "After 20 snoozes, the task moves to \"Later\" automatically. Don't be hard on yourself for what you couldn't do today. Come back to it later."))
}


// ─── 섹션 4: 생활 표현 인식 ──────────────────────────────────────────────────

@Composable
private fun LifePatternContent() {
    BodyText(
        tr(
            "\"점심에 약 먹기\", \"자기 전 가계부\" 같은 생활 표현을 쓰려면, " +
            "툭이 사용자의 생활 시간을 알아야 해요.",
            "To use everyday phrases like \"take meds at lunch\" or \"update budget before bed\", Took needs to know your daily schedule.",
        )
    )
    Spacer(Modifier.height(header_top))
    SubHeading(tr("생활 패턴 등록", "Set up your Daily routine"))
    Spacer(Modifier.height(header_bottom))
    BodyText(tr("설정에서 **생활 패턴** 영역의 시간을 수정해주세요. 통근 시간은 기본이 미설정이므로 추가가 필요합니다.", "Edit the times in the **Daily routine** section of Settings. Commute time is not set by default, so you need to add it."))
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("출근·퇴근·통근 시간, 점심·저녁 시간, 기상·취침 시간 모두 무료로 등록할 수 있어요.", "Work start, work end and commute times, lunch and dinner times, and wake-up and bedtime can all be set for free."))
}

// ─── 섹션 5: 알림 멈추기 ──────────────────────────────────────────────────────

@Composable
private fun NagStopContent() {
    BodyText(tr("툭은 일정을 잊지 않게 **반복 알림**을 보내요. 멈추는 방법은 두 가지예요.", "Took sends **repeated reminders** so you don't forget a task. There are two ways to stop them."))
    Spacer(Modifier.height(header_top))
    SubHeading(tr("방법 1. 일정 단위로 멈추기", "Option 1. Stop them for one task"))
    Spacer(Modifier.height(header_bottom))
    BodyText(tr("알림에서 **\"완료\"** 또는 **\"나중에로\"** 를 누르세요. 그 일정의 반복 알림이 멈춰요.", "Tap **\"Done\"** or **\"Move to Later\"** on the reminder. The repeated reminders for that task stop."))
    Spacer(Modifier.height(header_top))
    SubHeading(tr("방법 2. 앱 전체 알림 끄기", "Option 2. Turn off notifications for the whole app"))
    Spacer(Modifier.height(header_bottom))
    BodyText(tr("휴대폰의 **설정 → 앱 → 툭 → 알림** 에서 끌 수 있어요.", "You can turn them off in your phone's **Settings → Apps → Took → Notifications**."))
}

@Composable
private fun SnoozeTable() {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgMuted,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp)) {
            SnoozeTableRow(left = tr("미룬 횟수", "Snoozes"), right = tr("보이는 옵션", "Options shown"), isHeader = true)
            HorizontalDivider(color = colors.border.copy(alpha = 0.4f), thickness = 0.5.dp)
            SnoozeTableRow(left = tr("0~2회", "0-2"), right = tr("30분 뒤  ·  1시간 뒤  ·  완료", "In 30 min  ·  In 1 hour  ·  Done"))
            HorizontalDivider(color = colors.border.copy(alpha = 0.4f), thickness = 0.5.dp)
            SnoozeTableRow(left = tr("3~4회", "3-4"), right = tr("시간 재설정  ·  완료", "Reschedule  ·  Done"))
            HorizontalDivider(color = colors.border.copy(alpha = 0.4f), thickness = 0.5.dp)
            SnoozeTableRow(left = tr("5회 이상", "5+"), right = tr("나중에로 이동 · 유지", "Move to Later · Keep"))
        }
    }
}

@Composable
private fun SnoozeTableRow(left: String, right: String, isHeader: Boolean = false) {
    val colors = LocalTookColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
    ) {
        Text(
            text = left,
            style = if (isHeader) {
                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = if (isHeader) colors.textMuted else colors.text,
            modifier = Modifier.width(60.dp),
        )
        Text(
            text = right,
            style = if (isHeader) {
                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = if (isHeader) colors.textMuted else colors.textSec,
        )
    }
}

// ─── 섹션 6: 상단바 알림 끄기 ─────────────────────────────────────────────────

@Composable
private fun QuickCaptureContent() {
    BodyText(
        tr(
            "알림창에 항상 떠 있는 **빠른 캡처 알림**을 말씀하시는 거라면, " +
            "완전히 끄려면 앱 안에서 꺼야 해요.",
            "If you mean the **Quick capture notification** that always stays in the notification shade, you need to turn it off inside the app to remove it completely.",
        )
    )
    Spacer(Modifier.height(default_spacing))
    // 실제 설정 경로: 설정 > 빠른 캡처 > 알림에서 바로 입력
    BodyText(tr("**설정 → 빠른 캡처 → \"알림에서 바로 입력\"** 토글을 OFF로 바꿔주세요.", "Turn off the **Settings → Quick capture → \"Type in the notification\"** toggle."))
    Spacer(Modifier.height(last_spacing))
    BodyText(tr("알림창에서 스와이프로 지우셨다면, 5분 뒤 다시 떠요. (실수로 사라지지 않게 보호하는 거예요.)", "If you swipe it away in the notification shade, it comes back after 5 minutes. (This keeps it from disappearing by accident.)"))
}

// ─── 섹션 7: 알림 늦게 옴 ─────────────────────────────────────────────────────

@Composable
private fun NotiLateContent(context: Context) {
    BodyText(
        tr(
            "일부 휴대폰은 배터리를 아끼기 위해 알림을 늦추거나 막아요. " +
            "툭의 알림이 늦게 오거나 안 온다면, 아래 설정을 확인해주세요.",
            "Some phones delay or block notifications to save battery. If Took's reminders arrive late or not at all, check the setting below.",
        )
    )
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("**휴대폰 설정 → 앱 → 툭 → 배터리** 에서 **\"제한 없음\"** 또는 **\"최적화 안 함\"** 을 선택해주세요.", "In **phone Settings → Apps → Took → Battery**, choose **\"Unrestricted\"** or **\"Don't optimize\"**."))
    Spacer(Modifier.height(header_top))
    SubHeading(tr("제조사별로 메뉴 이름이 조금씩 달라요:", "Menu names differ slightly by manufacturer:"))
    Spacer(Modifier.height(header_bottom))
    BulletItem(tr("**삼성**: 배터리 → 백그라운드 사용 허용", "**Samsung**: Battery → Allow background usage"))
    BulletItem(tr("**샤오미**: 배터리 절약 → 제한 없음", "**Xiaomi**: Battery saver → No restrictions"))
    BulletItem(tr("**LG / 기타**: 배터리 사용량 → 최적화 해제", "**LG / others**: Battery usage → Turn off optimization"))
    Spacer(Modifier.height(last_spacing))
    HelpActionButton(text = tr("배터리 설정 열기", "Open battery settings")) { openBatterySettings(context) }
}

// ─── 섹션 8: 캘린더 연동 ──────────────────────────────────────────────────────

@Composable
private fun CalendarConnectContent(context: Context) {
    BodyText(tr("캘린더 연동은 **연결 안 됨 → 연결 됨** 두 가지 상태로 표시돼요.", "Calendar connection is shown in one of two states: **Not connected → Connected**."))
    Spacer(Modifier.height(header_top))
    SubHeading(tr("연결이 안 된다면:", "If it won't connect:"))
    Spacer(Modifier.height(header_bottom))
    // 실제 설정 경로: 설정 > 캘린더 > Google 캘린더 연동
    BulletItem(tr("**설정 → 캘린더 → Google 캘린더 연동** 에서 재시도 해보세요", "Try again in **Settings → Calendar → Connect Google Calendar**"))
    BulletItem(tr("사용 중인 Google 계정의 캘린더 권한이 허용되어 있는지 확인해주세요", "Check that calendar permission is allowed for the Google account you use"))
    Spacer(Modifier.height(last_spacing))
    BodyText(tr("그래도 안 되면 아래 **문의하기**로 알려주세요. 빠르게 확인해드릴게요.", "If it still doesn't work, let us know through **Contact us** below. We'll look into it quickly."))
}

// ─── 섹션 9: 다른 캘린더 ──────────────────────────────────────────────────────

@Composable
private fun CalendarOtherContent(context: Context) {
    BodyText(tr("지금은 **Google 캘린더만** 지원해요. 다른 캘린더(네이버, Apple, Outlook 등)는 차차 추가할 예정이에요.", "Right now **only Google Calendar** is supported. Other calendars (Naver, Apple, Outlook and so on) will be added over time."))
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("어떤 캘린더가 필요하신지 **문의하기**로 알려주시면, 최대한 빠르게 반영할게요.", "Tell us which calendar you need through **Contact us**, and we'll add it as soon as we can."))
}

// ─── 섹션 10: 반복 일정 (Plus) ──────────────────────────────────────────────────

@Composable
private fun RepeatContent() {
    BodyText(tr("**매일/매주/매월 반복**되는 일정을 자동으로 만들어주는 기능이에요.", "It automatically creates tasks that **repeat daily, weekly or monthly**."))
    Spacer(Modifier.height(default_spacing))
    HelpExampleCard(
        rows = listOf(
            Triple(tr("매일 7시 헬스", "gym every day at 7pm"), tr("매일 19:00 반복", "Repeats daily at 19:00"), false),
            Triple(tr("매월 1일 월세 납부", "pay rent on the 1st of every month"), tr("매월 1일 반복", "Repeats monthly on the 1st"), false),
        ),
    )
    Spacer(Modifier.height(card_bottom))
    BodyText(
        tr("반복 일정을 그만하고 싶을 땐, 알림에서 **\"이번만 하고 반복 중단\"** 또는 **\"반복 일정 전체 삭제\"** 를 선택할 수 있어요.", "When you want to stop a repeating task, choose **\"Stop repeating after this one\"** or **\"Delete the whole repeating task\"** on the reminder.")
    )
}


// ─── 섹션 11: 위젯 ────────────────────────────────────────────────────────────

@Composable
private fun WidgetContent() {
    BodyText(tr("홈 화면에 툭 위젯을 추가하면 두 가지가 편해져요.", "Adding the Took widget to your home screen makes two things easier."))
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("**장점 1.** \"나중에\" 탭에 몇 개의 일정이 쌓였는지 한눈에 보여요", "**Benefit 1.** See at a glance how many tasks have piled up in the \"Later\" tab"))
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("**장점 2.** 위젯을 누르면 앱이 바로 열려서 빠르게 입력할 수 있어요", "**Benefit 2.** Tap the widget to open the app right away and add a task quickly"))
    Spacer(Modifier.height(last_spacing))
    BodyText(tr("**추가 방법**: 홈 화면을 길게 누르고 **위젯 → 툭** 을 선택하세요.", "**How to add it**: Long-press the home screen and choose **Widgets → Took**."))
}

// ─── 섹션 12: 프리미엄 구독 금액  ────────────────────────────────────────────────

@Composable
private fun PlusPricingContent() {
    BodyText(tr("베타 한정 가격으로 제공되고 있어요.", "It's offered at a beta-only price."))
    Spacer(Modifier.height(default_spacing))
    BulletItem(tr("**월간**: ₩1,900 / 월 (정가 ₩2,900, **34% 할인**)", "**Monthly**: ₩1,900 / month (regular price ₩2,900, **34% off**)"))
    BulletItem(tr("**연간**: ₩19,000 / 년 (정가 ₩29,000)", "**Yearly**: ₩19,000 / year (regular price ₩29,000)"))
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("지금 가입하면 **베타 가격을 영구히 유지**해요. 정식 출시 후 가격이 올라도 계속 이 가격으로 결제돼요.", "Subscribe now and you **keep the beta price for good**. Even if the price goes up after the official launch, you keep paying this price."))
}

// ─── 섹션 13: 무료 사용 기간 ────────────────────────────────────────────────

@Composable
private fun FreeTrialContent() {
    SubHeading(tr("방법 1. 설정화면", "Option 1. Settings screen"))
    Spacer(Modifier.height(header_bottom))
    BodyText(tr("설정에서 **생활 패턴**의 Plus 항목을 탭하면 안내가 나와요.", "Tap a Plus item under **Daily routine** in Settings to see the details."))
    Spacer(Modifier.height(header_top))
    SubHeading(tr("방법 2. 일정 등록", "Option 2. Adding a task"))
    Spacer(Modifier.height(header_bottom))
    BodyText(tr("일정 화면에서 입력창에 \"점심에 약\", \"자기전에 가계부\" 같은 표현을 적으면 안내가 나와요.", "On the Schedule screen, type a phrase like \"meds at lunch\" or \"update budget before bed\" in the input box to see the details."))
    Spacer(Modifier.height(last_spacing))
    BodyText(tr("거기서 **\"7일 무료로 시작하기\"**를 누르면 체험이 시작돼요. 결제는 7일 후에 진행되고, 그 전에 취소하면 자동 결제되지 않아요.", "Tap **\"Start 7 days free\"** there to begin the trial. You are charged after 7 days, and if you cancel before then you won't be charged."))
}

// ─── 섹션 14: 베타 영구 할인 ────────────────────────────────────────────────

@Composable
private fun  BetaLifetimeContent() {
    BodyText(
        tr("베타 기간에 가입한 사용자는 나중에 일반 가격으로 인상되어도. **베타 가격(₩1,900 / 월)**을 계속 적용받아요.", "If you subscribe during the beta, you keep the **beta price (₩1,900 / month)** even if the regular price goes up later.")
    )
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("구독을 유지하는 동안에는 가격이 절대 오르지 않아요.", "The price never goes up as long as you stay subscribed."))
}

// ─── 섹션 15: 재구독 가격 측정 ────────────────────────────────────────────────

@Composable
private fun ResubscribeContent() {
    BodyText(tr("베타 사용자가 구독을 해지한 후 **90일 이내**에 다시 가입하면 베타 가격이 그대로 유지돼요.", "If a beta user cancels and subscribes again **within 90 days**, the beta price is kept."))
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("하지만 해지 후 **90일이 지나면** 그 시점의 일반 가격이 적용돼요.", "But **after 90 days** from cancelling, the regular price at that time applies."))
}

// ─── 섹션 16: 프리미엄 구독 환불 ────────────────────────────────────────────────

@Composable
private fun RefundContent() {
    BodyText(tr("Google Play 정책에 따라 환불은 Play 스토어에서 직접 처리돼요.", "Under Google Play policy, refunds are handled directly in the Play Store."))
    Spacer(Modifier.height(default_spacing))
    // 경로를 불릿으로 깔끔하게 정리
    BodyText(tr("**Play 스토어 앱 → 우측 상단 프로필(또는 메뉴) → 결제 및 구독 → 구독 → Took Plus → 환불 요청**", "**Play Store app → profile (or menu) at the top right → Payments & subscriptions → Subscriptions → Took Plus → Request a refund**"))
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("자세한 환불 조건은 Google Play 정책을 따릅니다. 도움이 더 필요하시면 아래 **문의하기**를 통해 연락해주세요.", "Detailed refund terms follow Google Play policy. If you need more help, reach us through **Contact us** below."))
}

// ─── 섹션 17: 익명 데이터 수집 ────────────────────────────────────────────────

@Composable
private fun AnonDataContent() {
    BodyText(
        tr(
            "툭이 자연어를 더 잘 알아듣게 도와주는 **익명 학습 데이터 수집**이에요. " +
            "기본은 OFF, 사용자가 직접 켜야만 모아져요.",
            "It's **anonymous training data collection** that helps Took understand natural language better. It's OFF by default and only collects data if you turn it on yourself.",
        )
    )
    Spacer(Modifier.height(header_top))
    SubHeading(tr("수집되는 것", "What is collected"))
    Spacer(Modifier.height(header_bottom))
    BodyText(
        tr(
            "입력한 문장과 파싱 결과 (예: \"내일 3시 치과\" → 내일 15:00). 파싱에 성공한 경우와 실패한 경우 모두 수집해요. " +
            "누가 입력했는지 알 수 있는 계정·기기 정보는 붙이지 않고, 3개월 뒤 삭제해요.",
            "The sentence you typed and how it was parsed (e.g. \"dentist tomorrow 3pm\" → Tomorrow 15:00). Both successful and failed parses are collected. No account or device information that could identify who typed it is attached, and the data is deleted after 3 months.",
        )
    )
    Spacer(Modifier.height(header_top))
    SubHeading(tr("자동으로 가려지는 것", "What is masked automatically"))
    Spacer(Modifier.height(header_bottom))
    BodyText(
        tr(
            "전화번호, 이메일, 카드번호, 주민번호는 자동으로 가려져서 저장되지 않아요. " +
            "이름이나 장소처럼 문장에 적은 그 밖의 내용은 가려지지 않고 그대로 저장되니, " +
            "원하지 않으면 수집을 꺼 주세요.",
            "Phone numbers, email addresses, card numbers and resident registration numbers are masked automatically and are not stored. Anything else you write in a sentence, such as names or places, is not masked and is stored as is, so turn collection off if you don't want that.",
        )
    )
    Spacer(Modifier.height(header_top))
    SubHeading(tr("왜 도와주면 좋나요?", "Why should I help?"))
    Spacer(Modifier.height(header_bottom))
    BodyText(
        tr(
            "더 많은 표현을 알아듣게 돼요. \"퇴근 30분 전\", \"다음 주 화요일 점심\" 같은 자연스러운 한국어를 " +
            "더 잘 이해할수록, 모두에게 편한 앱이 돼요.",
            "Took learns to understand more phrases. The better it understands natural wording like \"30 min before work ends\" or \"lunch next Tuesday\", the easier the app becomes for everyone.",
        )
    )
    Spacer(Modifier.height(last_spacing))
    // 실제 설정 경로: 설정 > 사용 패턴 수집 > 익명 데이터 수집
    BodyText(tr("언제든 **설정 → 사용 패턴 수집 → 익명 데이터 수집** 에서 끌 수 있어요.", "You can turn it off anytime in **Settings → Usage data → Anonymous data collection**."))
}

// ─── 섹션: 후원 ────────────────────────────────────────────────────────────────

@Composable
private fun DonationContent() {
    BodyText(tr("아니요. Took의 모든 기능은 영구 무료예요.", "No. Every Took feature is free forever."))
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("후원은 순수하게 개발자를 응원하는 거예요. 덕분에 서버비·개발 동기를 얻어요. 고맙습니다 :)", "A donation is purely a way to cheer on the developer. It helps cover server costs and keeps development going. Thank you :)"))
    Spacer(Modifier.height(default_spacing))
    BodyText(tr("후원하고 싶다면 **설정 → 개발자에게 커피 한 잔**에서 토스 또는 카카오페이로 보낼 수 있어요.", "If you'd like to donate, you can send it via Toss or KakaoPay in **Settings → Buy the developer a coffee**."))
}

// ─── 공통 헬퍼 Composable ─────────────────────────────────────────────────────

@Composable
private fun BodyText(text: String) {
    val colors = LocalTookColors.current
    Text(
        text = text.asAnnotated(),
        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
        color = colors.textSec,
    )
}

@Composable
private fun SubHeading(text: String) {
    val colors = LocalTookColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = FontWeight.SemiBold,
            lineHeight = 20.sp,
        ),
        color = colors.text,
    )
}

@Composable
private fun BulletItem(text: String) {
    val colors = LocalTookColors.current
    Text(
        text = "• ".asAnnotated() + text.asAnnotated(),
        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
        color = colors.textSec,
    )
}

@Composable
private fun HelpExampleCard(rows: List<Triple<String, String, Boolean>>) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgMuted,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp)) {
            rows.forEachIndexed { index, (input, output, isPlus) ->
                if (index > 0) {
                    HorizontalDivider(color = colors.border.copy(alpha = 0.4f), thickness = 0.5.dp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = input,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "→ $output",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                        )
                        if (isPlus) PlusBadge()
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpActionButton(text: String, onClick: () -> Unit) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.accentLight,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.accent,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun PlusBadge() {
    val colors = LocalTookColors.current
    Surface(
        color = colors.badgePlusBg,
        shape = RoundedCornerShape(4.dp),
    ) {
        Text(
            text = "Plus",
            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = colors.badgePlusText,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

// ─── 텍스트 포맷 유틸 ─────────────────────────────────────────────────────────

// **bold** 마커를 처리해 AnnotatedString으로 변환
private fun String.asAnnotated() = buildAnnotatedString {
    var remaining = this@asAnnotated
    while (remaining.isNotEmpty()) {
        val start = remaining.indexOf("**")
        if (start == -1) {
            append(remaining)
            break
        }
        append(remaining.substring(0, start))
        remaining = remaining.substring(start + 2)
        val end = remaining.indexOf("**")
        if (end == -1) {
            append("**")
            append(remaining)
            break
        }
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(remaining.substring(0, end))
        }
        remaining = remaining.substring(end + 2)
    }
}

// ─── 인터랙션 헬퍼 ────────────────────────────────────────────────────────────

private fun openInquiryMail(context: Context) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf("i.ambseon@gmail.com"))
        putExtra(Intent.EXTRA_SUBJECT, tr("[툭] 문의: ", "[Took] Inquiry: "))
        putExtra(
            Intent.EXTRA_TEXT,
            tr(
                "\n\n---\n앱 버전: ${BuildConfig.VERSION_NAME}\n" +
                "안드로이드: ${Build.VERSION.RELEASE}\n" +
                "기기: ${Build.MODEL}",
                "\n\n---\nApp version: ${BuildConfig.VERSION_NAME}\nAndroid: ${Build.VERSION.RELEASE}\nDevice: ${Build.MODEL}",
            )
        )
    }
    runCatching { context.startActivity(intent) }
        .onFailure { /* TODO: 메일 앱 없을 때 스낵바 안내 */ }
}

private fun openBatterySettings(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }.recoverCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        )
    }
}

// ─── 프리뷰 ──────────────────────────────────────────────────────────────────

@PreviewLightDark
@Composable
private fun HelpScreenPreview() {
    TookTheme {
        HelpScreen(onNavigateUp = {})
    }
}

@PreviewLightDark
@Composable
private fun HelpScreenAllExpandedPreview() {
    TookTheme {
        val colors = LocalTookColors.current
        var expandedIndex by rememberSaveable { mutableIntStateOf(0) }
        // 모든 섹션 펼친 상태 시뮬레이션: index -2는 없는 값 → 모두 닫힘, 직접 0 고정으로 첫 번째만 펼침
        // 실제 "모두 펼침"은 UI 구조상 불가(아코디언), 대신 각 섹션 콘텐츠 직접 preview
        Surface(modifier = Modifier.fillMaxSize(), color = colors.bg) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sections.forEachIndexed { index, section ->
                    HelpCard(
                        section = section,
                        isExpanded = true,
                        onToggle = {},
                        context = androidx.compose.ui.platform.LocalContext.current,
                    )
                }
            }
        }
    }
}