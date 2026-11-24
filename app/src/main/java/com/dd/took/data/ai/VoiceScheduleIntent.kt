package com.dd.took.data.ai

import com.google.firebase.ai.annotations.Generable
import com.google.firebase.ai.annotations.Guide
import kotlinx.serialization.Serializable

/** 음성 메모에 대한 구조화 출력 (클라우드 전용). 한 번에 여러 할 일을 말할 수 있다 */
@Serializable
@Generable(description = "A spoken note, transcribed and split into its to-dos")
data class VoiceScheduleIntent(
    @Guide(description = "The words spoken in the recording, in the language they were spoken. Empty string if there is no speech")
    val transcript: String,
    @Guide(description = "The separate to-dos that were said, in order. Empty list if there is no speech", maxItems = 8)
    val items: List<ScheduleIntent>,
) {
    // KSP가 firebaseAISchema() 확장을 만들려면 빈 companion object가 필요하다
    companion object
}
