package com.dd.took.data.ai

import com.google.firebase.ai.annotations.Generable
import com.google.firebase.ai.annotations.Guide
import kotlinx.serialization.Serializable

/** 스크린샷 같은 이미지에서 읽어 낸 일정에 대한 구조화 출력 (클라우드 전용) */
@Serializable
@Generable(description = "The one event or to-do found in an image, written as a short note and split into what and when")
data class ImageScheduleIntent(
    @Guide(description = "One short line describing the event or to-do as a person would jot it down, in the language of the image. Empty string if the image has none")
    val note: String,
    @Guide(description = "What to do or attend, in the language of the image, without the time words")
    val title: String,
    @Guide(description = "When, as a short Korean time phrase built from the allowed forms. Empty string if the image shows no date or time")
    val timeExpression: String,
) {
    // KSP가 firebaseAISchema() 확장을 만들려면 빈 companion object가 필요하다
    companion object
}
