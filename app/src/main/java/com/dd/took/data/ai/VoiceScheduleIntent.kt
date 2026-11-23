package com.dd.took.data.ai

import com.google.firebase.ai.annotations.Generable
import com.google.firebase.ai.annotations.Guide
import kotlinx.serialization.Serializable

/** 음성 메모에 대한 구조화 출력 (클라우드 전용) */
@Serializable
@Generable(description = "A spoken to-do note, transcribed and split into what to do and when to do it")
data class VoiceScheduleIntent(
    @Guide(description = "The words spoken in the recording, in the language they were spoken. Empty string if there is no speech")
    val transcript: String,
    @Guide(description = "What to do, in the spoken language, without the time words")
    val title: String,
    @Guide(description = "When to do it, as a short Korean time phrase built from the allowed forms. Empty string if no time was said")
    val timeExpression: String,
) {
    // KSP가 firebaseAISchema() 확장을 만들려면 빈 companion object가 필요하다
    companion object
}
