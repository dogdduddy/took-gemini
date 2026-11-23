package com.dd.took.domain.ai

/** AI 해석이 어디서 실행됐는지 */
enum class AiSource { ON_DEVICE, CLOUD }

/**
 * 모델이 입력 문장에서 뽑은 것.
 * 모델은 날짜를 계산하지 않는다. "언제"를 파서가 아는 한국어 표현으로 바꿔 줄 뿐이고,
 * 실제 시각 계산과 캘린더 조회는 기기 안의 took-parser가 한다.
 */
data class Interpretation(
    /** 할 일 내용. 입력한 언어 그대로 */
    val title: String,
    /** 파서가 이해하는 한국어 시간 표현. 시간 정보가 없으면 빈 문자열 */
    val timeExpression: String,
    val source: AiSource,
)

interface ScheduleInterpreter {
    /** 해석하지 못했거나(모델 없음, 오프라인, 오류) AI가 꺼져 있으면 null */
    suspend fun interpret(input: String): Interpretation?
}
