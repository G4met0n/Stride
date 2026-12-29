package com.meatproxy.habittracker.features.common.data

import com.meatproxy.habittracker.core.database.dao.SubItemDao
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.database.toEntity
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.SubItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubItemRepository @Inject constructor(
    private val subItemDao: SubItemDao,
) {
    fun observeSubItems(ownerType: EntityOwnerType, ownerId: String): Flow<List<SubItem>> =
        subItemDao.observeSubItems(ownerType, ownerId).map { list -> list.map { it.toDomain() } }

    fun observeAllByOwnerType(ownerType: EntityOwnerType): Flow<Map<String, List<SubItem>>> =
        subItemDao.observeAllByOwnerType(ownerType).map { list ->
            list.map { it.toDomain() }.groupBy { it.ownerId }
        }

    suspend fun replaceSubItemsForOwner(
        ownerType: EntityOwnerType,
        ownerId: String,
        items: List<SubItem>,
    ) {
        subItemDao.deleteSubItemsForOwner(ownerType, ownerId)
        if (items.isNotEmpty()) {
            // Insert roots before nested children to satisfy self-referential FK
            val normalized = items.mapIndexed { idx, item ->
                item.copy(
                    id = item.id.ifBlank { UUID.randomUUID().toString() },
                    ownerType = ownerType,
                    ownerId = ownerId,
                    sortOrder = idx,
                )
            }
            val ordered = normalized.sortedBy { if (it.parentSubItemId == null) 0 else 1 }
            subItemDao.upsertSubItems(ordered.map { it.toEntity() })
        }
    }

    suspend fun toggleCompleted(subItemId: String, currentlyCompleted: Boolean) {
        subItemDao.setCompleted(subItemId, !currentlyCompleted)
    }

    suspend fun deleteForOwner(ownerType: EntityOwnerType, ownerId: String) {
        subItemDao.deleteSubItemsForOwner(ownerType, ownerId)
    }
}
