package com.dd.took.domain.analytics

/**
 * Firebase Analytics 추상화. PII는 절대 전달하지 않는다.
 *
 * 수집 게이팅은 [setCollectionEnabled]로 SDK 레벨에서 처리하므로,
 * 개별 [logEvent] 호출 시점마다 동의 여부를 다시 검사할 필요는 없다.
 */
interface AnalyticsLogger {

    /** 이벤트 기록. 파라미터 값은 String / Long / Int / Boolean / Double 만 허용. */
    fun logEvent(name: String, params: Map<String, Any?> = emptyMap())

    /** 사용자 속성 설정. null이면 해당 속성 제거. */
    fun setUserProperty(name: String, value: String?)

    /** SDK 레벨 수집 on/off. 동의 플래그에 따라 호출. */
    fun setCollectionEnabled(enabled: Boolean)
}

/** 시각(epoch millis)에서 hour_of_day(0-23) 추출. */
fun hourOfDay(timestampMillis: Long = System.currentTimeMillis()): Int {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestampMillis }
    return cal.get(java.util.Calendar.HOUR_OF_DAY)
}

/** 시각(epoch millis)에서 day_of_week(1=일 ~ 7=토) 추출. */
fun dayOfWeek(timestampMillis: Long = System.currentTimeMillis()): Int {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestampMillis }
    return cal.get(java.util.Calendar.DAY_OF_WEEK)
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
