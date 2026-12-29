package com.meatproxy.habittracker.features.agenda.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.Habit
import org.junit.Test

class AgendaGrouperTest {

    private fun entry(id: String, minutes: Int?, sortOrder: Int = 0) = AgendaItemUi(
        habit = Habit(id = id, name = id, dueMinutesOfDay = minutes, sortOrder = sortOrder),
        isCompleted = false,
        isFreeDay = false,
        isRelapse = false,
        currentValue = 0.0,
        checklistRows = emptyList(),
        effectiveMinutesOfDay = minutes,
    )

    @Test
    fun `groupByPeriod buckets and sorts Morning, Afternoon, Evening, and Anytime chronologically`() {
        val items = listOf(
            entry("anytime", null, sortOrder = 0),
            entry("evening", 20 * 60, sortOrder = 1),
            entry("morning_late", 9 * 60 + 30, sortOrder = 2),
            entry("morning_early", 7 * 60, sortOrder = 3),
            entry("afternoon", 14 * 60, sortOrder = 4),
        )

        val sections = AgendaGrouper.groupByPeriod(items)
        assertThat(sections.map { it.period }).containsExactly(
            AgendaPeriod.MORNING,
            AgendaPeriod.AFTERNOON,
            AgendaPeriod.EVENING,
            AgendaPeriod.UNSCHEDULED,
        ).inOrder()

        assertThat(sections[0].items.map { it.habit.id })
            .containsExactly("morning_early", "morning_late")
            .inOrder()
        assertThat(AgendaGrouper.formatMinutes(9 * 60 + 5)).isEqualTo("09:05")
    }
}
