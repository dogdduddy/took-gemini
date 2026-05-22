package com.dd.took.domain.repository

import android.app.Activity
import com.android.billingclient.api.BillingResult
import com.dd.took.domain.model.ActiveSubscriptionInfo
import com.dd.took.domain.model.PlusUsageEventType
import com.dd.took.domain.model.PricingResult
import com.dd.took.domain.model.SubscriptionHistoryInfo
import com.dd.took.domain.model.SubscriptionState
import com.dd.took.domain.model.TrialCardType
import com.dd.took.domain.model.TrialState
import com.dd.took.domain.model.UsageStatsResult
import kotlinx.coroutines.flow.Flow

interface PlusSubscriptionRepository {

    val subscriptionState: Flow<SubscriptionState>
    val isBetaFounder: Flow<Boolean>

    suspend fun resolvePricing(): PricingResult

    suspend fun launchSubscription(
        activity: Activity,
        productId: String,
        offerToken: String,
    ): BillingResult

    suspend fun queryActiveSubscriptions(): List<ActiveSubscriptionInfo>
    suspend fun querySubscriptionHistory(): List<SubscriptionHistoryInfo>

    suspend fun getTrialState(): TrialState
    suspend fun startTrial(startTimestampMillis: Long)
    suspend fun dismissTrialCard(type: TrialCardType)

    suspend fun getTodayPreviewCount(): Int

    suspend fun incrementAndGetPreviewCount(): Int

    suspend fun recordPlusUsageEvent(
        type: PlusUsageEventType,
        expression: String? = null,
        mappedTime: String? = null,
    )

    suspend fun getUsageStats(days: Int = 7): UsageStatsResult
}
