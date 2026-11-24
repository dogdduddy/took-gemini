package com.dd.took.domain.ai

import com.dd.took.domain.later.LaterPlanItem
import com.dd.took.domain.later.LaterPlanRequest

/** AI 해석이 어디서 실행됐는지 */
enum class AiSource { ON_DEVICE, CLOUD }

/** 어떤 경로로 해석할지 */
enum class InferenceRoute {
    /** 온디바이스 모델을 먼저 쓰고, 없으면 클라우드로 넘어간다 */
    HYBRID,
    /** 클라우드 모델만 쓴다. 온디바이스 답을 다시 확인할 때와, 온디바이스 추론이 안 되는 백그라운드에서 쓴다 */
    CLOUD_ONLY,
}

/** 모델이 문장에서 뽑아 낸 할 일 하나 */
data class InterpretedItem(
    /** 할 일 내용. 입력한 언어 그대로 */
    val title: String,
    /** 파서가 이해하는 한국어 시간 표현. 시간 정보가 없으면 빈 문자열 */
    val timeExpression: String,
)

/**
 * 모델이 입력에서 뽑은 것. 한 문장에 할 일이 여러 개면 항목도 여러 개다.
 * 모델은 날짜를 계산하지 않는다. "언제"를 파서가 아는 한국어 표현으로 바꿔 줄 뿐이고,
 * 실제 시각 계산과 캘린더 조회는 기기 안의 took-parser가 한다.
 */
data class Interpretation(
    val items: List<InterpretedItem>,
    val source: AiSource,
) {
    constructor(title: String, timeExpression: String, source: AiSource) :
        this(listOf(InterpretedItem(title, timeExpression)), source)
}

/** 음성 녹음이나 이미지를 해석한 결과 */
data class MediaInterpretation(
    /** 음성이면 받아쓴 문장, 이미지면 모델이 한 줄로 적은 메모. 일정의 원문이 된다 */
    val text: String,
    val interpretation: Interpretation,
)

interface ScheduleInterpreter {
    /** 해석하지 못했거나(모델 없음, 오프라인, 오류) 그 경로를 쓸 수 없으면 null */
    suspend fun interpret(input: String, route: InferenceRoute = InferenceRoute.HYBRID): Interpretation?

    /**
     * 음성 녹음을 받아쓰고 해석한다. 온디바이스 모델은 음성을 받지 못해 항상 클라우드에서 처리한다.
     * 클라우드 AI가 꺼져 있거나 실패하면 null
     */
    suspend fun interpretAudio(audio: ByteArray, mimeType: String): MediaInterpretation?

    /**
     * 스크린샷 같은 이미지에서 일정을 읽어 낸다. 음성과 같이 클라우드에서 처리한다.
     * 클라우드 AI가 꺼져 있거나, 이미지에 일정이 없거나, 실패하면 null
     */
    suspend fun interpretImage(image: ByteArray, mimeType: String): MediaInterpretation?

    /**
     * "나중에"에 쌓인 일정들을 언제 하면 좋을지 제안받는다.
     * 여러 일정과 과거 기록을 함께 보고 판단해야 해서 클라우드 모델을 먼저 쓴다.
     * 화면이 떠 있을 때는 오프라인이면 온디바이스 모델로 넘어가고, 백그라운드에서는 클라우드만 쓴다.
     * 쓸 수 있는 모델이 없거나 실패하면 null
     */
    suspend fun planLater(request: LaterPlanRequest, inForeground: Boolean): List<LaterPlanItem>? = null
}
