package com.dd.took.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.dd.took.data.local.converter.Converters
import com.dd.took.data.local.dao.LogDao
import com.dd.took.data.local.dao.TaskDao
import com.dd.took.data.local.entity.LogEntity
import com.dd.took.data.local.entity.TaskEntity

@Database(
    entities = [TaskEntity::class, LogEntity::class],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class TookDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun logDao(): LogDao
}
