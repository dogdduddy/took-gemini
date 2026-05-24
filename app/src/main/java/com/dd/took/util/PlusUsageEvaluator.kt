package com.dd.took.util

object PlusUsageEvaluator {
    private val LIFESTYLE_KEYWORDS = listOf(
        "퇴근하고", "퇴근후", "퇴근 후",
        "출근하고", "출근전",
        "점심쯤", "점심때",
        "저녁쯤", "저녁때",
        "자기 전", "자기전",
        "일어나서", "기상 후", "기상후",
        "통근",
    )
    private val RECURRENCE_KEYWORDS = listOf("매주", "매일", "격주", "매달", "매월")

    fun isPlusFeatureInput(input: String): Boolean {
        return LIFESTYLE_KEYWORDS.any { input.contains(it) } ||
            RECURRENCE_KEYWORDS.any { input.contains(it) }
    }

    fun getMatchedLifestyleKeyword(input: String): String? {
        return LIFESTYLE_KEYWORDS.firstOrNull { input.contains(it) }
    }
}
