package com.dd.took.data.ai

import com.google.firebase.ai.annotations.Generable
import com.google.firebase.ai.annotations.Guide
import kotlinx.serialization.Serializable

/** 모델이 내놓는 할 일 하나. 온디바이스(Gemini Nano)와 클라우드가 같은 스키마를 쓴다 */
@Serializable
@Generable(description = "One to-do: what to do and when to do it")
data class ScheduleIntent(
    @Guide(description = "What to do, copied from the note in its original language, without the time words")
    val title: String,
    @Guide(description = "When to do it, as a short Korean time phrase built from the allowed forms. Empty string if the note gives no time for this to-do")
    val timeExpression: String,
) {
    // KSP가 firebaseAISchema() 확장을 만들려면 빈 companion object가 필요하다
    companion object
}

/** 글로 쓴 메모에 대한 구조화 출력. 메모 하나에 할 일이 여러 개일 수 있다 */
@Serializable
@Generable(description = "The to-dos found in a note. Most notes contain exactly one")
data class ScheduleIntentList(
    @Guide(description = "The separate to-dos in the note, in the order they appear", minItems = 1, maxItems = 8)
    val items: List<ScheduleIntent>,
) {
    companion object
}
