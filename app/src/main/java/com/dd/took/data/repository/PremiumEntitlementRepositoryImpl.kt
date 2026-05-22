package com.dd.took.data.repository

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryProductDetailsResult
import com.android.billingclient.api.QueryPurchasesParams
import com.dd.took.BuildConfig
import com.dd.took.billing.BillingConstants
import com.dd.took.data.local.UserPreferences
import com.dd.took.di.ApplicationScope
import com.dd.took.domain.repository.PremiumEntitlementRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class PremiumEntitlementRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferences: UserPreferences,
    @ApplicationScope private val externalScope: CoroutineScope,
) : PremiumEntitlementRepository {

    private val _isPremium = MutableStateFlow(BuildConfig.PREMIUM_DEBUG_UNLOCK)
    override val isPremium: Flow<Boolean> = _isPremium

    private val connecting = AtomicBoolean(false)
    private var billingClient: BillingClient? = null
    private var hasActiveBillingSubscription = false
    private var hasDeveloperGoogleAccount = false

    init {
        if (BuildConfig.PREMIUM_DEBUG_UNLOCK) {
            _isPremium.value = true
        } else {
            externalScope.launch {
                userPreferences.settings.collect { settings ->
                    hasDeveloperGoogleAccount = settings.calendarAccountSub.isDeveloperGoogleAccount()
                    publishEntitlement()
                }
            }
            externalScope.launch {
                val cache = userPreferences.premiumPurchaseCache.first()
                hasActiveBillingSubscription =
                    cache.productId == BuildConfig.PREMIUM_SUBSCRIPTION_PRODUCT_ID &&
                    cache.purchaseToken != null
                publishEntitlement()
            }
        }
    }

    override suspend fun isPremiumNow(): Boolean {
        if (BuildConfig.PREMIUM_DEBUG_UNLOCK) return true
        if (userPreferences.settings.first().calendarAccountSub.isDeveloperGoogleAccount()) return true
        return _isPremium.value
    }

    override suspend fun refreshPurchases() {
        if (BuildConfig.PREMIUM_DEBUG_UNLOCK) {
            _isPremium.value = true
            return
        }
        if (userPreferences.settings.first().calendarAccountSub.isDeveloperGoogleAccount()) {
            hasDeveloperGoogleAccount = true
            publishEntitlement()
            return
        }

        val client = ensureConnected()
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .includeSuspendedSubscriptions(true)
            .build()

        val (billingResult, purchases) = suspendCancellableCoroutine { continuation ->
            client.queryPurchasesAsync(params) { result, purchaseList ->
                continuation.resume(result to purchaseList)
            }
        }

        if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            hasActiveBillingSubscription = false
            publishEntitlement()
            return
        }

        handlePurchases(purchases)
    }

    override suspend fun launchPurchase(activity: Activity): BillingResult {
        if (BuildConfig.PREMIUM_DEBUG_UNLOCK) {
            _isPremium.value = true
            return billingResult(
                BillingClient.BillingResponseCode.OK,
                "Debug build premium unlock is active.",
            )
        }
        if (isPremiumNow()) {
            return billingResult(
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED,
                "Premium entitlement is already active.",
            )
        }

        val client = ensureConnected()
        val (billingResult, productDetailsResult) = querySubscriptionProduct(client)
        if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return billingResult
        }

        val productDetails = productDetailsResult.productDetailsList.firstOrNull()
            ?: return billingResult(
                BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
                "Premium subscription product was not found.",
            )
        val offerToken = productDetails.subscriptionOfferDetails?.firstOrNull()?.offerToken
            ?: return billingResult(
                BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
                "Premium subscription offer was not found.",
            )

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(offerToken)
            .build()
        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        return client.launchBillingFlow(activity, billingFlowParams)
    }

    private suspend fun querySubscriptionProduct(
        client: BillingClient,
    ): Pair<BillingResult, QueryProductDetailsResult> {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(BuildConfig.PREMIUM_SUBSCRIPTION_PRODUCT_ID)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()

        return suspendCancellableCoroutine { continuation ->
            client.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
                continuation.resume(billingResult to productDetailsResult)
            }
        }
    }

    private suspend fun ensureConnected(): BillingClient {
        val existing = billingClient
        if (existing?.isReady == true) return existing

        val client = existing ?: createBillingClient().also { billingClient = it }
        if (connecting.compareAndSet(false, true)) {
            try {
                val result = suspendCancellableCoroutine { continuation ->
                    client.startConnection(object : BillingClientStateListener {
                        override fun onBillingSetupFinished(billingResult: BillingResult) {
                            continuation.resume(billingResult)
                        }

                        override fun onBillingServiceDisconnected() {
                            connecting.set(false)
                        }
                    })
                }
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    throw BillingUnavailableException(result)
                }
            } finally {
                connecting.set(false)
            }
        } else {
            while (!client.isReady && connecting.get()) {
                delay(50)
            }
        }

        if (!client.isReady) {
            throw BillingUnavailableException(
                billingResult(
                    BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
                    "Billing service is disconnected.",
                ),
            )
        }
        return client
    }

    private fun createBillingClient(): BillingClient {
        val pendingPurchasesParams = PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts()
            .build()
        return BillingClient.newBuilder(context)
            .setListener { billingResult, purchases ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                    externalScope.launch { handlePurchases(purchases) }
                } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
                    externalScope.launch { runCatching { refreshPurchases() } }
                }
            }
            .enablePendingPurchases(pendingPurchasesParams)
            .build()
    }

    private suspend fun handlePurchases(purchases: List<Purchase>) {
    val activePurchase = purchases.firstOrNull { it.grantsPremiumEntitlement() }
        if (activePurchase == null) {
            hasActiveBillingSubscription = false
            userPreferences.clearPremiumPurchaseCache()
            publishEntitlement()
            return
        }

        if (!activePurchase.isAcknowledged) {
            acknowledgePurchase(activePurchase)
        }
        userPreferences.cachePremiumPurchase(
            purchaseToken = activePurchase.purchaseToken,
            productId = BuildConfig.PREMIUM_SUBSCRIPTION_PRODUCT_ID,
            checkedAtMillis = System.currentTimeMillis(),
        )
        hasActiveBillingSubscription = true
        publishEntitlement()
    }

    private suspend fun acknowledgePurchase(purchase: Purchase): BillingResult {
        val client = ensureConnected()
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        return suspendCancellableCoroutine { continuation ->
            client.acknowledgePurchase(params) { billingResult ->
                continuation.resume(billingResult)
            }
        }
    }

    private fun Purchase.grantsPremiumEntitlement(): Boolean {
        if (purchaseState != Purchase.PurchaseState.PURCHASED || isSuspended) return false
        // 기존 SKU + Plus 베타/정가 SKU 모두 엔타이틀먼트 인정
        return products.contains(BuildConfig.PREMIUM_SUBSCRIPTION_PRODUCT_ID) ||
            products.any { BillingConstants.ALL_PLUS_SKUS.contains(it) }
    }

    private fun String?.isDeveloperGoogleAccount(): Boolean {
        return !isNullOrBlank() &&
            BuildConfig.DEVELOPER_GOOGLE_SUB
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .contains(this)
    }

    private fun publishEntitlement() {
        _isPremium.value = hasDeveloperGoogleAccount || hasActiveBillingSubscription
    }

    private fun billingResult(responseCode: Int, debugMessage: String): BillingResult {
        return BillingResult.newBuilder()
            .setResponseCode(responseCode)
            .setDebugMessage(debugMessage)
            .build()
    }

    private class BillingUnavailableException(val billingResult: BillingResult) : Exception()
}
