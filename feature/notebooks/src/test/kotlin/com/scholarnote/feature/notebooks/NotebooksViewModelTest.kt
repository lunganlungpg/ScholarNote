package com.scholarnote.feature.notebooks

import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.ContentBlock
import com.scholarnote.core.model.ContentBlockDraft
import com.scholarnote.core.model.ContentBlockType
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.GlobalSearchResults
import com.scholarnote.core.model.LibraryBucket
import com.scholarnote.core.model.LibraryViewMode
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.NotebookSortOption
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotebooksViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `nested folder navigation updates breadcrumbs and navigateUp walks back`() = runTest {
        val repo = FakeNotebooksRepository()
        val prefs = FakeNotebooksPrefs()
        val viewModel = NotebooksViewModel(repo, prefs)
        val collectJob = backgroundScope.launch(testDispatcher) {
            viewModel.uiState.collect()
        }

        assertEquals(listOf(10L), viewModel.uiState.value.childFolders.map { it.id })
        assertEquals(listOf(1L, 2L), viewModel.uiState.value.visibleNotebooks.map { it.id })

        viewModel.navigateToFolder(20L)
        assertEquals(listOf("Science", "Physics"), viewModel.uiState.value.breadcrumbs.map { it.name })
        assertEquals(listOf(3L), viewModel.uiState.value.visibleNotebooks.map { it.id })

        viewModel.navigateUp()
        assertEquals(10L, viewModel.uiState.value.currentFolderId)
        assertEquals(listOf("Science"), viewModel.uiState.value.breadcrumbs.map { it.name })

        viewModel.navigateUp()
        assertEquals(null, viewModel.uiState.value.currentFolderId)
        collectJob.cancel()
    }

    @Test
    fun `moveNotebookEarlier and moveNotebookLater swap adjacent notebooks in view`() = runTest {
        val repo = FakeNotebooksRepository()
        val prefs = FakeNotebooksPrefs()
        val viewModel = NotebooksViewModel(repo, prefs)
        val collectJob = backgroundScope.launch(testDispatcher) {
            viewModel.uiState.collect()
        }

        viewModel.moveNotebookLater(1L)
        assertEquals(1L to 2L, repo.lastSwap)

        viewModel.moveNotebookEarlier(2L)
        assertEquals(2L to 1L, repo.lastSwap)

        collectJob.cancel()
    }

    @Test
    fun `sort filter viewMode and bucket trash switch cleanly`() = runTest {
        val repo = FakeNotebooksRepository()
        val prefs = FakeNotebooksPrefs()
        val viewModel = NotebooksViewModel(repo, prefs)
        val collectJob = backgroundScope.launch(testDispatcher) {
            viewModel.uiState.collect()
        }

        assertEquals(LibraryViewMode.GRID, viewModel.uiState.value.viewMode)
        viewModel.toggleViewMode()
        assertEquals(LibraryViewMode.LIST, viewModel.uiState.value.viewMode)

        viewModel.setSortOption(NotebookSortOption.NEWEST_CREATED)
        assertEquals(listOf(2L, 1L), viewModel.uiState.value.visibleNotebooks.map { it.id })

        viewModel.setLibraryQuery("II")
        assertEquals(listOf(2L), viewModel.uiState.value.visibleNotebooks.map { it.id })

        viewModel.setLibraryQuery("")
        viewModel.selectBucket(LibraryBucket.TRASH)
        assertEquals(listOf(99L), viewModel.uiState.value.visibleNotebooks.map { it.id })

        collectJob.cancel()
    }
}

private class FakeNotebooksPrefs : PreferencesRepository {
    override val preferences: Flow<UserPreferences> = MutableStateFlow(UserPreferences())
    override suspend fun setThemeMode(mode: ThemeMode) {}
    override suspend fun setAccentPreset(preset: AccentPreset) {}
    override suspend fun setOnboardingCompleted(completed: Boolean) {}
    override suspend fun setResearcherName(name: String) {}
    override suspend fun setDefaultPaperTemplate(template: PaperTemplate) {}
    override suspend fun addRecentSearch(query: String) {}
    override suspend fun clearRecentSearches() {}
    override suspend fun setCloudSyncOptIn(enabled: Boolean) {}
    override suspend fun setAiOptIn(enabled: Boolean) {}
    override suspend fun updateStylusPreferences(transform: (StylusPreferences) -> StylusPreferences) {}
}

private class FakeNotebooksRepository : ScholarRepository {
    var lastSwap: Pair<Long, Long>? = null

    private val folders = MutableStateFlow(
        listOf(
            Folder(10L, "Science", null, AcademicSubject.PHYSICS, 0xFF1E3A5F, 0, 1L, 1L),
            Folder(20L, "Physics", 10L, AcademicSubject.PHYSICS, 0xFF1E3A5F, 0, 1L, 1L)
        )
    )

    private val active = MutableStateFlow(
        listOf(
            Notebook(1L, "Calculus I", "", AcademicSubject.MATHEMATICS, null, CoverStyle.CLASSIC_SPINE, 0xFF1E3A5F, PaperTemplate.GRID, 0, 1, false, false, false, null, 100L, 100L, 100L),
            Notebook(2L, "Calculus II", "", AcademicSubject.MATHEMATICS, null, CoverStyle.CLASSIC_SPINE, 0xFF1E3A5F, PaperTemplate.GRID, 1, 1, false, false, false, null, 200L, 200L, 200L),
            Notebook(3L, "Electrodynamics", "", AcademicSubject.PHYSICS, 20L, CoverStyle.CLASSIC_SPINE, 0xFF2C5282, PaperTemplate.DOTTED, 2, 1, false, false, false, null, 300L, 300L, 300L)
        )
    )

    private val trashed = MutableStateFlow(
        listOf(
            Notebook(99L, "Old Draft", "", AcademicSubject.OTHER, null, CoverStyle.CLASSIC_SPINE, 0xFF334155, PaperTemplate.BLANK, 3, 1, false, false, true, 500L, 50L, 50L, 50L)
        )
    )

    override fun observeFolders(): Flow<List<Folder>> = folders
    override fun observeActiveNotebooks(): Flow<List<Notebook>> = active
    override fun observeArchivedNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeTrashedNotebooks(): Flow<List<Notebook>> = trashed
    override fun observeRecentNotebooks(limit: Int): Flow<List<Notebook>> = active
    override fun observeFavoriteNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeNotebook(notebookId: Long): Flow<Notebook?> = MutableStateFlow(null)
    override fun observeNotesForNotebook(notebookId: Long): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeRecentNotes(limit: Int): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observePinnedNotes(): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeFavoriteNotes(): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeSections(notebookId: Long): Flow<List<Section>> = MutableStateFlow(emptyList())
    override fun observePages(notebookId: Long): Flow<List<ScholarPage>> = MutableStateFlow(emptyList())
    override fun observePage(pageId: Long): Flow<ScholarPage?> = MutableStateFlow(null)
    override fun observeContentBlocks(pageId: Long): Flow<List<ContentBlock>> = MutableStateFlow(emptyList())
    override fun observeAllTags(): Flow<List<Tag>> = MutableStateFlow(emptyList())
    override fun observeTagsForNotebook(notebookId: Long): Flow<List<Tag>> = MutableStateFlow(emptyList())
    override fun observeStorageSummary(): Flow<StorageSummary> =
        MutableStateFlow(StorageSummary(0L, 0L, 0L, 3, 0, 2))
    override fun searchGlobal(query: String): Flow<GlobalSearchResults> =
        MutableStateFlow(GlobalSearchResults(query, emptyList(), emptyList(), emptyList()))

    override suspend fun createFolder(name: String, parentFolderId: Long?, subject: AcademicSubject, colorArgb: Long): Long = 0L
    override suspend fun renameFolder(folderId: Long, newName: String) {}
    override suspend fun deleteFolder(folderId: Long) {}
    override suspend fun createNotebook(title: String, subject: AcademicSubject, folderId: Long?, coverStyle: CoverStyle, colorArgb: Long, paperTemplate: PaperTemplate, description: String): Long = 0L
    override suspend fun updateNotebook(notebookId: Long, title: String, subject: AcademicSubject, folderId: Long?, coverStyle: CoverStyle, colorArgb: Long, paperTemplate: PaperTemplate, description: String) {}
    override suspend fun duplicateNotebook(notebookId: Long): Long? = null
    override suspend fun swapNotebookOrder(firstId: Long, secondId: Long) {
        lastSwap = firstId to secondId
    }
    override suspend fun toggleNotebookFavorite(notebookId: Long, isFavorite: Boolean) {}
    override suspend fun setNotebookArchived(notebookId: Long, archived: Boolean) {}
    override suspend fun moveNotebookToTrash(notebookId: Long) {}
    override suspend fun restoreNotebookFromTrash(notebookId: Long) {}
    override suspend fun emptyNotebookTrash() {}
    override suspend fun deleteNotebook(notebookId: Long) {}
    override suspend fun markNotebookOpened(notebookId: Long) {}
    override suspend fun createNote(notebookId: Long, title: String, previewText: String, paperTemplate: PaperTemplate?): Long = 0L
    override suspend fun toggleNoteFavorite(noteId: Long, isFavorite: Boolean) {}
    override suspend fun toggleNotePinned(noteId: Long, isPinned: Boolean) {}
    override suspend fun deleteNote(noteId: Long) {}
    override suspend fun markNoteOpened(noteId: Long) {}
    override suspend fun createSection(notebookId: Long, title: String): Long = 0L
    override suspend fun renameSection(sectionId: Long, newTitle: String) {}
    override suspend fun swapSectionOrder(firstSectionId: Long, secondSectionId: Long) {}
    override suspend fun deleteSection(sectionId: Long) {}
    override suspend fun createPage(notebookId: Long, sectionId: Long?, title: String, paperTemplate: PaperTemplate?, pageSize: PageSizePreset, backgroundColorArgb: Long): Long = 0L
    override suspend fun duplicatePage(pageId: Long): Long? = null
    override suspend fun swapPageOrder(firstPageId: Long, secondPageId: Long) {}
    override suspend fun updatePageAppearance(pageId: Long, title: String?, paperTemplate: PaperTemplate?, backgroundColorArgb: Long?) {}
    override suspend fun togglePageFavorite(pageId: Long, isFavorite: Boolean) {}
    override suspend fun deletePage(pageId: Long) {}
    override suspend fun addContentBlock(pageId: Long, blockType: ContentBlockType, payloadJson: String, plainText: String): Long = 0L
    override suspend fun updateContentBlock(blockId: Long, payloadJson: String, plainText: String) {}
    override suspend fun swapBlockOrder(firstBlockId: Long, secondBlockId: Long) {}
    override suspend fun deleteContentBlock(blockId: Long) {}
    override suspend fun markPageOpened(pageId: Long) {}
    override suspend fun savePageContent(pageId: Long, title: String, paperTemplate: PaperTemplate, backgroundColorArgb: Long, blocks: List<ContentBlockDraft>) {}
    override suspend fun writePageDraft(snapshot: PageDraftSnapshot) {}
    override suspend fun readPageDraft(pageId: Long): PageDraftSnapshot? = null
    override suspend fun clearPageDraft(pageId: Long) {}
    override suspend fun importUriAttachment(uriString: String, fallbackName: String): Pair<String, String>? = null
    override suspend fun attachTagToNotebook(notebookId: Long, tagName: String, colorArgb: Long) {}
    override suspend fun detachTagFromNotebook(notebookId: Long, tagId: Long) {}
    override suspend fun seedStarterAcademicWorkspace() {}
}
