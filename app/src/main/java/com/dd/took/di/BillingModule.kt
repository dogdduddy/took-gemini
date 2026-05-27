package com.dd.took.di

import com.dd.took.billing.BetaConfig
import com.dd.took.billing.BetaConfigImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BillingModule {

    @Provides
    @Singleton
    fun provideBetaConfig(): BetaConfig = BetaConfigImpl
}
