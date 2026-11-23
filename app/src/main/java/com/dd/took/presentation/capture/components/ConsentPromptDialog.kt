package com.dd.took.presentation.capture.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.util.tr

@Composable
fun ConsentPromptDialog(
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val colors = LocalTookColors.current

    AlertDialog(
        onDismissRequest = onDecline,
        containerColor = colors.bgCard,
        title = {
            Text(
                text = tr("Took, 함께 만들어보실래요?", "Want to help build Took?"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
            )
        },
        text = {
            Column {
                Text(
                    text = tr(
                        "Took은 아직 베타예요.\n" +
                            "지금 입력하신 일정 같은 데이터를 익명으로 공유해\n" +
                            "한국어 파서를 같이 똑똑하게 만들어가요.",
                        "Took is still in beta.\n" +
                            "Share data like the tasks you enter, anonymously,\n" +
                            "and help make the parser smarter.",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text,
                )
                Spacer(Modifier.height(12.dp))
                BulletText(tr("입력하신 문장과 해석 결과를 익명으로 수집해요", "We collect what you type and how it was interpreted, anonymously"))
                BulletText(tr("계정·기기 정보와 연결하지 않아요", "It is not linked to your account or device"))
                BulletText(tr("전화번호·이메일·카드번호·주민번호는 자동으로 가려요", "Phone numbers, emails, card numbers and national ID numbers are masked automatically"))
                BulletText(tr("이름·장소 등 그 밖의 내용은 그대로 저장돼요", "Other content such as names and places is stored as is"))
                BulletText(tr("3개월 뒤 삭제하고, 언제든 설정에서 끌 수 있어요", "Deleted after 3 months, and you can turn it off in Settings anytime"))
            }
        },
        confirmButton = {
            TextButton(onClick = onAccept) {
                Text(
                    text = tr("도와줄게요", "I'll help"),
                    color = colors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text(
                    text = tr("나중에", "Not now"),
                    color = colors.textMuted,
                )
            }
        },
    )
}

@Composable
private fun BulletText(text: String) {
    val colors = LocalTookColors.current
    Text(
        text = "· $text",
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSec,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}
