package com.meatproxy.habittracker.features.journal.data

import android.net.Uri
import com.meatproxy.habittracker.core.database.dao.JournalDao
import com.meatproxy.habittracker.core.database.entity.JournalEntryEntity
import com.meatproxy.habittracker.core.database.entity.JournalPhotoEntity
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.domain.model.JournalEntry
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.core.media.LocalMediaStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JournalRepository @Inject constructor(
    private val journalDao: JournalDao,
    private val mediaStorage: LocalMediaStorage,
    private val dateProvider: DateProvider,
) {
    fun observeAllEntries(): Flow<List<JournalEntry>> = combine(
        journalDao.observeAllEntries(),
        journalDao.observeAllPhotos(),
    ) { entries, photos ->
        val photosByEntry = photos.groupBy { it.journalEntryId }
        entries.map { entry ->
            entry.toDomain(
                photos = photosByEntry[entry.id].orEmpty().map { it.toDomain() },
            )
        }
    }

    fun observeEntriesForHabit(habitId: String): Flow<List<JournalEntry>> = combine(
        journalDao.observeEntriesForHabit(habitId),
        journalDao.observeAllPhotos(),
    ) { entries, photos ->
        val photosByEntry = photos.groupBy { it.journalEntryId }
        entries.map { entry ->
            entry.toDomain(
                photos = photosByEntry[entry.id].orEmpty().map { it.toDomain() },
            )
        }
    }

    suspend fun createEntry(
        habitId: String,
        epochDay: Long,
        noteMarkdown: String,
        moodTag: String?,
        photoUris: List<Uri>,
    ) {
        val now = dateProvider.nowEpochMs()
        val entryId = UUID.randomUUID().toString()
        journalDao.upsertEntry(
            JournalEntryEntity(
                id = entryId,
                habitId = habitId,
                epochDay = epochDay,
                noteMarkdown = noteMarkdown.trim(),
                moodTag = moodTag,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            ),
        )

        val photoEntities = photoUris.mapIndexedNotNull { idx, uri ->
            val saved = mediaStorage.importFromUri(uri) ?: return@mapIndexedNotNull null
            JournalPhotoEntity(
                id = UUID.randomUUID().toString(),
                journalEntryId = entryId,
                fileName = saved.fileName,
                thumbnailFileName = saved.thumbnailFileName,
                sortOrder = idx,
                createdAtEpochMs = now,
            )
        }
        if (photoEntities.isNotEmpty()) {
            journalDao.upsertPhotos(photoEntities)
        }
    }

    suspend fun deleteEntry(entry: JournalEntry) {
        entry.photos.forEach { photo ->
            mediaStorage.deleteMedia(photo.fileName, photo.thumbnailFileName)
        }
        journalDao.deleteEntry(entry.id)
    }

    fun thumbnailFile(fileName: String) = mediaStorage.thumbnailFile(fileName)
    fun fullFile(fileName: String) = mediaStorage.fullFile(fileName)
}
