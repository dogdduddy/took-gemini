package com.dd.took.di

import com.dd.took.data.local.dao.LaterSuggestionDao
import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dd.took.data.local.TookDatabase
import com.dd.took.data.local.dao.LogDao
import com.dd.took.data.local.dao.PlusDao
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

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS daily_premium_preview_usage (
                date TEXT NOT NULL PRIMARY KEY,
                count INTEGER NOT NULL DEFAULT 0,
                last_used_at INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS plus_usage_stats_log (
                id TEXT NOT NULL PRIMARY KEY,
                event_type TEXT NOT NULL,
                expression TEXT,
                mapped_time TEXT,
                day_of_week INTEGER NOT NULL DEFAULT 0,
                timestamp INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN lead_offset_minutes INTEGER")
        db.execSQL("ALTER TABLE tasks ADD COLUMN duration_minutes INTEGER")
    }
}

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // "나중에" 정리 제안. Room이 만드는 테이블 정의와 똑같아야 한다
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `later_suggestions` (`task_id` INTEGER NOT NULL, " +
                "`time_expression` TEXT NOT NULL, `scheduled_at` INTEGER NOT NULL, `reason` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, `created_at` INTEGER NOT NULL, PRIMARY KEY(`task_id`))",
        )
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
            .addMigrations(
                MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
            )
            .build()

    @Provides
    fun provideTaskDao(db: TookDatabase): TaskDao = db.taskDao()

    @Provides
    fun provideLogDao(db: TookDatabase): LogDao = db.logDao()

    @Provides
    fun providePlusDao(db: TookDatabase): PlusDao = db.plusDao()

    @Provides
    fun provideLaterSuggestionDao(db: TookDatabase): LaterSuggestionDao = db.laterSuggestionDao()
}
