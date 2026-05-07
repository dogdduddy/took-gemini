package com.dd.took.di

import com.dd.took.BuildConfig
import com.dd.took.data.remote.api.TookApi
import com.dd.took.domain.model.LogEvent
import com.squareup.moshi.Moshi
import com.squareup.moshi.adapters.PolymorphicJsonAdapterFactory
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .add(
            PolymorphicJsonAdapterFactory.of(LogEvent::class.java, "type")
                .withSubtype(LogEvent.TaskCaptured::class.java, "TASK_CAPTURED")
                .withSubtype(LogEvent.TaskScheduled::class.java, "TASK_SCHEDULED")
                .withSubtype(LogEvent.TaskCompleted::class.java, "TASK_COMPLETED")
                .withSubtype(LogEvent.TaskDeleted::class.java, "TASK_DELETED")
                .withSubtype(LogEvent.BufferReviewed::class.java, "BUFFER_REVIEWED")
                .withSubtype(LogEvent.NagDismissed::class.java, "NAG_DISMISSED")
                .withSubtype(LogEvent.NagCompleted::class.java, "NAG_COMPLETED")
                .withSubtype(LogEvent.ParseFailure::class.java, "PARSE_FAILURE")
                .withSubtype(LogEvent.AppOpened::class.java, "APP_OPENED")
                .withSubtype(LogEvent.ScreenViewed::class.java, "SCREEN_VIEWED")
                .withSubtype(LogEvent.CalendarContextParsed::class.java, "CALENDAR_CONTEXT_PARSED")
        )
        .add(KotlinJsonAdapterFactory())
        .build()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
            )
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    @Provides
    @Singleton
    fun provideTookApi(retrofit: Retrofit): TookApi =
        retrofit.create(TookApi::class.java)
}
