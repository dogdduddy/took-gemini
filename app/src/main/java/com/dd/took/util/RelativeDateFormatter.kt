package com.dd.took.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * 타임스탬프(epoch millis)를 ADHD 친화적 상대 날짜 문자열로 변환한다.
 *
 * 규칙:
 * - 오늘: "오늘 HH:mm"
 * - 내일: "내일 HH:mm"
 * - 모레: "모레 HH:mm"
 * - 3~6일 뒤: "E요일 HH:mm"  (예: "수요일 14:00")
 * - 7일 이상 ~ 올해: "M/d(E) HH:mm"  (예: "4/25(금) 22:00")
 * - 다른 해: "yyyy/M/d(E) HH:mm"  (예: "2027/1/5(화) 10:00")
 * - 과거: "M/d(E) HH:mm" 또는 "yyyy/M/d(E) HH:mm" (상대 표현 안 함)
 *
 * [now] 파라미터로 현재 시각을 주입할 수 있어 단위 테스트에서 시각 고정이 가능하다.
 */
object RelativeDateFormatter {

    /**
     * @param epochMillis 표시할 시각의 epoch millis
     * @param now 현재 시각의 epoch millis. 테스트 시 주입. 기본값은 현재 시각.
     */
    fun format(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
        val locale = Locale.KOREA

        val targetCal = Calendar.getInstance(locale).apply { timeInMillis = epochMillis }
        val nowCal = Calendar.getInstance(locale).apply { timeInMillis = now }

        val timeStr = SimpleDateFormat("HH:mm", locale).format(Date(epochMillis))

        // 오늘 자정 (00:00:00.000)
        val todayStart = Calendar.getInstance(locale).apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // 대상 날짜의 자정
        val targetDayStart = Calendar.getInstance(locale).apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val dayDiff = ((targetDayStart.timeInMillis - todayStart.timeInMillis) /
                (24L * 60 * 60 * 1000)).toInt()

        return when {
            // 과거
            dayDiff < 0 -> {
                if (targetCal.get(Calendar.YEAR) != nowCal.get(Calendar.YEAR)) {
                    SimpleDateFormat("yyyy/M/d(E) HH:mm", locale).format(Date(epochMillis))
                } else {
                    SimpleDateFormat("M/d(E) HH:mm", locale).format(Date(epochMillis))
                }
            }
            // 오늘
            dayDiff == 0 -> "오늘 $timeStr"
            // 내일
            dayDiff == 1 -> "내일 $timeStr"
            // 모레
            dayDiff == 2 -> "모레 $timeStr"
            // 3~6일 뒤 → 요일 전체 이름
            dayDiff in 3..6 -> {
                val dayName = SimpleDateFormat("EEEE", locale).format(Date(epochMillis))
                "$dayName $timeStr"
            }
            // 7일 이상, 같은 해
            targetCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) -> {
                SimpleDateFormat("M/d(E) HH:mm", locale).format(Date(epochMillis))
            }
            // 다른 해
            else -> {
                SimpleDateFormat("yyyy/M/d(E) HH:mm", locale).format(Date(epochMillis))
            }
        }
    }

    /**
     * "오늘 22:00 등록됨" 처럼 접미사와 함께 포맷한다.
     */
    fun formatWithSuffix(
        epochMillis: Long,
        suffix: String,
        now: Long = System.currentTimeMillis(),
    ): String = "${format(epochMillis, now)} $suffix"
}
