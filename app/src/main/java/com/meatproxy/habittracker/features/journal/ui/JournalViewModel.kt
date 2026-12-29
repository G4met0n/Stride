package com.meatproxy.habittracker.features.journal.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.JournalEntry
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.journal.data.JournalRepository
import com.meatproxy.habittracker.features.journal.domain.MilestoneDetector
import com.meatproxy.habittracker.features.journal.domain.StreakMilestoneEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

sealed interface TimelineFeedItem {
    val sortEpochDay: Long
    val sortTimestamp: Long
    val key: String

    data class EntryCard(
        val entry: JournalEntry,
        val habit: Habit?,
    ) : TimelineFeedItem {
        override val sortEpochDay: Long get() = entry.epochDay
        override val sortTimestamp: Long get() = entry.createdAtEpochMs
        override val key: String get() = "entry-${entry.id}"
    }

    data class MilestoneCard(
        val event: StreakMilestoneEvent,
    ) : TimelineFeedItem {
        override val sortEpochDay: Long get() = event.epochDay
        override val sortTimestamp: Long get() = Long.MAX_VALUE
        override val key: String get() = "milestone-${event.habit.id}-${event.epochDay}-${event.milestoneDays}"
    }
}

data class JournalTimelineUiState(
    val habits: List<Habit> = emptyList(),
    val selectedHabitId: String? = null,
    val feedItems: List<TimelineFeedItem> = emptyList(),
    val todayEpochDay: Long = 0L,
)

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val journalRepository: JournalRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val selectedHabitId = MutableStateFlow<String?>(null)
    private val today = dateProvider.today()

    val uiState: StateFlow<JournalTimelineUiState> = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeCompletionsInRange(today.minusDays(400).toEpochDay(), today.toEpochDay()),
        journalRepository.observeAllEntries(),
        preferencesRepository.preferences,
        selectedHabitId,
    ) { habits, completions, entries, prefs, filterHabitId ->
        val currentToday = dateProvider.today()
        val habitMap = habits.associateBy { it.id }
        val completionsByHabit = completions.groupBy { it.habitId }

        val filteredEntries = if (filterHabitId == null) entries else entries.filter { it.habitId == filterHabitId }
        val entryCards = filteredEntries.map { TimelineFeedItem.EntryCard(it, habitMap[it.habitId]) }

        val milestoneHabits = if (filterHabitId == null) habits else habits.filter { it.id == filterHabitId }
        val milestoneCards = milestoneHabits.flatMap { habit ->
            MilestoneDetector.detectMilestones(
                habit = habit,
                completions = completionsByHabit[habit.id].orEmpty(),
                today = currentToday,
                firstDayOfWeek = prefs.firstDayOfWeek,
            ).map { TimelineFeedItem.MilestoneCard(it) }
        }

        val merged = (entryCards + milestoneCards).sortedWith(
            compareByDescending<TimelineFeedItem> { it.sortEpochDay }
                .thenByDescending { it.sortTimestamp },
        )

        JournalTimelineUiState(
            habits = habits,
            selectedHabitId = filterHabitId,
            feedItems = merged,
            todayEpochDay = currentToday.toEpochDay(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = JournalTimelineUiState(todayEpochDay = dateProvider.today().toEpochDay()),
    )

    fun selectHabitFilter(habitId: String?) {
        selectedHabitId.value = habitId
    }

    fun createEntry(
        habitId: String,
        epochDay: Long,
        noteMarkdown: String,
        moodTag: String?,
        photoUris: List<Uri>,
    ) {
        if (noteMarkdown.isBlank() && photoUris.isEmpty()) return
        viewModelScope.launch {
            journalRepository.createEntry(habitId, epochDay, noteMarkdown, moodTag, photoUris)
        }
    }

    fun deleteEntry(entry: JournalEntry) {
        viewModelScope.launch {
            journalRepository.deleteEntry(entry)
        }
    }

    fun thumbnailFile(fileName: String): File = journalRepository.thumbnailFile(fileName)
    fun fullFile(fileName: String): File = journalRepository.fullFile(fileName)
}
