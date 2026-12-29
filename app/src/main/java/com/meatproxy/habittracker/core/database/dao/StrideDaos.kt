package com.meatproxy.habittracker.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.meatproxy.habittracker.core.database.entity.CategoryEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistCompletionEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistItemEntity
import com.meatproxy.habittracker.core.database.entity.HabitCategoryCrossRef
import com.meatproxy.habittracker.core.database.entity.HabitCompletionEntity
import com.meatproxy.habittracker.core.database.entity.HabitEntity
import com.meatproxy.habittracker.core.database.entity.HabitReminderEntity
import com.meatproxy.habittracker.core.database.entity.JournalEntryEntity
import com.meatproxy.habittracker.core.database.entity.JournalPhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE is_archived = 0 ORDER BY sort_order ASC, created_at_epoch_ms ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE is_archived = 1 ORDER BY updated_at_epoch_ms DESC")
    fun observeArchivedHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sort_order ASC")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :habitId")
    fun observeHabitById(habitId: String): Flow<HabitEntity?>

    @Query("SELECT * FROM habits WHERE id = :habitId")
    suspend fun getHabitById(habitId: String): HabitEntity?

    @Upsert
    suspend fun upsertHabit(habit: HabitEntity)

    @Upsert
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("UPDATE habits SET sort_order = :sortOrder, updated_at_epoch_ms = :updatedAt WHERE id = :habitId")
    suspend fun updateSortOrder(habitId: String, sortOrder: Int, updatedAt: Long)

    @Query("UPDATE habits SET is_archived = :archived, updated_at_epoch_ms = :updatedAt WHERE id = :habitId")
    suspend fun setArchived(habitId: String, archived: Boolean, updatedAt: Long)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()
}

@Dao
interface HabitCompletionDao {
    @Query("SELECT * FROM habit_completions WHERE habit_id = :habitId ORDER BY epoch_day ASC")
    fun observeCompletionsForHabit(habitId: String): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions ORDER BY epoch_day ASC")
    fun observeAllCompletions(): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions WHERE epoch_day BETWEEN :startEpochDay AND :endEpochDay ORDER BY epoch_day ASC")
    fun observeCompletionsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions WHERE habit_id = :habitId AND epoch_day = :epochDay LIMIT 1")
    suspend fun getCompletion(habitId: String, epochDay: Long): HabitCompletionEntity?

    @Query("SELECT MIN(epoch_day) FROM habit_completions WHERE habit_id = :habitId")
    suspend fun getEarliestCompletionEpochDay(habitId: String): Long?

    @Query("SELECT * FROM habit_completions WHERE habit_id = :habitId ORDER BY epoch_day ASC")
    suspend fun getCompletionsForHabit(habitId: String): List<HabitCompletionEntity>

    @Query("SELECT * FROM habit_completions ORDER BY epoch_day ASC")
    suspend fun getAllCompletions(): List<HabitCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: HabitCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletions(completions: List<HabitCompletionEntity>)

    @Query("DELETE FROM habit_completions WHERE habit_id = :habitId AND epoch_day = :epochDay")
    suspend fun deleteCompletion(habitId: String, epochDay: Long)

    @Query("DELETE FROM habit_completions WHERE habit_id = :habitId")
    suspend fun deleteCompletionsForHabit(habitId: String)

    @Query("DELETE FROM habit_completions")
    suspend fun deleteAllCompletions()
}

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM habit_checklist_items WHERE habit_id = :habitId ORDER BY sort_order ASC")
    fun observeItemsForHabit(habitId: String): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM habit_checklist_items WHERE habit_id = :habitId ORDER BY sort_order ASC")
    suspend fun getItemsForHabit(habitId: String): List<ChecklistItemEntity>

    @Query("SELECT * FROM habit_checklist_items WHERE id = :itemId LIMIT 1")
    suspend fun getItemById(itemId: String): ChecklistItemEntity?

    @Query("SELECT * FROM habit_checklist_items ORDER BY sort_order ASC")
    fun observeAllItems(): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM habit_checklist_items ORDER BY sort_order ASC")
    suspend fun getAllItems(): List<ChecklistItemEntity>

    @Upsert
    suspend fun upsertItem(item: ChecklistItemEntity)

    @Upsert
    suspend fun upsertItems(items: List<ChecklistItemEntity>)

    @Query("DELETE FROM habit_checklist_items WHERE id = :itemId")
    suspend fun deleteItem(itemId: String)

    @Query("SELECT * FROM habit_checklist_completions WHERE epoch_day = :epochDay")
    fun observeCompletionsForDay(epochDay: Long): Flow<List<ChecklistCompletionEntity>>

    @Query("SELECT * FROM habit_checklist_completions WHERE epoch_day = :epochDay")
    suspend fun getCompletionsForDay(epochDay: Long): List<ChecklistCompletionEntity>

    @Query(
        """
        SELECT c.* FROM habit_checklist_completions c
        INNER JOIN habit_checklist_items i ON i.id = c.checklist_item_id
        WHERE i.habit_id = :habitId
        """,
    )
    fun observeCompletionsForHabit(habitId: String): Flow<List<ChecklistCompletionEntity>>

    @Query("SELECT * FROM habit_checklist_completions")
    suspend fun getAllChecklistCompletions(): List<ChecklistCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: ChecklistCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletions(completions: List<ChecklistCompletionEntity>)
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries WHERE habit_id = :habitId ORDER BY epoch_day DESC, created_at_epoch_ms DESC")
    fun observeEntriesForHabit(habitId: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY epoch_day DESC, created_at_epoch_ms DESC")
    fun observeAllEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY epoch_day DESC")
    suspend fun getAllEntries(): List<JournalEntryEntity>

    @Upsert
    suspend fun upsertEntry(entry: JournalEntryEntity)

    @Upsert
    suspend fun upsertEntries(entries: List<JournalEntryEntity>)

    @Query("DELETE FROM journal_entries WHERE id = :entryId")
    suspend fun deleteEntry(entryId: String)

    @Query("SELECT * FROM journal_photos WHERE journal_entry_id = :entryId ORDER BY sort_order ASC")
    fun observePhotosForEntry(entryId: String): Flow<List<JournalPhotoEntity>>

    @Query("SELECT * FROM journal_photos ORDER BY sort_order ASC")
    fun observeAllPhotos(): Flow<List<JournalPhotoEntity>>

    @Query("SELECT * FROM journal_photos ORDER BY sort_order ASC")
    suspend fun getAllPhotos(): List<JournalPhotoEntity>

    @Upsert
    suspend fun upsertPhotos(photos: List<JournalPhotoEntity>)

    @Query("DELETE FROM journal_photos WHERE id = :photoId")
    suspend fun deletePhoto(photoId: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sort_order ASC, name ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sort_order ASC")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Upsert
    suspend fun upsertCategory(category: CategoryEntity)

    @Upsert
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategory(categoryId: String)

    @Query("SELECT * FROM habit_category_cross_ref")
    fun observeAllCrossRefs(): Flow<List<HabitCategoryCrossRef>>

    @Query("SELECT * FROM habit_category_cross_ref")
    suspend fun getAllCrossRefs(): List<HabitCategoryCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCrossRefs(refs: List<HabitCategoryCrossRef>)

    @Query("DELETE FROM habit_category_cross_ref WHERE habit_id = :habitId")
    suspend fun clearCategoriesForHabit(habitId: String)

    @Transaction
    suspend fun replaceCategoriesForHabit(habitId: String, categoryIds: List<String>) {
        clearCategoriesForHabit(habitId)
        if (categoryIds.isNotEmpty()) {
            upsertCrossRefs(categoryIds.map { HabitCategoryCrossRef(habitId, it) })
        }
    }
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM habit_reminders WHERE habit_id = :habitId ORDER BY minutes_of_day ASC")
    fun observeRemindersForHabit(habitId: String): Flow<List<HabitReminderEntity>>

    @Query("SELECT * FROM habit_reminders WHERE is_enabled = 1")
    suspend fun getEnabledReminders(): List<HabitReminderEntity>

    @Query("SELECT * FROM habit_reminders")
    suspend fun getAllReminders(): List<HabitReminderEntity>

    @Upsert
    suspend fun upsertReminder(reminder: HabitReminderEntity)

    @Upsert
    suspend fun upsertReminders(reminders: List<HabitReminderEntity>)

    @Query("DELETE FROM habit_reminders WHERE id = :reminderId")
    suspend fun deleteReminder(reminderId: String)
}
