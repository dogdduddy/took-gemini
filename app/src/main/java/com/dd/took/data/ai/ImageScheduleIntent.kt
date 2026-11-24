package com.dd.took.data.ai

import com.google.firebase.ai.annotations.Generable
import com.google.firebase.ai.annotations.Guide
import kotlinx.serialization.Serializable

/** 스크린샷 같은 이미지에서 읽어 낸 일정에 대한 구조화 출력 (클라우드 전용) */
@Serializable
@Generable(description = "The events or to-dos found in an image")
data class ImageScheduleIntent(
    @Guide(description = "One short line describing what the image is about, in the language of the image, the way a person would jot it down. Empty string if the image has no event or to-do")
    val note: String,
    @Guide(description = "The separate events or to-dos shown in the image, in order. Empty list if there are none", maxItems = 8)
    val items: List<ScheduleIntent>,
) {
    // KSP가 firebaseAISchema() 확장을 만들려면 빈 companion object가 필요하다
    companion object
}
