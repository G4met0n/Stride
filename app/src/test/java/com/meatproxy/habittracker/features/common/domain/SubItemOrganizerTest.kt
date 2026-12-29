package com.meatproxy.habittracker.features.common.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.SubItem
import org.junit.Test

class SubItemOrganizerTest {

    private fun sub(id: String, title: String, order: Int, parentId: String? = null, done: Boolean = false) =
        SubItem(
            id = id,
            ownerType = EntityOwnerType.TASK,
            ownerId = "t1",
            parentSubItemId = parentId,
            title = title,
            sortOrder = order,
            isCompleted = done,
        )

    @Test
    fun `flattenOrdered places nested children immediately under their parent`() {
        val items = listOf(
            sub("s2", "Step 2", order = 2),
            sub("s1b", "Step 1.2", order = 4, parentId = "s1"),
            sub("s1", "Step 1", order = 0),
            sub("s1a", "Step 1.1", order = 1, parentId = "s1"),
        )

        val ordered = SubItemOrganizer.flattenOrdered(items)
        assertThat(ordered.map { it.item.id to it.depth }).containsExactly(
            "s1" to 0,
            "s1a" to 1,
            "s1b" to 1,
            "s2" to 0,
        ).inOrder()
    }

    @Test
    fun `flattenOrdered rescues orphaned children as top-level items`() {
        val items = listOf(
            sub("orphan", "Orphan", order = 0, parentId = "deleted_parent"),
        )
        val ordered = SubItemOrganizer.flattenOrdered(items)
        assertThat(ordered).hasSize(1)
        assertThat(ordered.first().depth).isEqualTo(0)
    }

    @Test
    fun `progress and moveItem compute counts and reorder cleanly`() {
        val items = listOf(
            sub("a", "A", order = 0, done = true),
            sub("b", "B", order = 1, done = false),
            sub("c", "C", order = 2, done = true),
        )

        val progress = SubItemOrganizer.progress(items)
        assertThat(progress.completed).isEqualTo(2)
        assertThat(progress.total).isEqualTo(3)
        assertThat(progress.fraction).isWithin(0.01f).of(2f / 3f)

        val moved = SubItemOrganizer.moveItem(items, "c", -1)
        assertThat(moved.map { it.id }).containsExactly("a", "c", "b").inOrder()
        assertThat(moved.map { it.sortOrder }).containsExactly(0, 1, 2).inOrder()
    }
}
