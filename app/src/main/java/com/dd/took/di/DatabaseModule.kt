package com.dd.took.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dd.took.data.local.TookDatabase
import com.dd.took.data.local.dao.LogDao
import com.dd.took.data.local.dao.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN calendar_sync_status TEXT NOT NULL DEFAULT 'PENDING'")
        db.execSQL("ALTER TABLE tasks ADD COLUMN calendar_last_attempt_at INTEGER")
        db.execSQL("ALTER TABLE tasks ADD COLUMN calendar_retry_count INTEGER NOT NULL DEFAULT 0")
        // 기존 데이터: calendar_event_id 있으면 SYNCED, 없으면 DISABLED
        db.execSQL("""
            UPDATE tasks
            SET calendar_sync_status = CASE
                WHEN calendar_event_id IS NOT NULL THEN 'SYNCED'
                ELSE 'DISABLED'
            END
        """)
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN snooze_count INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE tasks ADD COLUMN last_snoozed_at INTEGER")
        db.execSQL("ALTER TABLE tasks ADD COLUMN snooze_until INTEGER")
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN recurrence_rule TEXT")
        db.execSQL("ALTER TABLE tasks ADD COLUMN recurrence_group_id TEXT")
    }
}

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
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()

    @Provides
    fun provideTaskDao(db: TookDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideLogDao(db: TookDatabase): LogDao = db.logDao()
}
