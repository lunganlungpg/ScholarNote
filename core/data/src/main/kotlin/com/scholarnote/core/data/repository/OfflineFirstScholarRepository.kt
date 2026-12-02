package com.scholarnote.core.data.repository

import androidx.room.withTransaction
import com.scholarnote.core.common.IoDispatcher
import com.scholarnote.core.database.ScholarNoteDatabase
import com.scholarnote.core.database.dao.FolderDao
import com.scholarnote.core.database.dao.NoteDao
import com.scholarnote.core.database.dao.NoteWithNotebook
import com.scholarnote.core.database.dao.NotebookDao
import com.scholarnote.core.database.di.DatabaseModule
import com.scholarnote.core.database.entity.FolderEntity
import com.scholarnote.core.database.entity.NoteEntity
import com.scholarnote.core.database.entity.NotebookEntity
import com.scholarnote.core.datastore.UserPreferencesDataSource
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.GlobalSearchResults
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.StorageSummary
import com.scholarnote.core.model.ThemeMode
import com.scholarnote.core.model.UserPreferences
import com.scholarnote.core.storage.LocalStorageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineFirstScholarRepository @Inject constructor(
    private val database: ScholarNoteDatabase,
    private val folderDao: FolderDao,
    private val notebookDao: NotebookDao,
    private val noteDao: NoteDao,
    private val storageManager: LocalStorageManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ScholarRepository {

    override fun observeFolders(): Flow<List<Folder>> =
        folderDao.observeAllFolders().map { list -> list.map { it.toModel() } }

    override fun observeActiveNotebooks(): Flow<List<Notebook>> =
        notebookDao.observeActiveNotebooks().map { list -> list.map { it.toModel() } }

    override fun observeArchivedNotebooks(): Flow<List<Notebook>> =
        notebookDao.observeArchivedNotebooks().map { list -> list.map { it.toModel() } }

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

    override fun observeStorageSummary(): Flow<StorageSummary> = combine(
        notebookDao.observeActiveCount(),
        noteDao.observeNoteCount(),
        folderDao.observeFolderCount()
    ) { nbCount, noteCount, folderCount ->
        val disk = storageManager.measureDiskUsage(DatabaseModule.DB_NAME)
        StorageSummary(
            totalUsedBytes = disk.totalBytes,
            databaseBytes = disk.databaseBytes,
            filesBytes = disk.filesBytes,
            notebookCount = nbCount,
            noteCount = noteCount,
            folderCount = folderCount
        )
    }.flowOn(ioDispatcher)

    override fun searchGlobal(query: String): Flow<GlobalSearchResults> {
        val q = query.trim()
        return combine(
            notebookDao.searchNotebooks(q),
            noteDao.searchNotes(q),
            folderDao.searchFolders(q)
        ) { notebooks, notes, folders ->
            GlobalSearchResults(
                query = q,
                notebooks = notebooks.map { it.toModel() },
                notes = notes.map { it.toModel() },
                folders = folders.map { it.toModel() }
            )
        }.flowOn(ioDispatcher)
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
        paperTemplate: PaperTemplate
    ): Long = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val nextOrder = notebookDao.nextSortOrder()
            notebookDao.insert(
                NotebookEntity(
                    title = title.trim().ifBlank { "${subject.displayName} Notebook" },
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
        }
    }

    override suspend fun updateNotebook(
        notebookId: Long,
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate
    ) = withContext(ioDispatcher) {
        val existing = notebookDao.getById(notebookId) ?: return@withContext
        notebookDao.update(
            existing.copy(
                title = title.trim().ifBlank { existing.title },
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
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )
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
            val id = noteDao.insert(
                NoteEntity(
                    notebookId = notebookId,
                    title = title.trim().ifBlank { "Untitled Page" },
                    previewText = previewText.trim(),
                    subject = resolvedSubject,
                    paperTemplate = resolvedTemplate,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now
                )
            )
            nb?.let {
                notebookDao.update(
                    it.copy(
                        pageCount = it.pageCount + 1,
                        updatedAt = now,
                        lastOpenedAt = now
                    )
                )
            }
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
                    subject = AcademicSubject.MATHEMATICS.name,
                    folderId = semesterFolderId,
                    coverStyle = CoverStyle.OXFORD_LINEN.name,
                    colorArgb = 0xFF1D3557,
                    paperTemplate = PaperTemplate.GRAPH_MATH.name,
                    sortOrder = 0,
                    pageCount = 12,
                    isFavorite = true,
                    createdAt = now - 3_600_000L,
                    updatedAt = now - 1_800_000L,
                    lastOpenedAt = now - 600_000L
                )
            )
            val statNbId = notebookDao.insert(
                NotebookEntity(
                    title = "Statistical Inference & ANOVA",
                    subject = AcademicSubject.STATISTICS.name,
                    folderId = statsFolderId,
                    coverStyle = CoverStyle.CLASSIC_SPINE.name,
                    colorArgb = 0xFF2D6A4F,
                    paperTemplate = PaperTemplate.CORNELL.name,
                    sortOrder = 1,
                    pageCount = 8,
                    isFavorite = true,
                    createdAt = now - 7_200_000L,
                    updatedAt = now - 3_600_000L,
                    lastOpenedAt = now - 1_200_000L
                )
            )
            val physNbId = notebookDao.insert(
                NotebookEntity(
                    title = "Classical Electrodynamics",
                    subject = AcademicSubject.PHYSICS.name,
                    folderId = semesterFolderId,
                    coverStyle = CoverStyle.SCIENTIFIC_MONO.name,
                    colorArgb = 0xFF8C2F39,
                    paperTemplate = PaperTemplate.DOTTED.name,
                    sortOrder = 2,
                    pageCount = 6,
                    isFavorite = false,
                    createdAt = now - 86_400_000L,
                    updatedAt = now - 43_200_000L,
                    lastOpenedAt = now - 21_600_000L
                )
            )

            noteDao.insertAll(
                listOf(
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
                    ),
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
                    ),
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
            )
        }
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
    subject = AcademicSubject.fromNameOrDefault(subject),
    folderId = folderId,
    coverStyle = CoverStyle.fromNameOrDefault(coverStyle),
    colorArgb = colorArgb,
    paperTemplate = PaperTemplate.fromNameOrDefault(paperTemplate),
    sortOrder = sortOrder,
    pageCount = pageCount,
    isFavorite = isFavorite,
    isArchived = isArchived,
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
    createdAt = createdAt,
    updatedAt = updatedAt,
    lastOpenedAt = lastOpenedAt
)
