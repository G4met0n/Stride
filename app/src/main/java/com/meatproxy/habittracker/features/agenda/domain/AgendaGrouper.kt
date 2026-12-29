package com.meatproxy.habittracker.features.agenda.domain

import com.meatproxy.habittracker.core.domain.model.ChecklistItem
import com.meatproxy.habittracker.core.domain.model.Habit

enum class AgendaPeriod(val title: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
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
    val checklistRows: List<AgendaChecklistRow>,
    val effectiveMinutesOfDay: Int?,
)

data class AgendaSection(
    val period: AgendaPeriod,
    val items: List<AgendaItemUi>,
)

/**
 * Pure-Kotlin chronological Agenda grouper (TickOff parity).
 * Orders habits by their due time (or earliest checklist item due time) into
 * Morning (00:00-11:59), Afternoon (12:00-16:59), Evening (17:00-23:59), and Anytime.
 */
object AgendaGrouper {

    fun periodForMinutes(minutesOfDay: Int?): AgendaPeriod = when {
        minutesOfDay == null -> AgendaPeriod.UNSCHEDULED
        minutesOfDay < 12 * 60 -> AgendaPeriod.MORNING
        minutesOfDay < 17 * 60 -> AgendaPeriod.AFTERNOON
        else -> AgendaPeriod.EVENING
    }

    fun formatMinutes(minutesOfDay: Int?): String? {
        if (minutesOfDay == null) return null
        val clamped = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    fun groupByPeriod(items: List<AgendaItemUi>): List<AgendaSection> {
        val grouped = items.groupBy { periodForMinutes(it.effectiveMinutesOfDay) }
        return AgendaPeriod.entries.mapNotNull { period ->
            val list = grouped[period]?.sortedWith(
                compareBy<AgendaItemUi> { it.effectiveMinutesOfDay ?: Int.MAX_VALUE }
                    .thenBy { it.habit.sortOrder },
            )
            if (list.isNullOrEmpty()) null else AgendaSection(period, list)
        }
    }
}
