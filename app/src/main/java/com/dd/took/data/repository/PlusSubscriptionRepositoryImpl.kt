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
import com.android.billingclient.api.QueryPurchasesParams
import com.dd.took.billing.BillingConstants
import com.dd.took.billing.BetaConfig
import com.dd.took.billing.PricingResolver
import com.dd.took.data.local.UserPreferences
import com.dd.took.data.local.dao.PlusDao
import com.dd.took.data.local.entity.DailyPremiumPreviewUsageEntity
import com.dd.took.data.local.entity.PlusUsageStatsEntity
import com.dd.took.di.ApplicationScope
import com.dd.took.domain.model.ActiveSubscriptionInfo
import com.dd.took.domain.model.PlusUsageEventType
import com.dd.took.domain.model.PricingResult
import com.dd.took.domain.model.SubscriptionHistoryInfo
import com.dd.took.domain.model.SubscriptionState
import com.dd.took.domain.model.TrialCardType
import com.dd.took.domain.model.TrialState
import com.dd.took.domain.model.UsageStatsResult
import com.dd.took.domain.repository.PlusSubscriptionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class PlusSubscriptionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferences: UserPreferences,
    private val plusDao: PlusDao,
    private val pricingResolver: PricingResolver,
    private val betaConfig: BetaConfig,
    @ApplicationScope private val externalScope: CoroutineScope,
) : PlusSubscriptionRepository {

    private val connecting = AtomicBoolean(false)
    private var billingClient: BillingClient? = null

    override val isBetaFounder: Flow<Boolean> = userPreferences.isBetaFounder

    override val subscriptionState: Flow<SubscriptionState> = combine(
        userPreferences.subscriptionStateSku,
        userPreferences.subscriptionStateStartMillis,
        userPreferences.subscriptionStateNextBillingMillis,
        userPreferences.isBetaFounder,
    ) { sku, start, nextBilling, isFounder ->
        SubscriptionState(
            activeSku = sku,
            startMillis = start,
            nextBillingMillis = nextBilling,
            isBetaFounder = isFounder,
        )
    }

    override suspend fun resolvePricing(): PricingResult {
        val client = runCatching { ensureConnected() }.getOrElse {
            return PricingResult.LoadError("결제 서비스에 연결할 수 없어요.")
        }
        return runCatching { pricingResolver.resolve(client) }.getOrElse {
            PricingResult.LoadError(it.message ?: "가격 정보를 불러올 수 없어요.")
        }
    }

    override suspend fun launchSubscription(
        activity: Activity,
        productId: String,
        offerToken: String,
    ): BillingResult {
        val client = ensureConnected()

        // 최신 ProductDetails 조회
        val details = runCatching {
            pricingResolver.fetchProductDetails(client, listOf(productId))
        }.getOrDefault(emptyMap())

        val productDetails = details[productId]
            ?: return billingResult(BillingClient.BillingResponseCode.ITEM_UNAVAILABLE, "상품 정보를 찾을 수 없어요.")

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        return client.launchBillingFlow(activity, flowParams)
    }

    override suspend fun queryActiveSubscriptions(): List<ActiveSubscriptionInfo> {
        val client = ensureConnected()
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        return suspendCancellableCoroutine { cont ->
            client.queryPurchasesAsync(params) { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    val infos = purchases
                        .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                        .flatMap { p: Purchase ->
                            p.products.map { productId ->
                                ActiveSubscriptionInfo(
                                    productId = productId,
                                    purchaseToken = p.purchaseToken,
                                    purchaseTimeMillis = p.purchaseTime,
                                )
                            }
                        }
                    cont.resume(infos)
                } else {
                    cont.resume(emptyList())
                }
            }
        }
    }

    // BillingClient 8.x에서 queryPurchaseHistoryAsync 제거됨.
    // 로컬 DataStore에 저장된 마지막 구독 상태를 기반으로 반환.
    override suspend fun querySubscriptionHistory(): List<SubscriptionHistoryInfo> {
        val sku = userPreferences.subscriptionStateSku.first()
        val startMillis = userPreferences.subscriptionStateStartMillis.first()
        return if (sku != null && startMillis > 0L) {
            listOf(SubscriptionHistoryInfo(productId = sku, purchaseTimeMillis = startMillis))
        } else {
            emptyList()
        }
    }

    override suspend fun getTrialState(): TrialState {
        return TrialState(
            startTimestampMillis = userPreferences.plusTrialStartTimestamp.first(),
            d3DismissedAt = userPreferences.plusTrialD3DismissedAt.first(),
            d1DismissedAt = userPreferences.plusTrialD1DismissedAt.first(),
        )
    }

    override suspend fun startTrial(startTimestampMillis: Long) {
        userPreferences.recordTrialStart(startTimestampMillis)
    }

    override suspend fun dismissTrialCard(type: TrialCardType) {
        when (type) {
            TrialCardType.D3 -> userPreferences.dismissTrialCard(d3 = true)
            TrialCardType.D1 -> userPreferences.dismissTrialCard(d1 = true)
        }
    }

    override suspend fun getTodayPreviewCount(): Int {
        val today = todayKst()
        return plusDao.getUsageForDate(today)?.count ?: 0
    }

    override suspend fun incrementAndGetPreviewCount(): Int {
        val today = todayKst()
        val now = System.currentTimeMillis()
        val existing = plusDao.getUsageForDate(today)
        val newCount = (existing?.count ?: 0) + 1
        plusDao.upsertDailyUsage(
            DailyPremiumPreviewUsageEntity(
                date = today,
                count = newCount,
                lastUsedAt = now,
            ),
        )
        return newCount
    }

    override suspend fun recordPlusUsageEvent(
        type: PlusUsageEventType,
        expression: String?,
        mappedTime: String?,
    ) {
        val now = Instant.now()
        val dow = now.atZone(ZoneId.systemDefault()).dayOfWeek.value
        plusDao.insertUsageEvent(
            PlusUsageStatsEntity(
                eventType = type.name,
                expression = expression,
                mappedTime = mappedTime,
                dayOfWeek = dow,
                timestamp = now.toEpochMilli(),
            ),
        )
    }

    override suspend fun getUsageStats(days: Int): UsageStatsResult {
        val sinceMillis = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days.toLong())

        val conversions = plusDao.countEventsSince(
            PlusUsageEventType.LIFESTYLE_KEYWORD_CONVERTED.name,
            sinceMillis,
        )
        val recurring = plusDao.countEventsSince(
            PlusUsageEventType.RECURRING_EVENT_ADDED.name,
            sinceMillis,
        )
        val calendarSync = plusDao.countEventsSince(
            PlusUsageEventType.CALENDAR_SYNCED.name,
            sinceMillis,
        )

        val parseSuccess = plusDao.countTimeParseSuccessSince(sinceMillis)
        val parseTotal = plusDao.countTimeParseTotalSince(sinceMillis)
        val accuracy = if (parseTotal > 0) parseSuccess.toFloat() / parseTotal else 0f

        val dailyCounts = plusDao.getDailyUsageCountsSince(sinceMillis)
            .associate { it.day_of_week to it.cnt }

        val topExpr = plusDao.getTopExpression(sinceMillis)

        return UsageStatsResult(
            lifestyleKeywordConversions7Days = conversions,
            recurringEventCount = recurring,
            calendarSyncCount = calendarSync,
            timeParsingAccuracy = accuracy,
            dailyUsageCounts = dailyCounts,
            topExpression = topExpr?.expression,
            topExpressionMappedTime = null,
        )
    }

    // --- Billing Client 관리 ---

    private fun createBillingClient(): BillingClient {
        val pendingPurchasesParams = PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts()
            .build()
        return BillingClient.newBuilder(context)
            .setListener { billingResult, purchases ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                    externalScope.launch { handlePurchases(purchases) }
                }
            }
            .enablePendingPurchases(pendingPurchasesParams)
            .build()
    }

    private suspend fun ensureConnected(): BillingClient {
        val existing = billingClient
        if (existing?.isReady == true) return existing

        val client = existing ?: createBillingClient().also { billingClient = it }
        if (connecting.compareAndSet(false, true)) {
            try {
                val result = suspendCancellableCoroutine { cont ->
                    client.startConnection(object : BillingClientStateListener {
                        override fun onBillingSetupFinished(result: BillingResult) {
                            cont.resume(result)
                        }

                        override fun onBillingServiceDisconnected() {
                            connecting.set(false)
                        }
                    })
                }
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    throw Exception("Billing setup failed: ${result.debugMessage}")
                }
            } finally {
                connecting.set(false)
            }
        } else {
            while (!client.isReady && connecting.get()) {
                delay(50)
            }
        }

        if (!client.isReady) throw Exception("Billing service disconnected")
        return client
    }

    private suspend fun handlePurchases(purchases: List<Purchase>) {
        val plusPurchase = purchases.firstOrNull { purchase ->
            purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                purchase.products.any { BillingConstants.ALL_PLUS_SKUS.contains(it) }
        } ?: return

        if (!plusPurchase.isAcknowledged) {
            acknowledgeIfNeeded(plusPurchase)
        }

        val purchasedSku = plusPurchase.products.firstOrNull { BillingConstants.ALL_PLUS_SKUS.contains(it) } ?: return
        val isBeta = BillingConstants.BETA_SKUS.contains(purchasedSku)

        if (isBeta) {
            userPreferences.setIsBetaFounder(true)
        }

        // 체험 시작 기록
        val trialStart = userPreferences.plusTrialStartTimestamp.first()
        if (trialStart == 0L) {
            userPreferences.recordTrialStart(System.currentTimeMillis())
        }

        userPreferences.saveSubscriptionState(
            sku = purchasedSku,
            startMillis = plusPurchase.purchaseTime,
            nextBillingMillis = 0L, // Play Store에서 직접 제공하지 않음; UI에서 "계정 설정 확인" 안내
        )
    }

    private suspend fun acknowledgeIfNeeded(purchase: Purchase): BillingResult {
        val client = ensureConnected()
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        return suspendCancellableCoroutine { cont ->
            client.acknowledgePurchase(params) { cont.resume(it) }
        }
    }

    private fun billingResult(responseCode: Int, debugMessage: String): BillingResult =
        BillingResult.newBuilder()
            .setResponseCode(responseCode)
            .setDebugMessage(debugMessage)
            .build()

    private fun todayKst(): String {
        val kst = ZoneId.of("Asia/Seoul")
        return LocalDate.now(kst).format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
}
