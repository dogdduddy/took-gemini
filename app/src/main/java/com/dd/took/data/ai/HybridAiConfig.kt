package com.dd.took.data.ai

/** Firebase AI Logic 하이브리드 추론 공통 설정 */
object HybridAiConfig {
    /** 온디바이스 모델을 쓸 수 없을 때 넘어가는 클라우드 모델 (Gemini Developer API) */
    const val CLOUD_TEXT_MODEL = "gemini-3.5-flash-lite"
}
