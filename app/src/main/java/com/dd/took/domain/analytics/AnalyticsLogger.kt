package com.dd.took.domain.analytics

/**
 * Firebase Analytics 추상화. PII는 절대 전달하지 않는다.
 *
 * 수집 게이팅은 [setCollectionEnabled]로 SDK 레벨에서 처리하므로,
 * 개별 [logEvent] 호출 시점마다 동의 여부를 다시 검사할 필요는 없다.
 */
interface AnalyticsLogger {

    /**
     * 이벤트 기록. 파라미터 값은 항상 String으로 넘긴다.
     *
     * Firebase 맞춤 측정기준(custom dimension)은 문자열 값만 받으므로, Boolean/Int 등은
     * 호출부에서 `.toString()`이나 버킷 함수([hourOfDay] 등)로 변환해 전달한다. 타입을
     * String으로 강제해, 원시 timestamp 같은 high-cardinality 값이 실수로 들어가는 것을
     * 호출 시점에 드러나게 한다.
     */
    fun logEvent(name: String, params: Map<String, String> = emptyMap())

    /** 사용자 속성 설정. null이면 해당 속성 제거. */
    fun setUserProperty(name: String, value: String?)

    /** SDK 레벨 수집 on/off. 동의 플래그에 따라 호출. */
    fun setCollectionEnabled(enabled: Boolean)
}

/**
 * 시각(epoch millis)에서 hour_of_day("00"~"23") 추출.
 * 측정기준 표에서 사전순 정렬이 시간 순서와 일치하도록 0-패딩한다.
 */
fun hourOfDay(timestampMillis: Long = System.currentTimeMillis()): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestampMillis }
    return "%02d".format(cal.get(java.util.Calendar.HOUR_OF_DAY))
}

/**
 * 시각(epoch millis)에서 day_of_week("1_sun"~"7_sat") 추출.
 * 측정기준 표에서 일~토 순서로 정렬되도록 숫자 prefix를 붙인다.
 */
fun dayOfWeek(timestampMillis: Long = System.currentTimeMillis()): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val labels = arrayOf("1_sun", "2_mon", "3_tue", "4_wed", "5_thu", "6_fri", "7_sat")
    return labels[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1]
}

/** 미래까지 남은 시간(분)을 저카디널리티 버킷 문자열로. */
fun scheduledOffsetBucket(nowMillis: Long, scheduledAtMillis: Long?): String {
    if (scheduledAtMillis == null) return "none"
    val diffMin = (scheduledAtMillis - nowMillis) / 60_000L
    return when {
        diffMin < 0 -> "past"
        diffMin < 60 -> "lt1h"
        diffMin < 180 -> "1to3h"
        diffMin < 720 -> "3to12h"
        diffMin < 1440 -> "12to24h"
        else -> "gt1d"
    }
}

/** 입력 길이를 저카디널리티 버킷 문자열로. */
/** AI 해석 시간 구간 */
fun aiLatencyBucket(millis: Long): String = when {
    millis < 300 -> "under_300ms"
    millis < 1_000 -> "300ms_1s"
    millis < 3_000 -> "1s_3s"
    else -> "over_3s"
}

fun inputLengthBucket(length: Int): String = when {
    length <= 5 -> "0to5"
    length <= 10 -> "6to10"
    length <= 20 -> "11to20"
    length <= 40 -> "21to40"
    else -> "gt40"
}

/** 개수를 저카디널리티 버킷 문자열로. */
fun countBucket(count: Int): String = when {
    count <= 0 -> "0"
    count <= 2 -> "1to2"
    count <= 5 -> "3to5"
    count <= 10 -> "6to10"
    else -> "gt10"
}
