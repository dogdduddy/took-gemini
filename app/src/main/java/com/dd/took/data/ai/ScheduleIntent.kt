package com.dd.took.data.ai

import com.google.firebase.ai.annotations.Generable
import com.google.firebase.ai.annotations.Guide
import kotlinx.serialization.Serializable

/** 모델이 내놓는 구조화 출력. 온디바이스(Gemini Nano)와 클라우드가 같은 스키마를 쓴다 */
@Serializable
@Generable(description = "A to-do note split into what to do and when to do it")
data class ScheduleIntent(
    @Guide(description = "What to do, copied from the note in its original language, without the time words")
    val title: String,
    @Guide(description = "When to do it, as a short Korean time phrase built from the allowed forms. Empty string if the note has no time")
    val timeExpression: String,
) {
    // KSP가 firebaseAISchema() 확장을 만들려면 빈 companion object가 필요하다
    companion object
}
