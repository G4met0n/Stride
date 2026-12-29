package com.meatproxy.habittracker.features.common.domain

import com.meatproxy.habittracker.core.domain.model.SubItem

data class SubItemProgress(
    val completed: Int,
    val total: Int,
) {
    val isEmpty: Boolean get() = total == 0
    val fraction: Float get() = if (total == 0) 0f else completed.toFloat() / total
}

data class OrderedSubItem(
    val item: SubItem,
    val depth: Int,
)

/**
 * Pure-Kotlin helper for ordering nested sub-items (up to 1 nesting level) and computing progress.
 */
object SubItemOrganizer {

    fun flattenOrdered(items: List<SubItem>): List<OrderedSubItem> {
        val byParent = items.groupBy { it.parentSubItemId }
        val roots = byParent[null].orEmpty().sortedBy { it.sortOrder }
        val result = mutableListOf<OrderedSubItem>()
        val visited = mutableSetOf<String>()

        for (root in roots) {
            if (visited.add(root.id)) {
                result += OrderedSubItem(root, depth = 0)
                val children = byParent[root.id].orEmpty().sortedBy { it.sortOrder }
                for (child in children) {
                    if (visited.add(child.id)) {
                        result += OrderedSubItem(child, depth = 1)
                    }
                }
            }
        }

        // Guard against orphan items whose parent was deleted
        for (item in items.sortedBy { it.sortOrder }) {
            if (visited.add(item.id)) {
                result += OrderedSubItem(item, depth = 0)
            }
        }
        return result
    }

    fun progress(items: List<SubItem>): SubItemProgress =
        SubItemProgress(
            completed = items.count { it.isCompleted },
            total = items.size,
        )

    fun moveItem(items: List<SubItem>, id: String, delta: Int): List<SubItem> {
        val sorted = items.sortedBy { it.sortOrder }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == id }
        if (idx == -1) return items
        val target = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (target == idx) return items
        val moved = sorted.removeAt(idx)
        sorted.add(target, moved)
        return sorted.mapIndexed { index, sub -> sub.copy(sortOrder = index) }
    }
}
