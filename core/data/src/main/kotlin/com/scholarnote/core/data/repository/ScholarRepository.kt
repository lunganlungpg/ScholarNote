package com.scholarnote.core.data.repository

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
import kotlinx.coroutines.flow.Flow

interface ScholarRepository {
    fun observeFolders(): Flow<List<Folder>>
    fun observeActiveNotebooks(): Flow<List<Notebook>>
    fun observeArchivedNotebooks(): Flow<List<Notebook>>
    fun observeTrashedNotebooks(): Flow<List<Notebook>>
    fun observeRecentNotebooks(limit: Int = 8): Flow<List<Notebook>>
    fun observeFavoriteNotebooks(): Flow<List<Notebook>>
    fun observeNotebook(notebookId: Long): Flow<Notebook?>
    fun observeNotesForNotebook(notebookId: Long): Flow<List<NoteItem>>
    fun observeRecentNotes(limit: Int = 10): Flow<List<NoteItem>>
    fun observePinnedNotes(): Flow<List<NoteItem>>
    fun observeFavoriteNotes(): Flow<List<NoteItem>>
    fun observeSections(notebookId: Long): Flow<List<Section>>
    fun observePages(notebookId: Long): Flow<List<ScholarPage>>
    fun observePage(pageId: Long): Flow<ScholarPage?>
    fun observeContentBlocks(pageId: Long): Flow<List<ContentBlock>>
    fun observeAllTags(): Flow<List<Tag>>
    fun observeTagsForNotebook(notebookId: Long): Flow<List<Tag>>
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
        paperTemplate: PaperTemplate,
        description: String = ""
    ): Long

    suspend fun updateNotebook(
        notebookId: Long,
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate,
        description: String = ""
    )

    suspend fun duplicateNotebook(notebookId: Long): Long?
    suspend fun swapNotebookOrder(firstId: Long, secondId: Long)
    suspend fun toggleNotebookFavorite(notebookId: Long, isFavorite: Boolean)
    suspend fun setNotebookArchived(notebookId: Long, archived: Boolean)
    suspend fun moveNotebookToTrash(notebookId: Long)
    suspend fun restoreNotebookFromTrash(notebookId: Long)
    suspend fun emptyNotebookTrash()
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

    suspend fun createSection(notebookId: Long, title: String): Long
    suspend fun renameSection(sectionId: Long, newTitle: String)
    suspend fun swapSectionOrder(firstSectionId: Long, secondSectionId: Long)
    suspend fun deleteSection(sectionId: Long)

    suspend fun createPage(
        notebookId: Long,
        sectionId: Long?,
        title: String,
        paperTemplate: PaperTemplate? = null,
        pageSize: PageSizePreset = PageSizePreset.A4,
        backgroundColorArgb: Long = 0xFFFFFFFF
    ): Long

    suspend fun duplicatePage(pageId: Long): Long?
    suspend fun swapPageOrder(firstPageId: Long, secondPageId: Long)
    suspend fun updatePageAppearance(
        pageId: Long,
        title: String? = null,
        paperTemplate: PaperTemplate? = null,
        backgroundColorArgb: Long? = null
    )
    suspend fun togglePageFavorite(pageId: Long, isFavorite: Boolean)
    suspend fun deletePage(pageId: Long)

    suspend fun addContentBlock(
        pageId: Long,
        blockType: ContentBlockType,
        payloadJson: String,
        plainText: String
    ): Long

    suspend fun updateContentBlock(
        blockId: Long,
        payloadJson: String,
        plainText: String
    )

    suspend fun swapBlockOrder(firstBlockId: Long, secondBlockId: Long)
    suspend fun deleteContentBlock(blockId: Long)

    suspend fun markPageOpened(pageId: Long)
    suspend fun savePageContent(
        pageId: Long,
        title: String,
        paperTemplate: PaperTemplate,
        backgroundColorArgb: Long,
        blocks: List<ContentBlockDraft>
    )
    suspend fun writePageDraft(snapshot: PageDraftSnapshot)
    suspend fun readPageDraft(pageId: Long): PageDraftSnapshot?
    suspend fun clearPageDraft(pageId: Long)
    suspend fun importUriAttachment(uriString: String, fallbackName: String): Pair<String, String>?

    suspend fun attachTagToNotebook(notebookId: Long, tagName: String, colorArgb: Long)
    suspend fun detachTagFromNotebook(notebookId: Long, tagId: Long)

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
    suspend fun updateStylusPreferences(transform: (StylusPreferences) -> StylusPreferences)
}
