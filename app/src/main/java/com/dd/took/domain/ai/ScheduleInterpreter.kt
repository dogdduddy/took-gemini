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

/** 음성 녹음이나 이미지를 해석한 결과 */
data class MediaInterpretation(
    /** 음성이면 받아쓴 문장, 이미지면 모델이 한 줄로 적은 메모. 일정의 원문이 된다 */
    val text: String,
    val interpretation: Interpretation,
)

interface ScheduleInterpreter {
    /** 해석하지 못했거나(모델 없음, 오프라인, 오류) AI가 꺼져 있으면 null */
    suspend fun interpret(input: String): Interpretation?

    /**
     * 음성 녹음을 받아쓰고 해석한다. 온디바이스 모델은 음성을 받지 못해 항상 클라우드에서 처리한다.
     * 클라우드 AI가 꺼져 있거나 실패하면 null
     */
    suspend fun interpretAudio(audio: ByteArray, mimeType: String): MediaInterpretation?

    /**
     * 스크린샷 같은 이미지에서 일정 하나를 읽어 낸다. 음성과 같이 클라우드에서 처리한다.
     * 클라우드 AI가 꺼져 있거나, 이미지에 일정이 없거나, 실패하면 null
     */
    suspend fun interpretImage(image: ByteArray, mimeType: String): MediaInterpretation?
}
