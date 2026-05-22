package com.dd.took.domain.model

import com.android.billingclient.api.ProductDetails

data class SubscriptionState(
    val activeSku: String? = null,
    val startMillis: Long = 0L,
    val nextBillingMillis: Long = 0L,
    val isBetaFounder: Boolean = false,
) {
    val isActive: Boolean get() = activeSku != null
}

data class TrialState(
    val startTimestampMillis: Long = 0L,
    val d3DismissedAt: Long = 0L,
    val d1DismissedAt: Long = 0L,
) {
    val isActive: Boolean get() = startTimestampMillis > 0L
    val endTimestampMillis: Long get() = startTimestampMillis + TRIAL_DAYS_MS

    fun daysRemaining(nowMillis: Long): Long {
        if (!isActive) return 0L
        return maxOf(0L, (endTimestampMillis - nowMillis) / MS_PER_DAY)
    }

    companion object {
        private const val TRIAL_DAYS_MS = 7L * 24 * 60 * 60 * 1000
        private const val MS_PER_DAY = 24L * 60 * 60 * 1000
    }
}

enum class TrialCardType { D3, D1 }

data class UsageStatsResult(
    val lifestyleKeywordConversions7Days: Int = 0,
    val recurringEventCount: Int = 0,
    val calendarSyncCount: Int = 0,
    val timeParsingAccuracy: Float = 0f,
    val dailyUsageCounts: Map<Int, Int> = emptyMap(), // DayOfWeek.value -> count
    val topExpression: String? = null,
    val topExpressionMappedTime: String? = null,
)

data class ActiveSubscriptionInfo(
    val productId: String,
    val purchaseToken: String,
    val purchaseTimeMillis: Long,
)

data class SubscriptionHistoryInfo(
    val productId: String,
    val purchaseTimeMillis: Long,
)

sealed class PricingResult {
    data class Offer(
        val isBeta: Boolean,
        val monthlyProductId: String,
        val yearlyProductId: String,
        val monthlyDetails: ProductDetails?,
        val yearlyDetails: ProductDetails?,
        val trialOfferToken: String?,
    ) : PricingResult()

    data object AlreadySubscribed : PricingResult()
    data class LoadError(val message: String) : PricingResult()
}

enum class PlusUsageEventType {
    LIFESTYLE_KEYWORD_CONVERTED,
    RECURRING_EVENT_ADDED,
    CALENDAR_SYNCED,
    TIME_PARSED_SUCCESS,
    TIME_PARSED_FAIL,
}
