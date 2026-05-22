package com.dd.took.billing

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.dd.took.data.local.UserPreferences
import com.dd.took.domain.model.PricingResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

// BillingClient 8.x에서 queryPurchaseHistoryAsync 제거됨.
// 베타 구매 이력은 로컬 DataStore에서 관리.
@Singleton
class PricingResolver @Inject constructor(
    private val betaConfig: BetaConfig,
    private val userPreferences: UserPreferences,
) {

    suspend fun resolve(client: BillingClient): PricingResult {
        // 1. 활성 구독 조회
        val active = runCatching { queryActivePurchases(client) }.getOrDefault(emptyList())

        if (active.isNotEmpty()) return PricingResult.AlreadySubscribed

        // 2. 로컬에 저장된 마지막 베타 구매 시점으로 그레이스 판단
        val lastBetaFounderTimestamp = userPreferences.subscriptionStateStartMillis.first()
        val lastBetaSku = userPreferences.subscriptionStateSku.first()
        val hadBetaSub = lastBetaSku != null && BillingConstants.BETA_SKUS.contains(lastBetaSku)

        val useBeta = when {
            hadBetaSub && lastBetaFounderTimestamp > 0L -> {
                val estimatedExpiry = lastBetaFounderTimestamp + SUBSCRIPTION_PERIOD_MS
                System.currentTimeMillis() < estimatedExpiry + graceMs()
            }
            else -> betaConfig.isActive
        }

        val monthlyId = if (useBeta) BillingConstants.SKU_PLUS_MONTHLY_BETA else BillingConstants.SKU_PLUS_MONTHLY
        val yearlyId = if (useBeta) BillingConstants.SKU_PLUS_YEARLY_BETA else BillingConstants.SKU_PLUS_YEARLY

        val details = runCatching { fetchProductDetails(client, listOf(monthlyId, yearlyId)) }
            .getOrDefault(emptyMap())

        val trialOfferToken = details[yearlyId]
            ?.subscriptionOfferDetails
            ?.firstOrNull { offer ->
                offer.basePlanId == BillingConstants.BASE_PLAN_YEARLY_BETA &&
                    offer.offerId == BillingConstants.OFFER_FREE_TRIAL_7DAYS
            }
            ?.offerToken
            ?: details[yearlyId]?.subscriptionOfferDetails?.firstOrNull()?.offerToken

        return PricingResult.Offer(
            isBeta = useBeta,
            monthlyProductId = monthlyId,
            yearlyProductId = yearlyId,
            monthlyDetails = details[monthlyId],
            yearlyDetails = details[yearlyId],
            trialOfferToken = trialOfferToken,
        )
    }

    private suspend fun queryActivePurchases(client: BillingClient): List<String> {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        return suspendCancellableCoroutine { cont ->
            client.queryPurchasesAsync(params) { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    val productIds = purchases.flatMap { p: com.android.billingclient.api.Purchase ->
                        p.products
                    }
                    cont.resume(productIds)
                } else {
                    cont.resume(emptyList())
                }
            }
        }
    }

    suspend fun fetchProductDetails(
        client: BillingClient,
        productIds: List<String>,
    ): Map<String, ProductDetails> {
        val products = productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        return suspendCancellableCoroutine { cont ->
            client.queryProductDetailsAsync(params) { _, productDetailsResult ->
                val detailsMap = productDetailsResult.productDetailsList
                    ?.associateBy { it.productId } ?: emptyMap()
                cont.resume(detailsMap)
            }
        }
    }

    private fun graceMs() = TimeUnit.DAYS.toMillis(betaConfig.gracePeriodDays)

    companion object {
        private val SUBSCRIPTION_PERIOD_MS = TimeUnit.DAYS.toMillis(31)
    }
}
