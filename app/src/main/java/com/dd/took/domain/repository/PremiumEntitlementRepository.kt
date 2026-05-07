package com.dd.took.domain.repository

import android.app.Activity
import com.android.billingclient.api.BillingResult
import kotlinx.coroutines.flow.Flow

interface PremiumEntitlementRepository {
    val isPremium: Flow<Boolean>

    suspend fun isPremiumNow(): Boolean
    suspend fun refreshPurchases()
    suspend fun launchPurchase(activity: Activity): BillingResult
}
