package com.dd.took.domain.model

enum class TaskStatus {
    BUFFERED,
    SCHEDULED,
    COMPLETED,
    DELETED,
}

enum class ParserType {
    LOCAL,
    /** 예전 서버 폴백 자리. 새로 쓰지 않지만 저장된 일정에 남아 있을 수 있다 */
    LLM_FALLBACK,
    MANUAL,
    /** Firebase AI Logic 온디바이스 모델(Gemini Nano)이 해석 */
    AI_ON_DEVICE,
    /** Firebase AI Logic 클라우드 모델(Gemini)이 해석 */
    AI_CLOUD,
}
