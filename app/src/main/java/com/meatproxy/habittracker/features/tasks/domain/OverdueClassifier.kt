package com.meatproxy.habittracker.features.tasks.domain

import com.meatproxy.habittracker.core.domain.model.TaskItem
import java.time.LocalDate

data class TaskBuckets<T>(
    val overdue: List<T>,
    val today: List<T>,
    val upcoming: List<T>,
    val unscheduled: List<T>,
    val completed: List<T>,
)

/**
 * Pure-Kotlin classifier partitioning tasks into Overdue, Today, Upcoming, Unscheduled, and Completed
 * relative to the single LogicalDay [today].
 */
object OverdueClassifier {

    fun <T> classify(
        items: List<T>,
        today: LocalDate,
        taskOf: (T) -> TaskItem,
    ): TaskBuckets<T> {
        val todayEpoch = today.toEpochDay()
        val overdue = mutableListOf<T>()
        val dueToday = mutableListOf<T>()
        val upcoming = mutableListOf<T>()
        val unscheduled = mutableListOf<T>()
        val completed = mutableListOf<T>()

        for (item in items) {
            val task = taskOf(item)
            when {
                task.isDone -> completed += item
                task.dueEpochDay == null -> unscheduled += item
                task.dueEpochDay < todayEpoch -> overdue += item
                task.dueEpochDay == todayEpoch -> dueToday += item
                else -> upcoming += item
            }
        }

        return TaskBuckets(
            overdue = overdue.sortedWith(
                compareBy<T> { taskOf(it).dueEpochDay ?: Long.MAX_VALUE }
                    .thenBy { taskOf(it).priority.level },
            ),
            today = dueToday,
            upcoming = upcoming.sortedWith(
                compareBy<T> { taskOf(it).dueEpochDay ?: Long.MAX_VALUE }
                    .thenBy { taskOf(it).priority.level },
            ),
            unscheduled = unscheduled,
            completed = completed,
        )
    }
}
