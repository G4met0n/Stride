package com.meatproxy.habittracker.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.meatproxy.habittracker.core.database.dao.CategoryDao
import com.meatproxy.habittracker.core.database.dao.ChecklistDao
import com.meatproxy.habittracker.core.database.dao.HabitCompletionDao
import com.meatproxy.habittracker.core.database.dao.HabitDao
import com.meatproxy.habittracker.core.database.dao.JournalDao
import com.meatproxy.habittracker.core.database.dao.ReminderDao
import com.meatproxy.habittracker.core.database.entity.CategoryEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistCompletionEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistItemEntity
import com.meatproxy.habittracker.core.database.entity.HabitCategoryCrossRef
import com.meatproxy.habittracker.core.database.entity.HabitCompletionEntity
import com.meatproxy.habittracker.core.database.entity.HabitEntity
import com.meatproxy.habittracker.core.database.entity.HabitReminderEntity
import com.meatproxy.habittracker.core.database.entity.JournalEntryEntity
import com.meatproxy.habittracker.core.database.entity.JournalPhotoEntity

@Database(
    entities = [
        HabitEntity::class,
        HabitCompletionEntity::class,
        ChecklistItemEntity::class,
        ChecklistCompletionEntity::class,
        JournalEntryEntity::class,
        JournalPhotoEntity::class,
        CategoryEntity::class,
        HabitCategoryCrossRef::class,
        HabitReminderEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
@TypeConverters(StrideTypeConverters::class)
abstract class StrideDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitCompletionDao(): HabitCompletionDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun journalDao(): JournalDao
    abstract fun categoryDao(): CategoryDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        const val DATABASE_NAME = "stride_habits.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN target_mode TEXT NOT NULL DEFAULT 'AT_LEAST'")
                db.execSQL("ALTER TABLE habits ADD COLUMN ideal_tolerance REAL NOT NULL DEFAULT 0.5")
                db.execSQL("ALTER TABLE habits ADD COLUMN color_phase_mode TEXT NOT NULL DEFAULT 'AUTOMATIC'")
                db.execSQL("ALTER TABLE habits ADD COLUMN custom_color_stops_json TEXT NOT NULL DEFAULT '[]'")
            }
        }
    }
}
