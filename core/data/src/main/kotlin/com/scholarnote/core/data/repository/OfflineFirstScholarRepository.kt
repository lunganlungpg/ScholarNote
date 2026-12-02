package com.scholarnote.core.data.repository

import androidx.room.withTransaction
import com.scholarnote.core.common.IoDispatcher
import com.scholarnote.core.database.ScholarNoteDatabase
import com.scholarnote.core.database.dao.ContentBlockDao
import com.scholarnote.core.database.dao.FolderDao
import com.scholarnote.core.database.dao.NoteDao
import com.scholarnote.core.database.dao.NoteWithNotebook
import com.scholarnote.core.database.dao.NotebookDao
import com.scholarnote.core.database.dao.PageDao
import com.scholarnote.core.database.dao.PageWithStats
import com.scholarnote.core.database.dao.SectionDao
import com.scholarnote.core.database.dao.TagDao
import com.scholarnote.core.database.di.DatabaseModule
import com.scholarnote.core.database.entity.ContentBlockEntity
import com.scholarnote.core.database.entity.FolderEntity
import com.scholarnote.core.database.entity.NoteEntity
import com.scholarnote.core.database.entity.NotebookEntity
import com.scholarnote.core.database.entity.NotebookTagCrossRef
import com.scholarnote.core.database.entity.PageEntity
import com.scholarnote.core.database.entity.SectionEntity
import com.scholarnote.core.database.entity.TagEntity
import com.scholarnote.core.datastore.UserPreferencesDataSource
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.ContentBlock
import com.scholarnote.core.model.ContentBlockDraft
import com.scholarnote.core.model.ContentBlockType
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.GlobalSearchResults
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.PageDraftSnapshot
import com.scholarnote.core.model.PageSizePreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.ScholarPage
import com.scholarnote.core.model.Section
import com.scholarnote.core.model.StorageSummary
import com.scholarnote.core.model.StylusPreferences
import com.scholarnote.core.model.Tag
import com.scholarnote.core.model.ThemeMode
import com.scholarnote.core.model.UserPreferences
import com.scholarnote.core.storage.LocalStorageManager
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class OfflineFirstScholarRepository @Inject constructor(
    private val database: ScholarNoteDatabase,
    private val folderDao: FolderDao,
    private val notebookDao: NotebookDao,
    private val noteDao: NoteDao,
    private val sectionDao: SectionDao,
    private val pageDao: PageDao,
    private val contentBlockDao: ContentBlockDao,
    private val tagDao: TagDao,
    private val storageManager: LocalStorageManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ScholarRepository {

    override fun observeFolders(): Flow<List<Folder>> =
        folderDao.observeAllFolders().map { list -> list.map { it.toModel() } }

    override fun observeActiveNotebooks(): Flow<List<Notebook>> =
        notebookDao.observeActiveNotebooks().map { list -> list.map { it.toModel() } }

    override fun observeArchivedNotebooks(): Flow<List<Notebook>> =
        notebookDao.observeArchivedNotebooks().map { list -> list.map { it.toModel() } }

    override fun observeTrashedNotebooks(): Flow<List<Notebook>> =
        notebookDao.observeTrashedNotebooks().map { list -> list.map { it.toModel() } }

    override fun observeRecentNotebooks(limit: Int): Flow<List<Notebook>> =
        notebookDao.observeRecentNotebooks(limit).map { list -> list.map { it.toModel() } }

    override fun observeFavoriteNotebooks(): Flow<List<Notebook>> =
        notebookDao.observeFavoriteNotebooks().map { list -> list.map { it.toModel() } }

    override fun observeNotebook(notebookId: Long): Flow<Notebook?> =
        notebookDao.observeById(notebookId).map { it?.toModel() }

    override fun observeNotesForNotebook(notebookId: Long): Flow<List<NoteItem>> =
        noteDao.observeNotesForNotebook(notebookId).map { list -> list.map { it.toModel() } }

    override fun observeRecentNotes(limit: Int): Flow<List<NoteItem>> =
        noteDao.observeRecentNotes(limit).map { list -> list.map { it.toModel() } }

    override fun observePinnedNotes(): Flow<List<NoteItem>> =
        noteDao.observePinnedNotes().map { list -> list.map { it.toModel() } }

    override fun observeFavoriteNotes(): Flow<List<NoteItem>> =
        noteDao.observeFavoriteNotes().map { list -> list.map { it.toModel() } }

    override fun observeSections(notebookId: Long): Flow<List<Section>> =
        sectionDao.observeSectionsForNotebook(notebookId).map { list -> list.map { it.toModel() } }

    override fun observePages(notebookId: Long): Flow<List<ScholarPage>> =
        pageDao.observePagesForNotebook(notebookId).map { list -> list.map { it.toModel() } }

    override fun observePage(pageId: Long): Flow<ScholarPage?> =
        pageDao.observePage(pageId).map { it?.toModel() }

    override fun observeContentBlocks(pageId: Long): Flow<List<ContentBlock>> =
        contentBlockDao.observeBlocksForPage(pageId).map { list -> list.map { it.toModel() } }

    override fun observeAllTags(): Flow<List<Tag>> =
        tagDao.observeAllTags().map { list -> list.map { it.toModel() } }

    override fun observeTagsForNotebook(notebookId: Long): Flow<List<Tag>> =
        tagDao.observeTagsForNotebook(notebookId).map { list -> list.map { it.toModel() } }

    private val primaryCountsFlow = combine(
        notebookDao.observeActiveCount(),
        noteDao.observeNoteCount(),
        folderDao.observeFolderCount()
    ) { nbCount, noteCount, folderCount ->
        Triple(nbCount, noteCount, folderCount)
    }

    private val extendedCountsFlow = combine(
        sectionDao.observeSectionCount(),
        pageDao.observeTotalPageCount(),
        notebookDao.observeTrashedCount()
    ) { sectionCount, pageCount, trashedCount ->
        Triple(sectionCount, pageCount, trashedCount)
    }

    override fun observeStorageSummary(): Flow<StorageSummary> = combine(
        primaryCountsFlow,
        extendedCountsFlow
    ) { (nbCount, noteCount, folderCount), (sectionCount, pageCount, trashedCount) ->
        val disk = storageManager.measureDiskUsage(DatabaseModule.DB_NAME)
        StorageSummary(
            totalUsedBytes = disk.totalBytes,
            databaseBytes = disk.databaseBytes,
            filesBytes = disk.filesBytes,
            notebookCount = nbCount,
            noteCount = noteCount,
            folderCount = folderCount,
            sectionCount = sectionCount,
            pageCount = pageCount,
            trashedCount = trashedCount
        )
    }.flowOn(ioDispatcher)

    override fun searchGlobal(query: String): Flow<GlobalSearchResults> {
        val q = query.trim()
        val ftsTokens = q.split(Regex("\\s+"))
            .map { it.replace(Regex("[^A-Za-z0-9]"), "") }
            .filter { it.isNotEmpty() }
            .joinToString(" ") { "$it*" }
        return combine(
            notebookDao.searchNotebooks(q),
            noteDao.searchNotes(q),
            folderDao.searchFolders(q),
            sectionDao.searchSections(q),
            pageDao.searchPages(q)
        ) { notebooks, notes, folders, sections, pages ->
            val ftsPageIds = if (ftsTokens.isNotBlank()) {
                runCatching { contentBlockDao.searchPageIdsFts(ftsTokens) }
                    .getOrDefault(emptyList())
                    .toSet()
            } else {
                emptySet()
            }
            val orderedPages = if (ftsPageIds.isEmpty()) {
                pages
            } else {
                pages.sortedByDescending { it.id in ftsPageIds }
            }
            GlobalSearchResults(
                query = q,
                notebooks = notebooks.map { it.toModel() },
                notes = notes.map { it.toModel() },
                folders = folders.map { it.toModel() },
                sections = sections.map { it.toModel() },
                pages = orderedPages.map { it.toModel() }
            )
        }
    }

    override suspend fun createFolder(
        name: String,
        parentFolderId: Long?,
        subject: AcademicSubject,
        colorArgb: Long
    ): Long = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        folderDao.insert(
            FolderEntity(
                name = name.trim().ifBlank { "Untitled Folder" },
                parentFolderId = parentFolderId,
                subject = subject.name,
                colorArgb = colorArgb,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    override suspend fun renameFolder(folderId: Long, newName: String) = withContext(ioDispatcher) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            folderDao.rename(folderId, clean, System.currentTimeMillis())
        }
    }

    override suspend fun deleteFolder(folderId: Long) = withContext(ioDispatcher) {
        folderDao.deleteById(folderId)
    }

    override suspend fun createNotebook(
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate,
        description: String
    ): Long = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val nextOrder = notebookDao.nextSortOrder()
            val notebookId = notebookDao.insert(
                NotebookEntity(
                    title = title.trim().ifBlank { "${subject.displayName} Notebook" },
                    description = description.trim(),
                    subject = subject.name,
                    folderId = folderId,
                    coverStyle = coverStyle.name,
                    colorArgb = colorArgb,
                    paperTemplate = paperTemplate.name,
                    sortOrder = nextOrder,
                    pageCount = 1,
                    isFavorite = false,
                    isArchived = false,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )
            val sectionId = sectionDao.insert(
                SectionEntity(
                    notebookId = notebookId,
                    title = "General Notes",
                    sortOrder = 0,
                    createdAt = now,
                    updatedAt = now
                )
            )
            pageDao.insert(
                PageEntity(
                    notebookId = notebookId,
                    sectionId = sectionId,
                    title = "Page 1",
                    pageNumber = 1,
                    paperTemplate = paperTemplate.name,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )
            notebookId
        }
    }

    override suspend fun updateNotebook(
        notebookId: Long,
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate,
        description: String
    ) = withContext(ioDispatcher) {
        val existing = notebookDao.getById(notebookId) ?: return@withContext
        notebookDao.update(
            existing.copy(
                title = title.trim().ifBlank { existing.title },
                description = description.trim(),
                subject = subject.name,
                folderId = folderId,
                coverStyle = coverStyle.name,
                colorArgb = colorArgb,
                paperTemplate = paperTemplate.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun duplicateNotebook(notebookId: Long): Long? = withContext(ioDispatcher) {
        database.withTransaction {
            val src = notebookDao.getById(notebookId) ?: return@withTransaction null
            val now = System.currentTimeMillis()
            val nextOrder = notebookDao.nextSortOrder()
            val newId = notebookDao.insert(
                src.copy(
                    id = 0L,
                    title = "${src.title} (Copy)",
                    sortOrder = nextOrder,
                    isFavorite = false,
                    isTrashed = false,
                    trashedAt = null,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )
            val sectionIdMap = mutableMapOf<Long, Long>()
            sectionDao.getSectionsForNotebookOnce(notebookId).forEach { section ->
                val copiedSectionId = sectionDao.insert(
                    section.copy(
                        id = 0L,
                        notebookId = newId,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                sectionIdMap[section.id] = copiedSectionId
            }

            pageDao.getActivePagesForNotebookOnce(notebookId).forEach { page ->
                val newPageId = pageDao.insert(
                    page.copy(
                        id = 0L,
                        notebookId = newId,
                        sectionId = page.sectionId?.let { sectionIdMap[it] },
                        noteId = null,
                        isFavorite = false,
                        isPinned = false,
                        createdAt = now,
                        updatedAt = now,
                        lastOpenedAt = now
                    )
                )
                val blocks = contentBlockDao.getBlocksForPageOnce(page.id).map { block ->
                    block.copy(
                        id = 0L,
                        pageId = newPageId,
                        stableKey = UUID.randomUUID().toString(),
                        createdAt = now,
                        updatedAt = now
                    )
                }
                if (blocks.isNotEmpty()) {
                    contentBlockDao.insertAll(blocks)
                }
            }

            val copiedNotes = noteDao.getNotesForNotebookOnce(notebookId).map { note ->
                note.copy(
                    id = 0L,
                    notebookId = newId,
                    isPinned = false,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            }
            if (copiedNotes.isNotEmpty()) {
                noteDao.insertAll(copiedNotes)
            }
            newId
        }
    }

    override suspend fun swapNotebookOrder(firstId: Long, secondId: Long) = withContext(ioDispatcher) {
        database.withTransaction {
            val a = notebookDao.getById(firstId) ?: return@withTransaction
            val b = notebookDao.getById(secondId) ?: return@withTransaction
            val now = System.currentTimeMillis()
            notebookDao.updateSortOrder(a.id, b.sortOrder, now)
            notebookDao.updateSortOrder(b.id, a.sortOrder, now)
        }
    }

    override suspend fun toggleNotebookFavorite(notebookId: Long, isFavorite: Boolean) =
        withContext(ioDispatcher) {
            notebookDao.setFavorite(notebookId, isFavorite, System.currentTimeMillis())
        }

    override suspend fun setNotebookArchived(notebookId: Long, archived: Boolean) =
        withContext(ioDispatcher) {
            notebookDao.setArchived(notebookId, archived, System.currentTimeMillis())
        }

    override suspend fun moveNotebookToTrash(notebookId: Long) = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        notebookDao.setTrashed(notebookId, trashed = true, trashedAt = now, updatedAt = now)
    }

    override suspend fun restoreNotebookFromTrash(notebookId: Long) = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        notebookDao.setTrashed(notebookId, trashed = false, trashedAt = null, updatedAt = now)
    }

    override suspend fun emptyNotebookTrash() = withContext(ioDispatcher) {
        notebookDao.deleteAllTrashed()
    }

    override suspend fun deleteNotebook(notebookId: Long) = withContext(ioDispatcher) {
        notebookDao.deleteById(notebookId)
    }

    override suspend fun markNotebookOpened(notebookId: Long) = withContext(ioDispatcher) {
        notebookDao.markOpened(notebookId, System.currentTimeMillis())
    }

    override suspend fun createNote(
        notebookId: Long,
        title: String,
        previewText: String,
        paperTemplate: PaperTemplate?
    ): Long = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val nb = notebookDao.getById(notebookId)
            val resolvedSubject = nb?.subject ?: AcademicSubject.OTHER.name
            val resolvedTemplate = paperTemplate?.name ?: nb?.paperTemplate ?: PaperTemplate.RULED.name
            val noteTitle = title.trim().ifBlank { "Untitled Page" }
            val cleanPreview = previewText.trim()

            val id = noteDao.insert(
                NoteEntity(
                    notebookId = notebookId,
                    title = noteTitle,
                    previewText = cleanPreview,
                    subject = resolvedSubject,
                    paperTemplate = resolvedTemplate,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )

            val firstSection = sectionDao.getSectionsForNotebookOnce(notebookId).firstOrNull()
                ?: sectionDao.insert(
                    SectionEntity(
                        notebookId = notebookId,
                        title = "General Notes",
                        sortOrder = 0,
                        createdAt = now,
                        updatedAt = now
                    )
                ).let { secId -> sectionDao.getById(secId) }

            val nextNum = pageDao.nextPageNumber(notebookId)
            val pageId = pageDao.insert(
                PageEntity(
                    notebookId = notebookId,
                    sectionId = firstSection?.id,
                    noteId = id,
                    title = noteTitle,
                    pageNumber = nextNum,
                    paperTemplate = resolvedTemplate,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )
            if (cleanPreview.isNotEmpty()) {
                contentBlockDao.insert(
                    ContentBlockEntity(
                        pageId = pageId,
                        stableKey = UUID.randomUUID().toString(),
                        blockType = ContentBlockType.RICH_TEXT.name,
                        payloadJson = jsonTextPayload(cleanPreview),
                        plainText = cleanPreview,
                        sortOrder = 0,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }

            val totalPages = pageDao.countActivePagesInNotebook(notebookId)
            notebookDao.updatePageCount(notebookId, totalPages.coerceAtLeast(1), now)
            id
        }
    }

    override suspend fun toggleNoteFavorite(noteId: Long, isFavorite: Boolean) =
        withContext(ioDispatcher) {
            noteDao.setFavorite(noteId, isFavorite, System.currentTimeMillis())
        }

    override suspend fun toggleNotePinned(noteId: Long, isPinned: Boolean) =
        withContext(ioDispatcher) {
            noteDao.setPinned(noteId, isPinned, System.currentTimeMillis())
        }

    override suspend fun deleteNote(noteId: Long) = withContext(ioDispatcher) {
        noteDao.deleteById(noteId)
    }

    override suspend fun markNoteOpened(noteId: Long) = withContext(ioDispatcher) {
        noteDao.markOpened(noteId, System.currentTimeMillis())
    }

    override suspend fun createSection(notebookId: Long, title: String): Long =
        withContext(ioDispatcher) {
            val now = System.currentTimeMillis()
            database.withTransaction {
                val order = sectionDao.nextSortOrder(notebookId)
                sectionDao.insert(
                    SectionEntity(
                        notebookId = notebookId,
                        title = title.trim().ifBlank { "Untitled Section" },
                        sortOrder = order,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }

    override suspend fun renameSection(sectionId: Long, newTitle: String) =
        withContext(ioDispatcher) {
            val clean = newTitle.trim()
            if (clean.isNotEmpty()) {
                sectionDao.rename(sectionId, clean, System.currentTimeMillis())
            }
        }

    override suspend fun swapSectionOrder(firstSectionId: Long, secondSectionId: Long) =
        withContext(ioDispatcher) {
            database.withTransaction {
                val a = sectionDao.getById(firstSectionId) ?: return@withTransaction
                val b = sectionDao.getById(secondSectionId) ?: return@withTransaction
                val now = System.currentTimeMillis()
                sectionDao.updateSortOrder(a.id, b.sortOrder, now)
                sectionDao.updateSortOrder(b.id, a.sortOrder, now)
            }
        }

    override suspend fun deleteSection(sectionId: Long) = withContext(ioDispatcher) {
        database.withTransaction {
            val target = sectionDao.getById(sectionId) ?: return@withTransaction
            val sibling = sectionDao.getSectionsForNotebookOnce(target.notebookId)
                .firstOrNull { it.id != sectionId }
            pageDao.reassignSection(sectionId, sibling?.id, System.currentTimeMillis())
            sectionDao.deleteById(sectionId)
        }
    }

    override suspend fun createPage(
        notebookId: Long,
        sectionId: Long?,
        title: String,
        paperTemplate: PaperTemplate?,
        pageSize: PageSizePreset,
        backgroundColorArgb: Long
    ): Long = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val nb = notebookDao.getById(notebookId)
            val templateName = paperTemplate?.name ?: nb?.paperTemplate ?: PaperTemplate.DOTTED.name
            val nextNum = pageDao.nextPageNumber(notebookId)
            val resolvedSectionId = sectionId
                ?: sectionDao.getSectionsForNotebookOnce(notebookId).firstOrNull()?.id
            val pageId = pageDao.insert(
                PageEntity(
                    notebookId = notebookId,
                    sectionId = resolvedSectionId,
                    title = title.trim().ifBlank { "Page $nextNum" },
                    pageNumber = nextNum,
                    paperTemplate = templateName,
                    widthDp = pageSize.widthDp,
                    heightDp = pageSize.heightDp,
                    backgroundColorArgb = backgroundColorArgb,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )
            val count = pageDao.countActivePagesInNotebook(notebookId)
            notebookDao.updatePageCount(notebookId, count.coerceAtLeast(1), now)
            pageId
        }
    }

    override suspend fun duplicatePage(pageId: Long): Long? = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val src = pageDao.getById(pageId) ?: return@withTransaction null
            val nextNum = pageDao.nextPageNumber(src.notebookId)
            val newPageId = pageDao.insert(
                src.copy(
                    id = 0L,
                    noteId = null,
                    title = "${src.title} (Copy)",
                    pageNumber = nextNum,
                    isFavorite = false,
                    isPinned = false,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )
            val copiedBlocks = contentBlockDao.getBlocksForPageOnce(pageId).map { block ->
                block.copy(
                    id = 0L,
                    pageId = newPageId,
                    stableKey = UUID.randomUUID().toString(),
                    createdAt = now,
                    updatedAt = now
                )
            }
            if (copiedBlocks.isNotEmpty()) {
                contentBlockDao.insertAll(copiedBlocks)
            }
            val count = pageDao.countActivePagesInNotebook(src.notebookId)
            notebookDao.updatePageCount(src.notebookId, count.coerceAtLeast(1), now)
            newPageId
        }
    }

    override suspend fun swapPageOrder(firstPageId: Long, secondPageId: Long) =
        withContext(ioDispatcher) {
            database.withTransaction {
                val a = pageDao.getById(firstPageId) ?: return@withTransaction
                val b = pageDao.getById(secondPageId) ?: return@withTransaction
                val now = System.currentTimeMillis()
                pageDao.updatePageNumber(a.id, b.pageNumber, now)
                pageDao.updatePageNumber(b.id, a.pageNumber, now)
            }
        }

    override suspend fun updatePageAppearance(
        pageId: Long,
        title: String?,
        paperTemplate: PaperTemplate?,
        backgroundColorArgb: Long?
    ) = withContext(ioDispatcher) {
        val src = pageDao.getById(pageId) ?: return@withContext
        pageDao.update(
            src.copy(
                title = title?.trim()?.ifBlank { src.title } ?: src.title,
                paperTemplate = paperTemplate?.name ?: src.paperTemplate,
                backgroundColorArgb = backgroundColorArgb ?: src.backgroundColorArgb,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun togglePageFavorite(pageId: Long, isFavorite: Boolean) =
        withContext(ioDispatcher) {
            pageDao.setFavorite(pageId, isFavorite, System.currentTimeMillis())
        }

    override suspend fun deletePage(pageId: Long) = withContext(ioDispatcher) {
        database.withTransaction {
            val target = pageDao.getById(pageId) ?: return@withTransaction
            pageDao.deleteById(pageId)
            val count = pageDao.countActivePagesInNotebook(target.notebookId)
            notebookDao.updatePageCount(target.notebookId, count, System.currentTimeMillis())
        }
    }

    override suspend fun addContentBlock(
        pageId: Long,
        blockType: ContentBlockType,
        payloadJson: String,
        plainText: String
    ): Long = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val nextOrder = contentBlockDao.nextSortOrder(pageId)
            val blockId = contentBlockDao.insert(
                ContentBlockEntity(
                    pageId = pageId,
                    stableKey = UUID.randomUUID().toString(),
                    blockType = blockType.name,
                    payloadJson = payloadJson,
                    plainText = plainText.trim(),
                    sortOrder = nextOrder,
                    createdAt = now,
                    updatedAt = now
                )
            )
            pageDao.getById(pageId)?.let { page ->
                pageDao.update(page.copy(updatedAt = now))
            }
            blockId
        }
    }

    override suspend fun updateContentBlock(
        blockId: Long,
        payloadJson: String,
        plainText: String
    ) = withContext(ioDispatcher) {
        val existing = contentBlockDao.getById(blockId) ?: return@withContext
        val now = System.currentTimeMillis()
        contentBlockDao.update(
            existing.copy(
                payloadJson = payloadJson,
                plainText = plainText.trim(),
                updatedAt = now
            )
        )
    }

    override suspend fun swapBlockOrder(firstBlockId: Long, secondBlockId: Long) =
        withContext(ioDispatcher) {
            database.withTransaction {
                val a = contentBlockDao.getById(firstBlockId) ?: return@withTransaction
                val b = contentBlockDao.getById(secondBlockId) ?: return@withTransaction
                val now = System.currentTimeMillis()
                contentBlockDao.updateSortOrder(a.id, b.sortOrder, now)
                contentBlockDao.updateSortOrder(b.id, a.sortOrder, now)
            }
        }

    override suspend fun deleteContentBlock(blockId: Long) = withContext(ioDispatcher) {
        contentBlockDao.deleteById(blockId)
    }

    override suspend fun markPageOpened(pageId: Long) = withContext(ioDispatcher) {
        pageDao.markOpened(pageId, System.currentTimeMillis())
    }

    override suspend fun savePageContent(
        pageId: Long,
        title: String,
        paperTemplate: PaperTemplate,
        backgroundColorArgb: Long,
        blocks: List<ContentBlockDraft>
    ) = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val existingPage = pageDao.getById(pageId) ?: return@withTransaction
            val cleanTitle = title.trim().ifBlank { existingPage.title }
            pageDao.update(
                existingPage.copy(
                    title = cleanTitle,
                    paperTemplate = paperTemplate.name,
                    backgroundColorArgb = backgroundColorArgb,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )

            contentBlockDao.deleteAllForPage(pageId)
            if (blocks.isNotEmpty()) {
                val entities = blocks.mapIndexed { index, draft ->
                    ContentBlockEntity(
                        pageId = pageId,
                        stableKey = draft.stableKey.ifBlank { UUID.randomUUID().toString() },
                        blockType = draft.blockType.name,
                        payloadJson = draft.payloadJson,
                        plainText = draft.plainText.trim(),
                        sortOrder = index,
                        createdAt = now,
                        updatedAt = now
                    )
                }
                contentBlockDao.insertAll(entities)
            }

            existingPage.noteId?.let { linkedNoteId ->
                val summary = blocks.firstOrNull { it.plainText.isNotBlank() }
                    ?.plainText
                    ?.take(160)
                    .orEmpty()
                noteDao.updateSummary(
                    id = linkedNoteId,
                    title = cleanTitle,
                    previewText = summary,
                    paperTemplate = paperTemplate.name,
                    updatedAt = now
                )
            }
        }
        storageManager.clearPageDraft(pageId)
    }

    override suspend fun writePageDraft(snapshot: PageDraftSnapshot) {
        storageManager.writePageDraft(snapshot)
    }

    override suspend fun readPageDraft(pageId: Long): PageDraftSnapshot? =
        storageManager.readPageDraft(pageId)

    override suspend fun clearPageDraft(pageId: Long) {
        storageManager.clearPageDraft(pageId)
    }

    override suspend fun importUriAttachment(
        uriString: String,
        fallbackName: String
    ): Pair<String, String>? = storageManager.importUriAttachment(uriString, fallbackName)

    override suspend fun attachTagToNotebook(notebookId: Long, tagName: String, colorArgb: Long) =
        withContext(ioDispatcher) {
            val cleanName = tagName.trim()
            if (cleanName.isEmpty()) return@withContext
            database.withTransaction {
                val existing = tagDao.getByNameIgnoreCase(cleanName)
                val tagId = existing?.id ?: tagDao.insertTag(
                    TagEntity(
                        name = cleanName,
                        colorArgb = colorArgb
                    )
                ).let { inserted ->
                    if (inserted > 0L) inserted else tagDao.getByNameIgnoreCase(cleanName)?.id ?: -1L
                }
                if (tagId > 0L) {
                    tagDao.attachTag(NotebookTagCrossRef(notebookId = notebookId, tagId = tagId))
                }
            }
        }

    override suspend fun detachTagFromNotebook(notebookId: Long, tagId: Long) =
        withContext(ioDispatcher) {
            tagDao.detachTag(notebookId, tagId)
        }

    override suspend fun seedStarterAcademicWorkspace() = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val semesterFolderId = folderDao.insert(
                FolderEntity(
                    name = "Research & Coursework",
                    parentFolderId = null,
                    subject = AcademicSubject.MATHEMATICS.name,
                    colorArgb = AcademicSubject.MATHEMATICS.defaultColorArgb,
                    sortOrder = 0,
                    createdAt = now,
                    updatedAt = now
                )
            )
            val statsFolderId = folderDao.insert(
                FolderEntity(
                    name = "Quantitative Methods",
                    parentFolderId = semesterFolderId,
                    subject = AcademicSubject.STATISTICS.name,
                    colorArgb = AcademicSubject.STATISTICS.defaultColorArgb,
                    sortOrder = 1,
                    createdAt = now,
                    updatedAt = now
                )
            )

            val mathNbId = notebookDao.insert(
                NotebookEntity(
                    title = "Analysis & Linear Algebra",
                    description = "Spectral theorem proofs, inner product spaces & eigenvalues",
                    subject = AcademicSubject.MATHEMATICS.name,
                    folderId = semesterFolderId,
                    coverStyle = CoverStyle.OXFORD_LINEN.name,
                    colorArgb = 0xFF1D3557,
                    paperTemplate = PaperTemplate.GRAPH_MATH.name,
                    sortOrder = 0,
                    pageCount = 2,
                    isFavorite = true,
                    createdAt = now - 3_600_000L,
                    updatedAt = now - 1_800_000L,
                    lastOpenedAt = now - 600_000L
                )
            )
            val statNbId = notebookDao.insert(
                NotebookEntity(
                    title = "Statistical Inference & ANOVA",
                    description = "Linear models, hypothesis tests & variance components",
                    subject = AcademicSubject.STATISTICS.name,
                    folderId = statsFolderId,
                    coverStyle = CoverStyle.CLASSIC_SPINE.name,
                    colorArgb = 0xFF2D6A4F,
                    paperTemplate = PaperTemplate.CORNELL.name,
                    sortOrder = 1,
                    pageCount = 1,
                    isFavorite = true,
                    createdAt = now - 7_200_000L,
                    updatedAt = now - 3_600_000L,
                    lastOpenedAt = now - 1_200_000L
                )
            )
            val physNbId = notebookDao.insert(
                NotebookEntity(
                    title = "Classical Electrodynamics",
                    description = "Maxwell equations, boundary conditions & wave propagation",
                    subject = AcademicSubject.PHYSICS.name,
                    folderId = semesterFolderId,
                    coverStyle = CoverStyle.SCIENTIFIC_MONO.name,
                    colorArgb = 0xFF8C2F39,
                    paperTemplate = PaperTemplate.DOTTED.name,
                    sortOrder = 2,
                    pageCount = 1,
                    isFavorite = false,
                    createdAt = now - 86_400_000L,
                    updatedAt = now - 43_200_000L,
                    lastOpenedAt = now - 21_600_000L
                )
            )

            val mathSecLectures = sectionDao.insert(
                SectionEntity(notebookId = mathNbId, title = "Lectures", sortOrder = 0, createdAt = now, updatedAt = now)
            )
            val mathSecExercises = sectionDao.insert(
                SectionEntity(notebookId = mathNbId, title = "Problem Sets", sortOrder = 1, createdAt = now, updatedAt = now)
            )
            val statSecModels = sectionDao.insert(
                SectionEntity(notebookId = statNbId, title = "Linear Models", sortOrder = 0, createdAt = now, updatedAt = now)
            )
            val physSecFields = sectionDao.insert(
                SectionEntity(notebookId = physNbId, title = "Maxwell Formalism", sortOrder = 0, createdAt = now, updatedAt = now)
            )

            val mathNoteId = noteDao.insert(
                NoteEntity(
                    notebookId = mathNbId,
                    title = "Spectral Theorem Proof Outline",
                    previewText = "Real symmetric matrices admit an orthonormal eigenbasis R^n...",
                    subject = AcademicSubject.MATHEMATICS.name,
                    paperTemplate = PaperTemplate.GRAPH_MATH.name,
                    isFavorite = true,
                    isPinned = true,
                    createdAt = now - 1_800_000L,
                    updatedAt = now - 900_000L,
                    lastOpenedAt = now - 600_000L
                )
            )
            val statNoteId = noteDao.insert(
                NoteEntity(
                    notebookId = statNbId,
                    title = "OLS & Gauss-Markov Assumptions",
                    previewText = "Y = X*beta + epsilon with E[epsilon | X] = 0 and Var = sigma^2 I...",
                    subject = AcademicSubject.STATISTICS.name,
                    paperTemplate = PaperTemplate.CORNELL.name,
                    isFavorite = true,
                    isPinned = true,
                    createdAt = now - 3_600_000L,
                    updatedAt = now - 1_500_000L,
                    lastOpenedAt = now - 1_200_000L
                )
            )
            val physNoteId = noteDao.insert(
                NoteEntity(
                    notebookId = physNbId,
                    title = "Maxwell Equations in Matter",
                    previewText = "Displacement field D = eps0*E + P and boundary conditions...",
                    subject = AcademicSubject.PHYSICS.name,
                    paperTemplate = PaperTemplate.DOTTED.name,
                    isFavorite = false,
                    isPinned = false,
                    createdAt = now - 43_200_000L,
                    updatedAt = now - 28_800_000L,
                    lastOpenedAt = now - 21_600_000L
                )
            )

            val mathPage1Id = pageDao.insert(
                PageEntity(
                    notebookId = mathNbId,
                    sectionId = mathSecLectures,
                    noteId = mathNoteId,
                    title = "Spectral Theorem Proof Outline",
                    pageNumber = 1,
                    paperTemplate = PaperTemplate.GRAPH_MATH.name,
                    isFavorite = true,
                    isPinned = true,
                    createdAt = now - 1_800_000L,
                    updatedAt = now - 900_000L,
                    lastOpenedAt = now - 600_000L
                )
            )
            pageDao.insert(
                PageEntity(
                    notebookId = mathNbId,
                    sectionId = mathSecExercises,
                    title = "Orthogonal Projections Worksheet",
                    pageNumber = 2,
                    paperTemplate = PaperTemplate.GRID.name,
                    createdAt = now - 1_200_000L,
                    updatedAt = now - 800_000L,
                    lastOpenedAt = now - 700_000L
                )
            )
            val statPage1Id = pageDao.insert(
                PageEntity(
                    notebookId = statNbId,
                    sectionId = statSecModels,
                    noteId = statNoteId,
                    title = "OLS & Gauss-Markov Assumptions",
                    pageNumber = 1,
                    paperTemplate = PaperTemplate.CORNELL.name,
                    isFavorite = true,
                    isPinned = true,
                    createdAt = now - 3_600_000L,
                    updatedAt = now - 1_500_000L,
                    lastOpenedAt = now - 1_200_000L
                )
            )
            val physPage1Id = pageDao.insert(
                PageEntity(
                    notebookId = physNbId,
                    sectionId = physSecFields,
                    noteId = physNoteId,
                    title = "Maxwell Equations in Matter",
                    pageNumber = 1,
                    paperTemplate = PaperTemplate.DOTTED.name,
                    createdAt = now - 43_200_000L,
                    updatedAt = now - 28_800_000L,
                    lastOpenedAt = now - 21_600_000L
                )
            )

            contentBlockDao.insertAll(
                listOf(
                    ContentBlockEntity(
                        pageId = mathPage1Id,
                        stableKey = UUID.randomUUID().toString(),
                        blockType = ContentBlockType.RICH_TEXT.name,
                        payloadJson = jsonTextPayload("Every real symmetric operator A = A^T is orthogonally diagonalizable."),
                        plainText = "Every real symmetric operator A = A^T is orthogonally diagonalizable.",
                        sortOrder = 0,
                        createdAt = now,
                        updatedAt = now
                    ),
                    ContentBlockEntity(
                        pageId = mathPage1Id,
                        stableKey = UUID.randomUUID().toString(),
                        blockType = ContentBlockType.EQUATION.name,
                        payloadJson = "{\"latex\":\"A = Q \\\\Lambda Q^T\"}",
                        plainText = "A = Q Lambda Q^T",
                        sortOrder = 1,
                        createdAt = now,
                        updatedAt = now
                    ),
                    ContentBlockEntity(
                        pageId = statPage1Id,
                        stableKey = UUID.randomUUID().toString(),
                        blockType = ContentBlockType.EQUATION.name,
                        payloadJson = "{\"latex\":\"\\\\hat{\\\\beta} = (X^T X)^{-1} X^T Y\"}",
                        plainText = "beta_hat = (X^T X)^(-1) X^T Y",
                        sortOrder = 0,
                        createdAt = now,
                        updatedAt = now
                    ),
                    ContentBlockEntity(
                        pageId = physPage1Id,
                        stableKey = UUID.randomUUID().toString(),
                        blockType = ContentBlockType.RICH_TEXT.name,
                        payloadJson = jsonTextPayload("Displacement field D = eps0 * E + P across dielectric interfaces."),
                        plainText = "Displacement field D = eps0 * E + P across dielectric interfaces.",
                        sortOrder = 0,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            )

            val proofsTagId = tagDao.insertTag(TagEntity(name = "Proofs", colorArgb = 0xFF1D3557))
            val thesisTagId = tagDao.insertTag(TagEntity(name = "Thesis", colorArgb = 0xFF2D6A4F))
            if (proofsTagId > 0L) {
                tagDao.attachTag(NotebookTagCrossRef(notebookId = mathNbId, tagId = proofsTagId))
            }
            if (thesisTagId > 0L) {
                tagDao.attachTag(NotebookTagCrossRef(notebookId = statNbId, tagId = thesisTagId))
            }
        }
    }

    private fun jsonTextPayload(text: String): String {
        val escaped = text.replace("\\", "\\\\").replace("\"", "\\\"")
        return "{\"text\":\"$escaped\"}"
    }
}

@Singleton
class DefaultPreferencesRepository @Inject constructor(
    private val dataSource: UserPreferencesDataSource
) : PreferencesRepository {
    override val preferences: Flow<UserPreferences> = dataSource.preferences
    override suspend fun setThemeMode(mode: ThemeMode) = dataSource.setThemeMode(mode)
    override suspend fun setAccentPreset(preset: AccentPreset) = dataSource.setAccentPreset(preset)
    override suspend fun setOnboardingCompleted(completed: Boolean) =
        dataSource.setOnboardingCompleted(completed)
    override suspend fun setResearcherName(name: String) = dataSource.setResearcherName(name)
    override suspend fun setDefaultPaperTemplate(template: PaperTemplate) =
        dataSource.setDefaultPaperTemplate(template)
    override suspend fun addRecentSearch(query: String) = dataSource.addRecentSearch(query)
    override suspend fun clearRecentSearches() = dataSource.clearRecentSearches()
    override suspend fun setCloudSyncOptIn(enabled: Boolean) = dataSource.setCloudSyncOptIn(enabled)
    override suspend fun setAiOptIn(enabled: Boolean) = dataSource.setAiOptIn(enabled)
    override suspend fun updateStylusPreferences(transform: (StylusPreferences) -> StylusPreferences) =
        dataSource.updateStylusPreferences(transform)
}

private fun FolderEntity.toModel() = Folder(
    id = id,
    name = name,
    parentFolderId = parentFolderId,
    subject = AcademicSubject.fromNameOrDefault(subject),
    colorArgb = colorArgb,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun NotebookEntity.toModel() = Notebook(
    id = id,
    title = title,
    description = description,
    subject = AcademicSubject.fromNameOrDefault(subject),
    folderId = folderId,
    coverStyle = CoverStyle.fromNameOrDefault(coverStyle),
    colorArgb = colorArgb,
    paperTemplate = PaperTemplate.fromNameOrDefault(paperTemplate),
    sortOrder = sortOrder,
    pageCount = pageCount,
    isFavorite = isFavorite,
    isArchived = isArchived,
    isTrashed = isTrashed,
    trashedAt = trashedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    lastOpenedAt = lastOpenedAt
)

private fun NoteWithNotebook.toModel() = NoteItem(
    id = id,
    notebookId = notebookId,
    notebookTitle = notebookTitle,
    title = title,
    previewText = previewText,
    subject = AcademicSubject.fromNameOrDefault(subject),
    paperTemplate = PaperTemplate.fromNameOrDefault(paperTemplate),
    isFavorite = isFavorite,
    isPinned = isPinned,
    isArchived = isArchived,
    isTrashed = isTrashed,
    trashedAt = trashedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    lastOpenedAt = lastOpenedAt
)

private fun SectionEntity.toModel() = Section(
    id = id,
    notebookId = notebookId,
    title = title,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun PageWithStats.toModel() = ScholarPage(
    id = id,
    notebookId = notebookId,
    sectionId = sectionId,
    noteId = noteId,
    title = title,
    pageNumber = pageNumber,
    paperTemplate = PaperTemplate.fromNameOrDefault(paperTemplate),
    widthDp = widthDp,
    heightDp = heightDp,
    backgroundColorArgb = backgroundColorArgb,
    isFavorite = isFavorite,
    isPinned = isPinned,
    isTrashed = isTrashed,
    trashedAt = trashedAt,
    blockCount = blockCount,
    createdAt = createdAt,
    updatedAt = updatedAt,
    lastOpenedAt = lastOpenedAt
)

private fun ContentBlockEntity.toModel() = ContentBlock(
    id = id,
    pageId = pageId,
    stableKey = stableKey,
    blockType = ContentBlockType.fromNameOrDefault(blockType),
    payloadJson = payloadJson,
    plainText = plainText,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun TagEntity.toModel() = Tag(
    id = id,
    name = name,
    colorArgb = colorArgb
)
