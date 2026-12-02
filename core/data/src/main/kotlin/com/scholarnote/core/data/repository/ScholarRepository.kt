package com.scholarnote.core.data.repository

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
import kotlinx.coroutines.flow.Flow

interface ScholarRepository {
    fun observeFolders(): Flow<List<Folder>>
    fun observeActiveNotebooks(): Flow<List<Notebook>>
    fun observeArchivedNotebooks(): Flow<List<Notebook>>
    fun observeRecentNotebooks(limit: Int = 8): Flow<List<Notebook>>
    fun observeFavoriteNotebooks(): Flow<List<Notebook>>
    fun observeNotebook(notebookId: Long): Flow<Notebook?>
    fun observeNotesForNotebook(notebookId: Long): Flow<List<NoteItem>>
    fun observeRecentNotes(limit: Int = 10): Flow<List<NoteItem>>
    fun observePinnedNotes(): Flow<List<NoteItem>>
    fun observeFavoriteNotes(): Flow<List<NoteItem>>
    fun observeStorageSummary(): Flow<StorageSummary>
    fun searchGlobal(query: String): Flow<GlobalSearchResults>

    suspend fun createFolder(
        name: String,
        parentFolderId: Long?,
        subject: AcademicSubject,
        colorArgb: Long
    ): Long

    suspend fun renameFolder(folderId: Long, newName: String)
    suspend fun deleteFolder(folderId: Long)

    suspend fun createNotebook(
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate
    ): Long

    suspend fun updateNotebook(
        notebookId: Long,
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate
    )

    suspend fun duplicateNotebook(notebookId: Long): Long?
    suspend fun swapNotebookOrder(firstId: Long, secondId: Long)
    suspend fun toggleNotebookFavorite(notebookId: Long, isFavorite: Boolean)
    suspend fun setNotebookArchived(notebookId: Long, archived: Boolean)
    suspend fun deleteNotebook(notebookId: Long)
    suspend fun markNotebookOpened(notebookId: Long)

    suspend fun createNote(
        notebookId: Long,
        title: String,
        previewText: String,
        paperTemplate: PaperTemplate? = null
    ): Long

    suspend fun toggleNoteFavorite(noteId: Long, isFavorite: Boolean)
    suspend fun toggleNotePinned(noteId: Long, isPinned: Boolean)
    suspend fun deleteNote(noteId: Long)
    suspend fun markNoteOpened(noteId: Long)

    suspend fun seedStarterAcademicWorkspace()
}

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAccentPreset(preset: AccentPreset)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setResearcherName(name: String)
    suspend fun setDefaultPaperTemplate(template: PaperTemplate)
    suspend fun addRecentSearch(query: String)
    suspend fun clearRecentSearches()
    suspend fun setCloudSyncOptIn(enabled: Boolean)
    suspend fun setAiOptIn(enabled: Boolean)
}
