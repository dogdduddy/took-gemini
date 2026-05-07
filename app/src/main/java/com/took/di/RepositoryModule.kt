package com.took.di

import com.took.data.repository.LlmParserRepositoryImpl
import com.took.data.repository.LogRepositoryImpl
import com.took.data.repository.PremiumEntitlementRepositoryImpl
import com.took.data.repository.TaskRepositoryImpl
import com.took.domain.repository.LlmParserRepository
import com.took.domain.repository.LogRepository
import com.took.domain.repository.PremiumEntitlementRepository
import com.took.domain.repository.TaskRepository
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
    abstract fun bindLlmParserRepository(impl: LlmParserRepositoryImpl): LlmParserRepository

    @Binds
    @Singleton
    abstract fun bindPremiumEntitlementRepository(
        impl: PremiumEntitlementRepositoryImpl,
    ): PremiumEntitlementRepository
}
