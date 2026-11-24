package com.dd.took.di

import com.dd.took.data.repository.LaterPlanRepositoryImpl
import com.dd.took.domain.later.LaterPlanRepository
import com.dd.took.data.ai.FirebaseScheduleInterpreter
import com.dd.took.data.analytics.FirebaseAnalyticsLogger
import com.dd.took.data.repository.FirestoreParserAnalyticsRepositoryImpl
import com.dd.took.data.repository.LogRepositoryImpl
import com.dd.took.data.repository.PlusSubscriptionRepositoryImpl
import com.dd.took.data.repository.PremiumEntitlementRepositoryImpl
import com.dd.took.data.repository.TaskRepositoryImpl
import com.dd.took.domain.ai.ScheduleInterpreter
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.repository.LogRepository
import com.dd.took.domain.repository.ParserAnalyticsRepository
import com.dd.took.domain.repository.PlusSubscriptionRepository
import com.dd.took.domain.repository.PremiumEntitlementRepository
import com.dd.took.domain.repository.TaskRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindLogRepository(impl: LogRepositoryImpl): LogRepository

    @Binds
    @Singleton
    abstract fun bindScheduleInterpreter(impl: FirebaseScheduleInterpreter): ScheduleInterpreter

    @Binds
    @Singleton
    abstract fun bindPremiumEntitlementRepository(
        impl: PremiumEntitlementRepositoryImpl,
    ): PremiumEntitlementRepository

    @Binds
    @Singleton
    abstract fun bindParserAnalyticsRepository(
        impl: FirestoreParserAnalyticsRepositoryImpl,
    ): ParserAnalyticsRepository

    @Binds
    @Singleton
    abstract fun bindPlusSubscriptionRepository(
        impl: PlusSubscriptionRepositoryImpl,
    ): PlusSubscriptionRepository

    @Binds
    @Singleton
    abstract fun bindLaterPlanRepository(impl: LaterPlanRepositoryImpl): LaterPlanRepository

    @Binds
    @Singleton
    abstract fun bindAnalyticsLogger(
        impl: FirebaseAnalyticsLogger,
    ): AnalyticsLogger
}
