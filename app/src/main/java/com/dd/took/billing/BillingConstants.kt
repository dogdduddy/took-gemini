package com.dd.took.billing

object BillingConstants {
    const val SKU_PLUS_MONTHLY_BETA = "took_plus_monthly_beta_v1"
    const val SKU_PLUS_YEARLY_BETA = "took_plus_yearly_beta_v1"

    const val SKU_PLUS_MONTHLY = "took_plus_monthly_v1"
    const val SKU_PLUS_YEARLY = "took_plus_yearly_v1"

    const val BASE_PLAN_MONTHLY_BETA = "monthly-beta"
    const val BASE_PLAN_YEARLY_BETA = "yearly-beta"
    const val OFFER_FREE_TRIAL_7DAYS = "free-trial-7days"

    const val GRACE_PERIOD_DAYS = 90L

    const val BETA_MONTHLY_PRICE_WON = 1_900
    const val BETA_YEARLY_PRICE_WON = 19_000
    const val REGULAR_MONTHLY_PRICE_WON = 2_900
    const val REGULAR_YEARLY_PRICE_WON = 29_000

    const val TRIAL_DAYS = 7L

    val ALL_PLUS_SKUS = listOf(
        SKU_PLUS_MONTHLY_BETA,
        SKU_PLUS_YEARLY_BETA,
        SKU_PLUS_MONTHLY,
        SKU_PLUS_YEARLY,
    )

    val BETA_SKUS = listOf(SKU_PLUS_MONTHLY_BETA, SKU_PLUS_YEARLY_BETA)
}
