package com.meatproxy.habittracker.features.agenda.domain

import com.meatproxy.habittracker.core.domain.model.ChecklistItem
import com.meatproxy.habittracker.core.domain.model.Habit

enum class AgendaPeriod(val title: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    NIGHT("Night"),
    UNSCHEDULED("Anytime"),
}

data class AgendaChecklistRow(
    val item: ChecklistItem,
    val isCompleted: Boolean,
)

data class AgendaItemUi(
    val habit: Habit,
    val isCompleted: Boolean,
    val isFreeDay: Boolean,
    val isRelapse: Boolean,
    val currentValue: Double,
    val hasLoggedCompletion: Boolean = false,
    val checklistRows: List<AgendaChecklistRow>,
    val effectiveMinutesOfDay: Int?,
    val tags: List<com.meatproxy.habittracker.core.domain.model.Category> = emptyList(),
)

data class AgendaSection(
    val period: AgendaPeriod,
    val items: List<AgendaItemUi>,
)

/**
 * Pure-Kotlin chronological Agenda grouper (TickOff parity).
 * Orders habits by their due time (or earliest checklist item due time) into
 * Morning, Afternoon, Evening, Night, and Anytime using the user's configured [AgendaTimePresets].
 */
object AgendaGrouper {

    fun periodForMinutes(
        minutesOfDay: Int?,
        presets: com.meatproxy.habittracker.core.domain.model.AgendaTimePresets =
            com.meatproxy.habittracker.core.domain.model.AgendaTimePresets(),
    ): AgendaPeriod = when {
        minutesOfDay == null -> AgendaPeriod.UNSCHEDULED
        minutesOfDay < presets.afternoonMinutes -> AgendaPeriod.MORNING
        minutesOfDay < presets.eveningMinutes -> AgendaPeriod.AFTERNOON
        minutesOfDay < presets.nightMinutes -> AgendaPeriod.EVENING
        else -> AgendaPeriod.NIGHT
    }

    fun formatMinutes(minutesOfDay: Int?): String? {
        if (minutesOfDay == null) return null
        val clamped = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    fun groupByPeriod(
        items: List<AgendaItemUi>,
        presets: com.meatproxy.habittracker.core.domain.model.AgendaTimePresets =
            com.meatproxy.habittracker.core.domain.model.AgendaTimePresets(),
    ): List<AgendaSection> {
        val grouped = items.groupBy { periodForMinutes(it.effectiveMinutesOfDay, presets) }
        return AgendaPeriod.entries.mapNotNull { period ->
            val list = grouped[period]?.sortedWith(
                compareBy<AgendaItemUi> { it.effectiveMinutesOfDay ?: Int.MAX_VALUE }
                    .thenBy { it.habit.sortOrder },
            )
            if (list.isNullOrEmpty()) null else AgendaSection(period, list)
        }
    }
}
