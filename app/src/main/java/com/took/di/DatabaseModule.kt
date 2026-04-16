package com.took.di

import android.content.Context
import androidx.room.Room
import com.took.data.local.TookDatabase
import com.took.data.local.dao.LogDao
import com.took.data.local.dao.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TookDatabase =
        Room.databaseBuilder(
            context,
            TookDatabase::class.java,
            "took.db",
        ).build()

    @Provides
    fun provideTaskDao(db: TookDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideLogDao(db: TookDatabase): LogDao = db.logDao()
}
