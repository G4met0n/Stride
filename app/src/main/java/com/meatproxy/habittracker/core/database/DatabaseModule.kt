package com.meatproxy.habittracker.core.database

import android.content.Context
import androidx.room.Room
import com.meatproxy.habittracker.core.database.dao.CategoryDao
import com.meatproxy.habittracker.core.database.dao.ChecklistDao
import com.meatproxy.habittracker.core.database.dao.HabitCompletionDao
import com.meatproxy.habittracker.core.database.dao.HabitDao
import com.meatproxy.habittracker.core.database.dao.JournalDao
import com.meatproxy.habittracker.core.database.dao.ReminderDao
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.core.domain.time.SystemDateProvider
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
    fun provideDatabase(@ApplicationContext context: Context): StrideDatabase =
        Room.databaseBuilder(
            context,
            StrideDatabase::class.java,
            StrideDatabase.DATABASE_NAME,
        )
            .addMigrations(
                StrideDatabase.MIGRATION_1_2,
                StrideDatabase.MIGRATION_2_3,
                StrideDatabase.MIGRATION_3_4,
                StrideDatabase.MIGRATION_4_5,
                StrideDatabase.MIGRATION_5_6,
                StrideDatabase.MIGRATION_6_7,
            )
            .build()

    @Provides
    fun provideHabitDao(db: StrideDatabase): HabitDao = db.habitDao()

    @Provides
    fun provideHabitCompletionDao(db: StrideDatabase): HabitCompletionDao = db.habitCompletionDao()

    @Provides
    fun provideChecklistDao(db: StrideDatabase): ChecklistDao = db.checklistDao()

    @Provides
    fun provideJournalDao(db: StrideDatabase): JournalDao = db.journalDao()

    @Provides
    fun provideCategoryDao(db: StrideDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideReminderDao(db: StrideDatabase): ReminderDao = db.reminderDao()

    @Provides
    fun provideProjectDao(db: StrideDatabase): com.meatproxy.habittracker.core.database.dao.ProjectDao = db.projectDao()

    @Provides
    fun provideTaskDao(db: StrideDatabase): com.meatproxy.habittracker.core.database.dao.TaskDao = db.taskDao()

    @Provides
    fun provideEntityTagDao(db: StrideDatabase): com.meatproxy.habittracker.core.database.dao.EntityTagDao = db.entityTagDao()

    @Provides
    fun provideSubItemDao(db: StrideDatabase): com.meatproxy.habittracker.core.database.dao.SubItemDao = db.subItemDao()

    @Provides
    fun provideFocusSessionDao(db: StrideDatabase): com.meatproxy.habittracker.core.database.dao.FocusSessionDao = db.focusSessionDao()

    @Provides
    @Singleton
    fun provideDateProvider(
        preferencesRepository: com.meatproxy.habittracker.core.datastore.UserPreferencesRepository,
    ): DateProvider = SystemDateProvider(
        rolloverHourProvider = { preferencesRepository.currentDayRolloverHour() },
    )
}
