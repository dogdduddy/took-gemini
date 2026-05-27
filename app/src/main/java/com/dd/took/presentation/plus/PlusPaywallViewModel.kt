package com.dd.took.presentation.plus

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.dd.took.billing.BillingConstants
import com.dd.took.data.local.UserPreferences
import com.dd.took.domain.model.PricingResult
import com.dd.took.domain.model.SubscriptionState
import com.dd.took.domain.model.TrialCardType
import com.dd.took.domain.model.TrialState
import com.dd.took.domain.model.UsageStatsResult
import com.dd.took.domain.repository.PlusSubscriptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import javax.inject.Inject

data class PlusPaywallUiState(
    val isLoading: Boolean = true,
    val pricingResult: PricingResult? = null,
    val selectedPlan: PlusPlan = PlusPlan.YEARLY,
    val isPurchaseInProgress: Boolean = false,
    val errorMessage: String? = null,
    val isBeta: Boolean = true,
    // 월간 가격 문자열 (Play Store에서 받아오거나 fallback)
    val monthlyPriceDisplay: String = "₩1,900",
    val yearlyPriceDisplay: String = "₩19,000",
    val monthlyOriginalPrice: String = "₩2,900",
    val yearlyOriginalPrice: String = "₩29,000",
    val monthlyPerMonthDisplay: String = "₩1,583",
)

data class PlusCelebrationUiState(
    val subscriptionState: SubscriptionState = SubscriptionState(),
    val isBetaFounder: Boolean = false,
    val billingCycleLabel: String = "",
    val nextBillingDateLabel: String = "",
    val priceDisplay: String = "",
)

data class TrialCardUiState(
    val trialState: TrialState = TrialState(),
    val daysRemaining: Long = 0L,
    val usageStats: UsageStatsResult = UsageStatsResult(),
    val showD3Card: Boolean = false,
    val showD1Card: Boolean = false,
)

data class DailyPreviewUiState(
    val todayCount: Int = 0,
    val maxCount: Int = 3,
    val hasExceededLimit: Boolean = false,
)

data class PlusCardsState(
    val showPromoCard: Boolean = false,
)

enum class PlusPlan { MONTHLY, YEARLY }

@HiltViewModel
class PlusPaywallViewModel @Inject constructor(
    private val plusSubscriptionRepository: PlusSubscriptionRepository,
    private val userPreferences: UserPreferences,
) : ViewModel() {

    private val _paywallState = MutableStateFlow(PlusPaywallUiState())
    val paywallState: StateFlow<PlusPaywallUiState> = _paywallState

    private val _celebrationState = MutableStateFlow(PlusCelebrationUiState())
    val celebrationState: StateFlow<PlusCelebrationUiState> = _celebrationState

    private val _trialCardState = MutableStateFlow(TrialCardUiState())
    val trialCardState: StateFlow<TrialCardUiState> = _trialCardState

    private val _dailyPreviewState = MutableStateFlow(DailyPreviewUiState())
    val dailyPreviewState: StateFlow<DailyPreviewUiState> = _dailyPreviewState

    private val _plusCardsState = MutableStateFlow(PlusCardsState())
    val plusCardsState: StateFlow<PlusCardsState> = _plusCardsState

    private val _purchaseSuccessEvent = MutableSharedFlow<Unit>()
    val purchaseSuccessEvent: SharedFlow<Unit> = _purchaseSuccessEvent.asSharedFlow()

    private var wasActive: Boolean = false

    init {
        loadPaywall()
        observeSubscriptionState()
        loadTrialCardState()
        loadDailyPreviewState()
    }

    fun loadPaywall() {
        viewModelScope.launch {
            _paywallState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = plusSubscriptionRepository.resolvePricing()) {
                is PricingResult.Offer -> {
                    val monthlyDisplay = result.monthlyDetails?.extractMonthlyPrice()
                        ?: krwFormat(if (result.isBeta) BillingConstants.BETA_MONTHLY_PRICE_WON else BillingConstants.REGULAR_MONTHLY_PRICE_WON)
                    val yearlyDisplay = result.yearlyDetails?.extractYearlyPrice()
                        ?: krwFormat(if (result.isBeta) BillingConstants.BETA_YEARLY_PRICE_WON else BillingConstants.REGULAR_YEARLY_PRICE_WON)
                    val monthlyPerMonth = result.yearlyDetails?.extractPerMonthPrice()
                        ?: krwFormat(if (result.isBeta) 1_583 else 2_416)

                    _paywallState.update {
                        it.copy(
                            isLoading = false,
                            pricingResult = result,
                            isBeta = result.isBeta,
                            monthlyPriceDisplay = monthlyDisplay,
                            yearlyPriceDisplay = yearlyDisplay,
                            monthlyOriginalPrice = krwFormat(BillingConstants.REGULAR_MONTHLY_PRICE_WON),
                            yearlyOriginalPrice = krwFormat(BillingConstants.REGULAR_YEARLY_PRICE_WON),
                            monthlyPerMonthDisplay = monthlyPerMonth,
                        )
                    }
                }
                is PricingResult.AlreadySubscribed -> {
                    _paywallState.update { it.copy(isLoading = false, errorMessage = "이미 Plus를 구독 중이에요.") }
                }
                is PricingResult.LoadError -> {
                    _paywallState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun selectPlan(plan: PlusPlan) {
        _paywallState.update { it.copy(selectedPlan = plan) }
    }

    fun launchPurchase(activity: Activity) {
        val state = _paywallState.value
        val offer = state.pricingResult as? PricingResult.Offer ?: return
        val productId = if (state.selectedPlan == PlusPlan.YEARLY) offer.yearlyProductId else offer.monthlyProductId

        // 선택된 플랜에 맞는 offer token 결정
        val details = if (state.selectedPlan == PlusPlan.YEARLY) offer.yearlyDetails else offer.monthlyDetails
        val offerToken = offer.trialOfferToken.takeIf { state.selectedPlan == PlusPlan.YEARLY }
            ?: details?.subscriptionOfferDetails?.firstOrNull()?.offerToken
            ?: return

        viewModelScope.launch {
            _paywallState.update { it.copy(isPurchaseInProgress = true) }
            val result = plusSubscriptionRepository.launchSubscription(activity, productId, offerToken)
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    // 구매 완료는 BillingClient 콜백으로 처리됨
                }
                BillingClient.BillingResponseCode.USER_CANCELED -> {
                    // 취소는 조용히 처리
                }
                else -> {
                    _paywallState.update { it.copy(errorMessage = "결제 중 오류가 발생했어요. 다시 시도해 주세요.") }
                }
            }
            _paywallState.update { it.copy(isPurchaseInProgress = false) }
        }
    }

    private fun observeSubscriptionState() {
        viewModelScope.launch {
            plusSubscriptionRepository.subscriptionState.collect { state ->
                // 구독 비활성 → 활성으로 전환 시 purchaseSuccessEvent 발행
                if (state.isActive && !wasActive) {
                    _purchaseSuccessEvent.emit(Unit)
                }
                wasActive = state.isActive

                if (state.isActive) {
                    val isBeta = BillingConstants.BETA_SKUS.contains(state.activeSku)
                    val priceDisplay = if (isBeta) {
                        krwFormat(BillingConstants.BETA_MONTHLY_PRICE_WON) + "/월"
                    } else {
                        krwFormat(BillingConstants.REGULAR_MONTHLY_PRICE_WON) + "/월"
                    }
                    _celebrationState.update {
                        it.copy(
                            subscriptionState = state,
                            isBetaFounder = state.isBetaFounder,
                            billingCycleLabel = if (state.activeSku?.contains("yearly") == true) "연간" else "월간",
                            priceDisplay = priceDisplay,
                        )
                    }
                }
            }
        }
    }

    fun loadTrialCardState() {
        viewModelScope.launch {
            val trialState = plusSubscriptionRepository.getTrialState()
            if (!trialState.isActive) return@launch

            val now = System.currentTimeMillis()
            val daysRemaining = trialState.daysRemaining(now)
            val stats = plusSubscriptionRepository.getUsageStats(7)

            val showD1 = daysRemaining <= 1 && trialState.d1DismissedAt == 0L
            val showD3 = daysRemaining <= 3 && !showD1 && trialState.d3DismissedAt == 0L

            _trialCardState.update {
                it.copy(
                    trialState = trialState,
                    daysRemaining = daysRemaining,
                    usageStats = stats,
                    showD3Card = showD3,
                    showD1Card = showD1,
                )
            }
        }
    }

    fun dismissTrialCard(type: TrialCardType) {
        viewModelScope.launch {
            plusSubscriptionRepository.dismissTrialCard(type)
            _trialCardState.update {
                it.copy(
                    showD3Card = false,
                    showD1Card = false,
                )
            }
        }
    }

    fun loadDailyPreviewState() {
        viewModelScope.launch {
            val count = plusSubscriptionRepository.getTodayPreviewCount()
            _dailyPreviewState.update {
                it.copy(
                    todayCount = count,
                    hasExceededLimit = count >= DAILY_MAX,
                )
            }
        }
    }

    suspend fun consumePreview(): Boolean {
        val count = plusSubscriptionRepository.incrementAndGetPreviewCount()
        _dailyPreviewState.update {
            it.copy(
                todayCount = count,
                hasExceededLimit = count >= DAILY_MAX,
            )
        }
        return count <= DAILY_MAX
    }

    fun loadPromoCardState() {
        viewModelScope.launch {
            val subscriptionState = plusSubscriptionRepository.subscriptionState.first()
            val isPremium = subscriptionState.isActive
            val trialState = plusSubscriptionRepository.getTrialState()
            val dismissedAt = userPreferences.promoCardDismissedAt.first()
            val now = System.currentTimeMillis()
            val sevenDaysMs = 7L * 24 * 60 * 60 * 1000
            val shouldShow = !isPremium &&
                trialState.startTimestampMillis == 0L &&
                (dismissedAt == 0L || now - dismissedAt > sevenDaysMs)
            _plusCardsState.update { it.copy(showPromoCard = shouldShow) }
        }
    }

    fun dismissPromoCard() {
        viewModelScope.launch {
            userPreferences.dismissPromoCard()
            _plusCardsState.update { it.copy(showPromoCard = false) }
        }
    }

    fun clearError() {
        _paywallState.update { it.copy(errorMessage = null) }
    }

    private fun ProductDetails.extractMonthlyPrice(): String? {
        return subscriptionOfferDetails?.firstOrNull()
            ?.pricingPhases?.pricingPhaseList
            ?.lastOrNull()
            ?.formattedPrice
    }

    private fun ProductDetails.extractYearlyPrice(): String? {
        return subscriptionOfferDetails?.firstOrNull()
            ?.pricingPhases?.pricingPhaseList
            ?.lastOrNull()
            ?.formattedPrice
    }

    private fun ProductDetails.extractPerMonthPrice(): String? {
        val yearlyPrice = subscriptionOfferDetails?.firstOrNull()
            ?.pricingPhases?.pricingPhaseList
            ?.lastOrNull()
            ?.priceAmountMicros ?: return null
        val perMonth = yearlyPrice / 12 / 1_000_000
        return krwFormat(perMonth.toInt())
    }

    companion object {
        const val DAILY_MAX = 3

        fun krwFormat(amount: Int): String {
            return NumberFormat.getCurrencyInstance(Locale.KOREA).format(amount)
        }
    }
}
