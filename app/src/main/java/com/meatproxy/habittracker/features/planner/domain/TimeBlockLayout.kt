package com.meatproxy.habittracker.features.planner.domain

import com.meatproxy.habittracker.core.domain.model.EntityOwnerType

data class TimeBlockItem(
    val id: String,
    val ownerType: EntityOwnerType,
    val title: String,
    val startMinutes: Int, // 0..1439
    val durationMinutes: Int, // >= 15
    val colorKey: String,
    val isCompleted: Boolean,
) {
    val endMinutes: Int get() = (startMinutes + durationMinutes.coerceAtLeast(15)).coerceAtMost(24 * 60)
}

data class PositionedTimeBlock(
    val item: TimeBlockItem,
    val columnIndex: Int,
    val columnCount: Int,
)

/**
 * Pure-Kotlin hourly time-blocking layout engine:
 * - Orders the 24 hourly slots starting at the user's [rolloverHour]
 * - Resolves overlapping blocks into side-by-side columns without collisions
 */
object TimeBlockLayout {

    fun orderedHours(rolloverHour: Int): List<Int> {
        val start = rolloverHour.coerceIn(0, 6)
        return (0 until 24).map { (start + it) % 24 }
    }

    fun layoutBlocks(blocks: List<TimeBlockItem>): List<PositionedTimeBlock> {
        if (blocks.isEmpty()) return emptyList()
        val sorted = blocks.sortedWith(compareBy<TimeBlockItem> { it.startMinutes }.thenByDescending { it.durationMinutes })

        // Partition into connected overlap clusters
        val clusters = mutableListOf<MutableList<TimeBlockItem>>()
        var currentCluster = mutableListOf<TimeBlockItem>()
        var clusterEnd = -1

        for (block in sorted) {
            if (currentCluster.isEmpty() || block.startMinutes < clusterEnd) {
                currentCluster += block
                clusterEnd = maxOf(clusterEnd, block.endMinutes)
            } else {
                clusters += currentCluster
                currentCluster = mutableListOf(block)
                clusterEnd = block.endMinutes
            }
        }
        if (currentCluster.isNotEmpty()) clusters += currentCluster

        val result = mutableListOf<PositionedTimeBlock>()
        for (cluster in clusters) {
            val columnEndTimes = mutableListOf<Int>()
            val assigned = mutableListOf<Pair<TimeBlockItem, Int>>()

            for (block in cluster) {
                var col = columnEndTimes.indexOfFirst { it <= block.startMinutes }
                if (col == -1) {
                    col = columnEndTimes.size
                    columnEndTimes += block.endMinutes
                } else {
                    columnEndTimes[col] = block.endMinutes
                }
                assigned += block to col
            }
            val totalCols = columnEndTimes.size.coerceAtLeast(1)
            for ((block, col) in assigned) {
                result += PositionedTimeBlock(block, columnIndex = col, columnCount = totalCols)
            }
        }
        return result
    }
}
