package com.meatproxy.habittracker.features.tasks.domain

import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskPriority

enum class TaskGroupBy(val label: String) {
    NONE("Flat"),
    PRIORITY("Priority"),
    TAG("Tag"),
    TIME_OF_DAY("Time"),
}

enum class TaskSortBy(val label: String) {
    PRIORITY("Priority"),
    DUE_DATE("Due Date"),
    TITLE("Name"),
}

data class TaskGroupSection<T>(
    val key: String,
    val title: String,
    val items: List<T>,
)

/**
 * Pure-Kotlin task grouping and sorting helper supporting Priority, Tag, Time of Day,
 * and Auto-collapse completed separation.
 */
object TaskGrouper {

    fun <T> groupAndSort(
        items: List<T>,
        groupBy: TaskGroupBy,
        sortBy: TaskSortBy,
        taskOf: (T) -> TaskItem,
        tagsOf: (T) -> List<Category> = { emptyList() },
        agendaPresets: com.meatproxy.habittracker.core.domain.model.AgendaTimePresets =
            com.meatproxy.habittracker.core.domain.model.AgendaTimePresets(),
    ): List<TaskGroupSection<T>> {
        val comparator = when (sortBy) {
            TaskSortBy.PRIORITY -> compareBy<T> { taskOf(it).priority.level }
                .thenBy { taskOf(it).dueEpochDay ?: Long.MAX_VALUE }
                .thenBy { taskOf(it).dueMinutesOfDay ?: Int.MAX_VALUE }
                .thenBy { taskOf(it).title.lowercase() }

            TaskSortBy.DUE_DATE -> compareBy<T> { taskOf(it).dueEpochDay ?: Long.MAX_VALUE }
                .thenBy { taskOf(it).dueMinutesOfDay ?: Int.MAX_VALUE }
                .thenBy { taskOf(it).priority.level }

            TaskSortBy.TITLE -> compareBy<T> { taskOf(it).title.lowercase() }
        }

        val sorted = items.sortedWith(comparator)
        if (sorted.isEmpty()) return emptyList()

        return when (groupBy) {
            TaskGroupBy.NONE -> listOf(TaskGroupSection("all", "Tasks", sorted))

            TaskGroupBy.PRIORITY -> TaskPriority.entries.mapNotNull { p ->
                val matching = sorted.filter { taskOf(it).priority == p }
                if (matching.isEmpty()) null
                else TaskGroupSection("p-${p.level}", "${p.label} Priority", matching)
            }

            TaskGroupBy.TAG -> {
                val grouped = sorted.groupBy { tagsOf(it).firstOrNull()?.id }
                val sections = mutableListOf<TaskGroupSection<T>>()
                grouped.entries
                    .sortedBy { (tagId, list) ->
                        if (tagId == null) "\uFFFF" else tagsOf(list.first()).firstOrNull()?.name?.lowercase().orEmpty()
                    }
                    .forEach { (tagId, list) ->
                        val title = tagsOf(list.first()).firstOrNull()?.let { "#${it.name}" } ?: "Untagged"
                        sections += TaskGroupSection("tag-${tagId ?: "none"}", title, list)
                    }
                sections
            }

            TaskGroupBy.TIME_OF_DAY -> {
                val buckets = listOf(
                    "morning" to "Morning",
                    "afternoon" to "Afternoon",
                    "evening" to "Evening",
                    "night" to "Night",
                    "anytime" to "Anytime",
                )
                buckets.mapNotNull { (key, title) ->
                    val matching = sorted.filter { bucketKeyForMinutes(taskOf(it).dueMinutesOfDay, agendaPresets) == key }
                    if (matching.isEmpty()) null else TaskGroupSection("tod-$key", title, matching)
                }
            }
        }
    }

    private fun bucketKeyForMinutes(
        minutes: Int?,
        presets: com.meatproxy.habittracker.core.domain.model.AgendaTimePresets,
    ): String = when {
        minutes == null -> "anytime"
        minutes < presets.afternoonMinutes -> "morning"
        minutes < presets.eveningMinutes -> "afternoon"
        minutes < presets.nightMinutes -> "evening"
        else -> "night"
    }
}
