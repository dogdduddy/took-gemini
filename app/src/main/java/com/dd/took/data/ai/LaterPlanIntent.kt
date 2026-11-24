package com.dd.took.data.ai

import com.google.firebase.ai.annotations.Generable
import com.google.firebase.ai.annotations.Guide
import kotlinx.serialization.Serializable

/** "나중에" 일정 하나에 대한 모델의 시간 제안 */
@Serializable
@Generable(description = "A suggested time for one task from the Later list")
data class LaterPlanSuggestionIntent(
    @Guide(description = "The number of the task in the list, starting at 1")
    val taskNumber: Int,
    @Guide(description = "When to do it, as a short Korean time phrase built from the allowed forms")
    val timeExpression: String,
    @Guide(description = "One short sentence explaining why this time, in the requested language")
    val reason: String,
) {
    // KSP가 firebaseAISchema() 확장을 만들려면 빈 companion object가 필요하다
    companion object
}

@Serializable
@Generable(description = "Suggested times for the tasks in the Later list")
data class LaterPlanIntent(
    @Guide(description = "One suggestion per task. Leave a task out if no time can be suggested for it", maxItems = 10)
    val suggestions: List<LaterPlanSuggestionIntent>,
) {
    companion object
}
