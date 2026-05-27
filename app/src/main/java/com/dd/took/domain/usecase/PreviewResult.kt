package com.dd.took.domain.usecase

import com.dd.tookparser.PlusFeature
import com.dd.tookparser.TimeParseResult

sealed class PreviewResult {
    data object Empty : PreviewResult()

    data class Parsed(
        val rawInput: String,
        val parseResult: TimeParseResult,
        val isPremium: Boolean,
        val triggeredPlusFeatures: Set<PlusFeature>,
    ) : PreviewResult() {
        /** 무료 유저 + Plus 기능 트리거 시 true */
        val needsPlusPreview: Boolean
            get() = !isPremium && triggeredPlusFeatures.isNotEmpty()
    }
}
