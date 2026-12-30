package com.meatproxy.habittracker.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.meatproxy.habittracker.core.database.dao.CategoryDao
import com.meatproxy.habittracker.core.database.dao.ChecklistDao
import com.meatproxy.habittracker.core.database.dao.EntityTagDao
import com.meatproxy.habittracker.core.database.dao.FocusSessionDao
import com.meatproxy.habittracker.core.database.dao.HabitCompletionDao
import com.meatproxy.habittracker.core.database.dao.HabitDao
import com.meatproxy.habittracker.core.database.dao.JournalDao
import com.meatproxy.habittracker.core.database.dao.ProjectDao
import com.meatproxy.habittracker.core.database.dao.ReminderDao
import com.meatproxy.habittracker.core.database.dao.SubItemDao
import com.meatproxy.habittracker.core.database.dao.TaskDao
import com.meatproxy.habittracker.core.database.entity.CategoryEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistCompletionEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistItemEntity
import com.meatproxy.habittracker.core.database.entity.EntityTagCrossRef
import com.meatproxy.habittracker.core.database.entity.FocusSessionEntity
import com.meatproxy.habittracker.core.database.entity.HabitCategoryCrossRef
import com.meatproxy.habittracker.core.database.entity.HabitCompletionEntity
import com.meatproxy.habittracker.core.database.entity.HabitEntity
import com.meatproxy.habittracker.core.database.entity.HabitReminderEntity
import com.meatproxy.habittracker.core.database.entity.JournalEntryEntity
import com.meatproxy.habittracker.core.database.entity.JournalPhotoEntity
import com.meatproxy.habittracker.core.database.entity.ProjectEntity
import com.meatproxy.habittracker.core.database.entity.SubItemEntity
import com.meatproxy.habittracker.core.database.entity.TaskEntity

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
        ProjectEntity::class,
        TaskEntity::class,
        EntityTagCrossRef::class,
        SubItemEntity::class,
        FocusSessionEntity::class,
    ],
    version = 7,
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
    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao
    abstract fun entityTagDao(): EntityTagDao
    abstract fun subItemDao(): SubItemDao
    abstract fun focusSessionDao(): FocusSessionDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Additive columns on habits
                db.execSQL("ALTER TABLE habits ADD COLUMN project_id TEXT")
                db.execSQL("ALTER TABLE habits ADD COLUMN stretch_value REAL")
                db.execSQL("ALTER TABLE habits ADD COLUMN daily_cap REAL")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminder_urgency INTEGER NOT NULL DEFAULT 1")

                // 2. Projects (with optional parent_id for folders)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `projects` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `color_key` TEXT NOT NULL DEFAULT 'emerald',
                        `icon_type` TEXT NOT NULL DEFAULT 'VECTOR',
                        `icon_value` TEXT NOT NULL DEFAULT 'folder',
                        `parent_id` TEXT,
                        `is_archived` INTEGER NOT NULL DEFAULT 0,
                        `sort_order` INTEGER NOT NULL DEFAULT 0,
                        `created_at_epoch_ms` INTEGER NOT NULL,
                        `updated_at_epoch_ms` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`parent_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_parent_id` ON `projects` (`parent_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_is_archived_sort_order` ON `projects` (`is_archived`, `sort_order`)")

                // 3. Tasks
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tasks` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `notes` TEXT NOT NULL DEFAULT '',
                        `project_id` TEXT,
                        `priority` INTEGER NOT NULL DEFAULT 4,
                        `due_epoch_day` INTEGER,
                        `due_minutes_of_day` INTEGER,
                        `duration_minutes` INTEGER,
                        `status` TEXT NOT NULL DEFAULT 'OPEN',
                        `completed_at_epoch_ms` INTEGER,
                        `completed_epoch_day` INTEGER,
                        `recurrence_type` TEXT,
                        `recurrence_days_mask` INTEGER NOT NULL DEFAULT 127,
                        `recurrence_interval` INTEGER NOT NULL DEFAULT 1,
                        `recurrence_anchor` TEXT NOT NULL DEFAULT 'FIXED',
                        `reminder_urgency` INTEGER NOT NULL DEFAULT 1,
                        `sort_order` INTEGER NOT NULL DEFAULT 0,
                        `is_archived` INTEGER NOT NULL DEFAULT 0,
                        `created_at_epoch_ms` INTEGER NOT NULL,
                        `updated_at_epoch_ms` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_project_id` ON `tasks` (`project_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_due_epoch_day` ON `tasks` (`due_epoch_day`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_status_is_archived_sort_order` ON `tasks` (`status`, `is_archived`, `sort_order`)")

                // 4. Unified entity_tag_cross_ref (copy existing habit_category_cross_ref rows)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `entity_tag_cross_ref` (
                        `entity_type` TEXT NOT NULL,
                        `entity_id` TEXT NOT NULL,
                        `tag_id` TEXT NOT NULL,
                        PRIMARY KEY(`entity_type`, `entity_id`, `tag_id`),
                        FOREIGN KEY(`tag_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_entity_tag_cross_ref_tag_id` ON `entity_tag_cross_ref` (`tag_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_entity_tag_cross_ref_entity_type_entity_id` ON `entity_tag_cross_ref` (`entity_type`, `entity_id`)")
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `entity_tag_cross_ref` (`entity_type`, `entity_id`, `tag_id`)
                    SELECT 'HABIT', `habit_id`, `category_id` FROM `habit_category_cross_ref`
                    """.trimIndent(),
                )

                // 5. Shared sub_items (for tasks & generalized habit checklists)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sub_items` (
                        `id` TEXT NOT NULL,
                        `owner_type` TEXT NOT NULL,
                        `owner_id` TEXT NOT NULL,
                        `parent_sub_item_id` TEXT,
                        `title` TEXT NOT NULL,
                        `sort_order` INTEGER NOT NULL DEFAULT 0,
                        `due_minutes_of_day` INTEGER,
                        `is_completed` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`parent_sub_item_id`) REFERENCES `sub_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sub_items_owner_type_owner_id_sort_order` ON `sub_items` (`owner_type`, `owner_id`, `sort_order`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sub_items_parent_sub_item_id` ON `sub_items` (`parent_sub_item_id`)")

                // 6. Focus sessions
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_sessions` (
                        `id` TEXT NOT NULL,
                        `owner_type` TEXT,
                        `owner_id` TEXT,
                        `project_id` TEXT,
                        `mode` TEXT NOT NULL,
                        `started_at_epoch_ms` INTEGER NOT NULL,
                        `ended_at_epoch_ms` INTEGER NOT NULL,
                        `planned_seconds` INTEGER NOT NULL DEFAULT 0,
                        `elapsed_seconds` INTEGER NOT NULL DEFAULT 0,
                        `logical_epoch_day` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_logical_epoch_day` ON `focus_sessions` (`logical_epoch_day`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_project_id` ON `focus_sessions` (`project_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_owner_type_owner_id` ON `focus_sessions` (`owner_type`, `owner_id`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN timer_enabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habits ADD COLUMN timer_auto_log INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN require_exact_input INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN sync_checklist_with_completion INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN complete_when_value_logged INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
