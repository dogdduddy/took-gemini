package com.dd.took.billing

interface BetaConfig {
    val isActive: Boolean
    val gracePeriodDays: Long get() = BillingConstants.GRACE_PERIOD_DAYS
}

object BetaConfigImpl : BetaConfig {
    // Firebase Remote Config로 이전 시 이 값을 원격으로 제어
    override val isActive: Boolean = true
}
