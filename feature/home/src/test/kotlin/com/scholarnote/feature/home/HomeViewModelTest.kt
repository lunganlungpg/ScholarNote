package com.scholarnote.feature.home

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
    fun `subject filter filters recent notebooks while preserving allActiveNotebooks`() = runTest {
        val repo = FakeHomeRepository()
        val prefs = FakeHomePreferencesRepository()
        val viewModel = HomeViewModel(repo, prefs)
        val collectJob = backgroundScope.launch(testDispatcher) {
            viewModel.uiState.collect()
        }

        assertEquals(2, viewModel.uiState.value.recentNotebooks.size)

        viewModel.selectSubject(AcademicSubject.STATISTICS)
        assertEquals(1, viewModel.uiState.value.recentNotebooks.size)
        assertEquals("Regression", viewModel.uiState.value.recentNotebooks.first().title)
        assertEquals(2, viewModel.uiState.value.allActiveNotebooks.size)

        collectJob.cancel()
    }

    @Test
    fun `completeOnboarding seeds workspace only when requested`() = runTest {
        val repo = FakeHomeRepository()
        val prefs = FakeHomePreferencesRepository()
        val viewModel = HomeViewModel(repo, prefs)

        viewModel.completeOnboarding(
            researcherName = "Dr. Lin",
            themeMode = ThemeMode.WARM_PAPER,
            accentPreset = AccentPreset.FOREST_SAGE,
            createStarterWorkspace = true
        )

        assertTrue(repo.seeded)
        assertTrue(prefs.state.value.onboardingCompleted)
        assertEquals("Dr. Lin", prefs.state.value.researcherName)
        assertEquals(ThemeMode.WARM_PAPER, prefs.state.value.themeMode)
        assertEquals(AccentPreset.FOREST_SAGE, prefs.state.value.accentPreset)

        val repoBlank = FakeHomeRepository()
        val prefsBlank = FakeHomePreferencesRepository()
        val blankVm = HomeViewModel(repoBlank, prefsBlank)
        blankVm.completeOnboarding(
            researcherName = "",
            themeMode = ThemeMode.LIGHT,
            accentPreset = AccentPreset.OXFORD_NAVY,
            createStarterWorkspace = false
        )
        assertFalse(repoBlank.seeded)
        assertTrue(prefsBlank.state.value.onboardingCompleted)
        assertEquals("Researcher", prefsBlank.state.value.researcherName)
    }

    @Test
    fun `recentlyEditedNotes sorts notes by updatedAt descending`() = runTest {
        val repo = FakeHomeRepository()
        val prefs = FakeHomePreferencesRepository()
        val viewModel = HomeViewModel(repo, prefs)
        val collectJob = backgroundScope.launch(testDispatcher) {
            viewModel.uiState.collect()
        }

        val editedIds = viewModel.uiState.value.recentlyEditedNotes.map { it.id }
        assertEquals(listOf(102L, 101L), editedIds)

        viewModel.selectSubject(AcademicSubject.MATHEMATICS)
        assertEquals(listOf(101L), viewModel.uiState.value.recentlyEditedNotes.map { it.id })

        collectJob.cancel()
    }
}

private class FakeHomePreferencesRepository : PreferencesRepository {
    val state = MutableStateFlow(UserPreferences())
    override val preferences: Flow<UserPreferences> = state

    override suspend fun setThemeMode(mode: ThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun setAccentPreset(preset: AccentPreset) {
        state.value = state.value.copy(accentPreset = preset)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        state.value = state.value.copy(onboardingCompleted = completed)
    }

    override suspend fun setResearcherName(name: String) {
        state.value = state.value.copy(researcherName = name)
    }

    override suspend fun setDefaultPaperTemplate(template: PaperTemplate) {
        state.value = state.value.copy(defaultPaperTemplate = template)
    }

    override suspend fun addRecentSearch(query: String) {}
    override suspend fun clearRecentSearches() {}
    override suspend fun setCloudSyncOptIn(enabled: Boolean) {}
    override suspend fun setAiOptIn(enabled: Boolean) {}
    override suspend fun updateStylusPreferences(transform: (StylusPreferences) -> StylusPreferences) {}
}

private class FakeHomeRepository : ScholarRepository {
    var seeded = false

    private val notebooks = MutableStateFlow(
        listOf(
            Notebook(
                id = 1L,
                title = "Linear Algebra",
                subject = AcademicSubject.MATHEMATICS,
                folderId = null,
                coverStyle = CoverStyle.CLASSIC_SPINE,
                colorArgb = AcademicSubject.MATHEMATICS.defaultColorArgb,
                paperTemplate = PaperTemplate.GRID,
                sortOrder = 1,
                pageCount = 1,
                isFavorite = false,
                isArchived = false,
                createdAt = 100L,
                updatedAt = 100L,
                lastOpenedAt = 100L
            ),
            Notebook(
                id = 2L,
                title = "Regression",
                subject = AcademicSubject.STATISTICS,
                folderId = null,
                coverStyle = CoverStyle.OXFORD_LINEN,
                colorArgb = AcademicSubject.STATISTICS.defaultColorArgb,
                paperTemplate = PaperTemplate.DOTTED,
                sortOrder = 2,
                pageCount = 1,
                isFavorite = true,
                isArchived = false,
                createdAt = 200L,
                updatedAt = 200L,
                lastOpenedAt = 200L
            )
        )
    )

    private val notes = MutableStateFlow(
        listOf(
            NoteItem(
                id = 101L,
                notebookId = 1L,
                notebookTitle = "Linear Algebra",
                title = "Eigenvalues",
                previewText = "Spectral theory",
                subject = AcademicSubject.MATHEMATICS,
                paperTemplate = PaperTemplate.GRID,
                isFavorite = false,
                isPinned = false,
                isArchived = false,
                createdAt = 10L,
                updatedAt = 300L,
                lastOpenedAt = 500L
            ),
            NoteItem(
                id = 102L,
                notebookId = 2L,
                notebookTitle = "Regression",
                title = "ANOVA F-test",
                previewText = "Variance decomposition",
                subject = AcademicSubject.STATISTICS,
                paperTemplate = PaperTemplate.DOTTED,
                isFavorite = true,
                isPinned = true,
                isArchived = false,
                createdAt = 20L,
                updatedAt = 900L,
                lastOpenedAt = 200L
            )
        )
    )

    override fun observeFolders(): Flow<List<Folder>> = MutableStateFlow(emptyList())
    override fun observeActiveNotebooks(): Flow<List<Notebook>> = notebooks
    override fun observeArchivedNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeTrashedNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeRecentNotebooks(limit: Int): Flow<List<Notebook>> = notebooks
    override fun observeFavoriteNotebooks(): Flow<List<Notebook>> =
        notebooks.map { list -> list.filter { it.isFavorite } }
    override fun observeNotebook(notebookId: Long): Flow<Notebook?> =
        notebooks.map { list -> list.firstOrNull { it.id == notebookId } }
    override fun observeNotesForNotebook(notebookId: Long): Flow<List<NoteItem>> =
        MutableStateFlow(emptyList())
    override fun observeRecentNotes(limit: Int): Flow<List<NoteItem>> = notes
    override fun observePinnedNotes(): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeFavoriteNotes(): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeSections(notebookId: Long): Flow<List<Section>> = MutableStateFlow(emptyList())
    override fun observePages(notebookId: Long): Flow<List<ScholarPage>> = MutableStateFlow(emptyList())
    override fun observePage(pageId: Long): Flow<ScholarPage?> = MutableStateFlow(null)
    override fun observeContentBlocks(pageId: Long): Flow<List<ContentBlock>> = MutableStateFlow(emptyList())
    override fun observeAllTags(): Flow<List<Tag>> = MutableStateFlow(emptyList())
    override fun observeTagsForNotebook(notebookId: Long): Flow<List<Tag>> = MutableStateFlow(emptyList())
    override fun observeStorageSummary(): Flow<StorageSummary> =
        MutableStateFlow(StorageSummary(0L, 0L, 0L, 2, 0, 0))
    override fun searchGlobal(query: String): Flow<GlobalSearchResults> =
        MutableStateFlow(GlobalSearchResults(query, emptyList(), emptyList(), emptyList()))

    override suspend fun createFolder(
        name: String,
        parentFolderId: Long?,
        subject: AcademicSubject,
        colorArgb: Long
    ): Long = 1L
    override suspend fun renameFolder(folderId: Long, newName: String) {}
    override suspend fun deleteFolder(folderId: Long) {}
    override suspend fun createNotebook(
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate,
        description: String
    ): Long = 3L
    override suspend fun updateNotebook(
        notebookId: Long,
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate,
        description: String
    ) {}
    override suspend fun duplicateNotebook(notebookId: Long): Long? = null
    override suspend fun swapNotebookOrder(firstId: Long, secondId: Long) {}
    override suspend fun toggleNotebookFavorite(notebookId: Long, isFavorite: Boolean) {}
    override suspend fun setNotebookArchived(notebookId: Long, archived: Boolean) {}
    override suspend fun moveNotebookToTrash(notebookId: Long) {}
    override suspend fun restoreNotebookFromTrash(notebookId: Long) {}
    override suspend fun emptyNotebookTrash() {}
    override suspend fun deleteNotebook(notebookId: Long) {}
    override suspend fun markNotebookOpened(notebookId: Long) {}
    override suspend fun createNote(
        notebookId: Long,
        title: String,
        previewText: String,
        paperTemplate: PaperTemplate?
    ): Long = 1L
    override suspend fun toggleNoteFavorite(noteId: Long, isFavorite: Boolean) {}
    override suspend fun toggleNotePinned(noteId: Long, isPinned: Boolean) {}
    override suspend fun deleteNote(noteId: Long) {}
    override suspend fun markNoteOpened(noteId: Long) {}
    override suspend fun createSection(notebookId: Long, title: String): Long = 1L
    override suspend fun renameSection(sectionId: Long, newTitle: String) {}
    override suspend fun swapSectionOrder(firstSectionId: Long, secondSectionId: Long) {}
    override suspend fun deleteSection(sectionId: Long) {}
    override suspend fun createPage(
        notebookId: Long,
        sectionId: Long?,
        title: String,
        paperTemplate: PaperTemplate?,
        pageSize: PageSizePreset,
        backgroundColorArgb: Long
    ): Long = 1L
    override suspend fun duplicatePage(pageId: Long): Long? = null
    override suspend fun swapPageOrder(firstPageId: Long, secondPageId: Long) {}
    override suspend fun updatePageAppearance(
        pageId: Long,
        title: String?,
        paperTemplate: PaperTemplate?,
        backgroundColorArgb: Long?
    ) {}
    override suspend fun togglePageFavorite(pageId: Long, isFavorite: Boolean) {}
    override suspend fun deletePage(pageId: Long) {}
    override suspend fun addContentBlock(
        pageId: Long,
        blockType: ContentBlockType,
        payloadJson: String,
        plainText: String
    ): Long = 1L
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
    override suspend fun seedStarterAcademicWorkspace() {
        seeded = true
    }
}
