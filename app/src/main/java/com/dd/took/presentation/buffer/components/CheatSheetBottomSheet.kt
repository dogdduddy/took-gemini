package com.dd.took.presentation.capture.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dd.took.R
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.tr

// ─── 데이터 정의 ────────────────────────────────────────────────────────────

private enum class HelpCategory(val label: String, val emoji: String, val plus: Boolean) {
    Time(tr("시간 표현", "Time phrases"), "🕒", false),
    Shortcut(tr("빠른 단축어", "Shortcuts"), "⚡", false),
    Recur(tr("반복", "Repeat"), "⟲", false),
    Buffer(tr("나중에", "Later"), "📥", false),
}

private data class HelpExample(
    val input: String,
    val resultLabel: String,
    val isBuffered: Boolean = false,
)

private data class HelpSection(
    val title: String,
    val plus: Boolean,
    val examples: List<HelpExample>,
)

private val HELP_DATA: Map<HelpCategory, List<HelpSection>> = mapOf(
    HelpCategory.Time to listOf(
        HelpSection(
            tr("절대 시간", "Exact time"), false, listOf(
                HelpExample(tr("\"내일 3시 치과\"", "\"dentist tomorrow 3pm\""), tr("내일 15:00 등록", "Added for tomorrow 15:00")),
                HelpExample(tr("\"오후 5시 회의\"", "\"meeting at 5pm\""), tr("오늘 17:00 등록", "Added for today 17:00")),
            ),
        ),
        HelpSection(
            tr("상대 시간", "Relative time"), false, listOf(
                HelpExample(tr("\"30분 뒤 약\"", "\"take medicine in 30 minutes\""), tr("+30분 후 등록", "Added for 30 min from now")),
            ),
        ),
    ),
    HelpCategory.Shortcut to listOf(
        HelpSection(
            tr("출근 / 퇴근", "To work / after work"), false, listOf(
                HelpExample(tr("\"퇴근하고 마트\"", "\"groceries after work\""), tr("오늘 19:00 등록", "Added for today 19:00")),
                HelpExample(tr("\"내일 출근길에 영양제\"", "\"vitamins on the way to work tomorrow\""), tr("내일 08:30 등록", "Added for tomorrow 08:30")),
            ),
        ),
        HelpSection(
            tr("기상 / 취침 / 식사", "Wake up / bedtime / meals"), false, listOf(
                HelpExample(tr("\"점심에 약 먹기\"", "\"take medicine at lunch\""), tr("오늘 12:30 등록", "Added for today 12:30")),
                HelpExample(tr("\"자기 전에 알약\"", "\"pills before bed\""), tr("오늘 22:30 등록", "Added for today 22:30")),
            ),
        ),
    ),
    HelpCategory.Recur to listOf(
        HelpSection(
            tr("여러 요일 한 번에", "Several days at once"), false, listOf(
                HelpExample(tr("\"금, 토, 일 밤 11시 마감 점검\"", "\"closing check Fri, Sat, Sun at 11pm\""), tr("금·토·일 각각 등록", "Added for Fri, Sat and Sun")),
                HelpExample(tr("\"매주 월, 수, 금 헬스\"", "\"gym every Mon, Wed, Fri\""), tr("매주 월·수·금 반복", "Repeats every Mon, Wed, Fri")),
            ),
        ),
        HelpSection(
            tr("평일 / 주말", "Weekdays / weekends"), false, listOf(
                HelpExample(tr("\"평일 9시 영양제\"", "\"vitamins at 9 on weekdays\""), tr("월~금 5개 등록", "5 added, Mon to Fri")),
                HelpExample(tr("\"주말마다 대청소\"", "\"deep clean every weekend\""), tr("매주 토·일 반복", "Repeats every Sat, Sun")),
            ),
        ),
        HelpSection(
            tr("주 반복", "Weekly"), false, listOf(
                HelpExample(tr("\"매주 월요일 헬스\"", "\"gym every Monday\""), tr("매주 월요일 반복", "Repeats every Monday")),
                HelpExample(tr("\"매주 금요일 회식\"", "\"team dinner every Friday\""), tr("매주 금요일 반복", "Repeats every Friday")),
            ),
        ),
        HelpSection(
            tr("매일 / 격주", "Daily / every other week"), false, listOf(
                HelpExample(tr("\"매일 9시 약\"", "\"medicine every day at 9\""), tr("매일 09:00 반복", "Repeats every day 09:00")),
                HelpExample(tr("\"격주 월요일 미팅\"", "\"meeting every other Monday\""), tr("격주 월요일 반복", "Repeats every other Monday")),
            ),
        ),
    ),
    HelpCategory.Buffer to listOf(
        HelpSection(
            tr("시간 표현이 없으면", "When there is no time"), false, listOf(
                HelpExample(tr("\"강아지 간식 사기\"", "\"buy dog treats\""), tr("📥 나중에 저장", "📥 Saved to Later"), isBuffered = true),
                HelpExample(tr("\"이력서 업데이트\"", "\"update my resume\""), tr("📥 나중에 저장", "📥 Saved to Later"), isBuffered = true),
                HelpExample(tr("\"청년지원 사업 알아보기\"", "\"look into youth support programs\""), tr("📥 나중에 저장", "📥 Saved to Later"), isBuffered = true),
            ),
        ),
    ),
)

private fun headerForCategory(cat: HelpCategory): Pair<String, String> = when (cat) {
    HelpCategory.Time -> tr("이렇게 입력하면 이렇게 저장돼요", "Type it like this, saved like this") to
        tr("예시를 탭하면 입력창에 자동으로 들어가요", "Tap an example to put it in the input box")
    HelpCategory.Shortcut -> tr("빠른 단축어", "Shortcuts") to
        tr("생활 패턴을 시간으로 변환해요", "Turns your daily routine into times")
    HelpCategory.Recur -> tr("반복 일정", "Repeating tasks") to
        tr("매주 / 매일 / 격주 같은 패턴을 알아들어요", "Understands patterns like every week, every day, every other week")
    HelpCategory.Buffer -> tr("시간이 없는 메모는요?", "What about notes with no time?") to
        tr("자동으로 '나중에'에 들어가요", "They go to Later automatically")
}

// ─── 메인 컴포저블 ──────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheatSheetBottomSheet(
    onDismiss: () -> Unit,
    onPickExample: (String) -> Unit,
) {
    val colors = LocalTookColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(HelpCategory.Time) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bgCard,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Grip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.border),
                )
            }

            // Header (title + sub + close)
            val (title, sub) = headerForCategory(selectedCategory)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
                        color = colors.text,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = sub,
                        style = TextStyle(fontSize = 12.sp),
                        color = colors.textMuted,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = tr("도움말 닫기", "Close help"),
                        tint = colors.textSec,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Category pills (horizontal scroll)
            CategoryPillRow(
                selected = selectedCategory,
                onSelect = { selectedCategory = it },
            )

            // Body (scrollable)
            val sections = HELP_DATA[selectedCategory] ?: emptyList()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 20.dp),
            ) {
                sections.forEachIndexed { sIdx, section ->
                    SectionHeader(section.title, section.plus, isFirst = sIdx == 0)
                    section.examples.forEach { ex ->
                        ExampleCard(
                            example = ex,
                            onClick = {
                                onPickExample(ex.input.trim('"'))
                                onDismiss()
                            },
                        )
                    }
                }
                if (selectedCategory == HelpCategory.Buffer) {
                    Spacer(Modifier.height(8.dp))
                    BufferInfoCard()
                }
            }
        }
    }
}

// ─── 서브 컴포넌트 ──────────────────────────────────────────────────────────

@Composable
private fun CategoryPillRow(
    selected: HelpCategory,
    onSelect: (HelpCategory) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HelpCategory.values().forEach { cat ->
            CategoryPill(
                cat = cat,
                selected = cat == selected,
                onClick = { onSelect(cat) },
            )
        }
    }
}

@Composable
private fun CategoryPill(
    cat: HelpCategory,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalTookColors.current
    val bg = if (selected) colors.accent else colors.bgMuted
    val fg = if (selected) colors.white else colors.textSec
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${cat.emoji} ${cat.label}",
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fg,
        )
        if (cat.plus) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.badgePlusText)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "PLUS",
                    style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = colors.white,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, plus: Boolean, isFirst: Boolean) {
    val colors = LocalTookColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (isFirst) 4.dp else 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
            color = colors.textMuted,
        )
        if (plus) {
            Surface(
                color = colors.badgePlusBg,
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(
                    text = "✦ PLUS",
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp,
                    ),
                    color = colors.badgePlusText,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Preview
@Composable
fun ExampleCardPreview() {
    TookTheme {
        ExampleCard(
            example = HelpExample("\"내일 3시 치과\"", "내일 15:00 등록"),
            onClick = {
            },
        )
    }
}

@Composable
private fun ExampleCard(example: HelpExample, onClick: () -> Unit) {
    val colors = LocalTookColors.current
    val bg = if (example.isBuffered) colors.bgMuted else colors.bgAccent
    val quoteColor = if (example.isBuffered) colors.textSec else colors.accent
    val resultColor = if (example.isBuffered) colors.textSec else colors.accentDark

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = example.input,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = quoteColor,
                modifier = Modifier.weight(1f),
            )
            Icon(
                modifier = Modifier.size(20.dp),
                painter = painterResource(R.drawable.insert_arrow_ic),
                contentDescription = null,
                tint = colors.textMuted.copy(alpha = 0.6f),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "→",
                style = TextStyle(fontSize = 20.sp),
                color = colors.textMuted,
            )
            Text(
                text = example.resultLabel,
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = resultColor,
            )
        }
    }
}

@Composable
private fun BufferInfoCard() {
    val colors = LocalTookColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.bgAccent)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = buildAnnotatedString {
                append("💡 ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(tr("나중에 시간을 정하면 돼요. ", "You can set the time later. "))
                }
                append(
                    tr(
                        "'나중에' 탭에서 \"내일 10시\" 같은 버튼을 누르면 일정으로 옮길 수 있어요.",
                        "In the Later tab, tap a button like \"Tomorrow 10am\" to move it to your schedule.",
                    )
                )
            },
            style = TextStyle(fontSize = 12.sp, lineHeight = 19.sp),
            color = colors.accentDark,
        )
    }
}

// ─── 미리보기 ───────────────────────────────────────────────────────────────

//@OptIn(ExperimentalMaterial3Api::class)
//@PreviewLightDark
//@Composable
//private fun CheatSheetPreview() {
//    TookTheme {
//        Surface(color = LocalTookColors.current.bg) {
//            CheatSheetBottomSheet(onDismiss = {}, onPickExample = {})
//        }
//    }
//}
