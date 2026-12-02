package com.scholarnote.feature.editor

import androidx.lifecycle.SavedStateHandle
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.data.stylus.StylusSettingsGateway
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.CanvasToolMode
import com.scholarnote.core.model.ContentBlock
import com.scholarnote.core.model.ContentBlockDraft
import com.scholarnote.core.model.ContentBlockType
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.GlobalSearchResults
import com.scholarnote.core.model.InkPoint
import com.scholarnote.core.model.InkStroke
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.PageDraftSnapshot
import com.scholarnote.core.model.PageSizePreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.PenToolType
import com.scholarnote.core.model.RichSpanOps
import com.scholarnote.core.model.SaveStatus
import com.scholarnote.core.model.ScholarPage
import com.scholarnote.core.model.Section
import com.scholarnote.core.model.StorageSummary
import com.scholarnote.core.model.StylusPreferences
import com.scholarnote.core.model.SystemStylusProfile
import com.scholarnote.core.model.Tag
import com.scholarnote.core.model.ThemeMode
import com.scholarnote.core.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PageEditorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `debounced autosave commits edits and clears crash draft`() = runTest {
        val repo = FakeEditorRepository()
        val vm = PageEditorViewModel(
            savedStateHandle = SavedStateHandle(mapOf("pageId" to 10L)),
            scholarRepository = repo,
            preferencesRepository = FakePreferencesRepository(),
            stylusSettingsGateway = FakeStylusSettingsGateway()
        )
        runCurrent()

        assertTrue(vm.uiState.value.isLoaded)
        val blockKey = vm.uiState.value.blocks.first().stableKey

        vm.updateRichText(blockKey, "Updated variance derivation", 0, 7)
        vm.toggleBold()
        runCurrent()

        assertEquals(SaveStatus.UNSAVED_CHANGES, vm.uiState.value.saveStatus)
        assertNotNull(repo.draftOnDisk)
        assertEquals(0, repo.saveCalls)

        advanceTimeBy(750L)
        runCurrent()

        assertEquals(SaveStatus.SAVED, vm.uiState.value.saveStatus)
        assertEquals(1, repo.saveCalls)
        assertNull(repo.draftOnDisk)
        assertEquals("Updated variance derivation", repo.savedBlocks.first().plainText)

        val savedRich = EditorSerialization.fromDraft(repo.savedBlocks.first()) as EditorBlockItem.RichText
        assertTrue(RichSpanOps.hasStyleInRange(savedRich.payload.spans, 0, 7) { it.bold })
    }

    @Test
    fun `undo redo and crash recovery restore blocks reliably`() = runTest {
        val repo = FakeEditorRepository(
            existingDraft = PageDraftSnapshot(
                pageId = 10L,
                title = "Recovered Title",
                paperTemplateName = PaperTemplate.GRID.name,
                backgroundColorArgb = 0xFFFAF5EA,
                savedAtEpochMs = 9_999L,
                blocks = listOf(
                    ContentBlockDraft(
                        stableKey = "rec_1",
                        blockType = ContentBlockType.RICH_TEXT,
                        payloadJson = "{\"text\":\"Recovered text after process kill\"}",
                        plainText = "Recovered text after process kill"
                    )
                )
            )
        )
        val vm = PageEditorViewModel(
            savedStateHandle = SavedStateHandle(mapOf("pageId" to 10L)),
            scholarRepository = repo,
            preferencesRepository = FakePreferencesRepository(),
            stylusSettingsGateway = FakeStylusSettingsGateway()
        )
        runCurrent()

        assertNotNull(vm.uiState.value.recoverableDraft)
        vm.recoverUnsavedDraft()
        assertEquals("Recovered Title", vm.uiState.value.title)
        assertEquals(PaperTemplate.GRID, vm.uiState.value.paperTemplate)
        assertEquals("rec_1", vm.uiState.value.blocks.first().stableKey)

        // Undo brings back stored DB title, Redo restores recovered title
        vm.undo()
        assertEquals("Lecture 1", vm.uiState.value.title)
        vm.redo()
        assertEquals("Recovered Title", vm.uiState.value.title)

        // In-page search finds table & equation content
        vm.insertTableBlock()
        vm.toggleSearchVisible()
        vm.updateSearchQuery("Variable")
        assertEquals(1, vm.uiState.value.matchedBlockKeys.size)

        advanceUntilIdle()
    }

    @Test
    fun `handwriting overlay commits strokes erases segments lasso transforms and saves to Room`() = runTest {
        val repo = FakeEditorRepository()
        val prefsRepo = FakePreferencesRepository(
            UserPreferences(
                stylus = StylusPreferences(
                    stylusOnlyMode = true,
                    defaultPenTool = PenToolType.BALLPOINT,
                    defaultStrokeWidthDp = 3.0f
                )
            )
        )
        val stylusGateway = FakeStylusSettingsGateway(
            SystemStylusProfile(
                systemHandwritingEnabled = true,
                connectedStylusNames = listOf("USIScribe Pen"),
                supportsHardwarePressure = true
            )
        )
        val vm = PageEditorViewModel(
            savedStateHandle = SavedStateHandle(mapOf("pageId" to 10L)),
            scholarRepository = repo,
            preferencesRepository = prefsRepo,
            stylusSettingsGateway = stylusGateway
        )
        runCurrent()

        assertTrue(vm.uiState.value.stylusPreferences.stylusOnlyMode)
        assertEquals(PenToolType.BALLPOINT, vm.uiState.value.activePenTool)
        assertTrue(vm.uiState.value.systemStylusProfile.hasActiveStylusHardware)

        vm.setInkModeEnabled(true)
        val overlayKey = vm.uiState.value.pageOverlayKey
        val stroke1 = InkStroke(
            id = "stroke_1",
            toolType = PenToolType.FOUNTAIN,
            points = listOf(InkPoint(30f, 30f), InkPoint(60f, 30f), InkPoint(90f, 30f))
        )
        val stroke2 = InkStroke(
            id = "stroke_2",
            toolType = PenToolType.PENCIL,
            points = listOf(InkPoint(240f, 240f), InkPoint(280f, 240f))
        )

        vm.commitInkStroke(overlayKey, stroke1)
        vm.commitInkStroke(overlayKey, stroke2)
        assertEquals(2, vm.uiState.value.pageOverlayStrokes.size)

        // Lasso select stroke1 only, translate it, then duplicate it
        vm.selectCanvasTool(CanvasToolMode.LASSO_SELECT)
        vm.completeLassoSelection(
            overlayKey,
            listOf(InkPoint(10f, 10f), InkPoint(110f, 10f), InkPoint(110f, 60f), InkPoint(10f, 60f))
        )
        assertEquals(setOf("stroke_1"), vm.uiState.value.selectedStrokeIdsByKey[overlayKey])

        vm.transformSelectedInk(overlayKey, dx = 20f, dy = 15f, scale = 1f, angleRadians = 0f)
        vm.commitInkTransform()
        val movedStroke = vm.uiState.value.pageOverlayStrokes.first { it.id == "stroke_1" }
        assertEquals(50f, movedStroke.points.first().x, 0.01f)

        vm.duplicateSelectedInk(overlayKey)
        assertEquals(3, vm.uiState.value.pageOverlayStrokes.size)

        // Undo removes duplicate, Redo brings it back
        vm.undo()
        assertEquals(2, vm.uiState.value.pageOverlayStrokes.size)
        vm.redo()
        assertEquals(3, vm.uiState.value.pageOverlayStrokes.size)

        advanceTimeBy(750L)
        runCurrent()
        assertEquals(SaveStatus.SAVED, vm.uiState.value.saveStatus)
        assertTrue(repo.savedBlocks.any { it.blockType == ContentBlockType.HANDWRITING })
    }
}

private class FakePreferencesRepository(
    initial: UserPreferences = UserPreferences()
) : PreferencesRepository {
    private val flow = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = flow
    override suspend fun setThemeMode(mode: ThemeMode) {}
    override suspend fun setAccentPreset(preset: AccentPreset) {}
    override suspend fun setOnboardingCompleted(completed: Boolean) {}
    override suspend fun setResearcherName(name: String) {}
    override suspend fun setDefaultPaperTemplate(template: PaperTemplate) {}
    override suspend fun addRecentSearch(query: String) {}
    override suspend fun clearRecentSearches() {}
    override suspend fun setCloudSyncOptIn(enabled: Boolean) {}
    override suspend fun setAiOptIn(enabled: Boolean) {}
    override suspend fun updateStylusPreferences(transform: (StylusPreferences) -> StylusPreferences) {
        flow.value = flow.value.copy(stylus = transform(flow.value.stylus))
    }
}

private class FakeStylusSettingsGateway(
    profile: SystemStylusProfile = SystemStylusProfile()
) : StylusSettingsGateway {
    private val flow = MutableStateFlow(profile)
    override fun currentProfile(): SystemStylusProfile = flow.value
    override fun observeProfile(): Flow<SystemStylusProfile> = flow
}

private class FakeEditorRepository(
    existingDraft: PageDraftSnapshot? = null
) : ScholarRepository {
    var saveCalls = 0
    var draftOnDisk: PageDraftSnapshot? = existingDraft
    var savedBlocks: List<ContentBlockDraft> = emptyList()

    private val pageFlow = MutableStateFlow<ScholarPage?>(
        ScholarPage(
            id = 10L,
            notebookId = 1L,
            sectionId = 1L,
            noteId = null,
            title = "Lecture 1",
            pageNumber = 1,
            paperTemplate = PaperTemplate.DOTTED,
            widthDp = 595f,
            heightDp = 842f,
            backgroundColorArgb = 0xFFFFFFFF,
            isFavorite = false,
            isPinned = false,
            isTrashed = false,
            trashedAt = null,
            blockCount = 1,
            createdAt = 100L,
            updatedAt = 500L,
            lastOpenedAt = 500L
        )
    )
    private val blocksFlow = MutableStateFlow(
        listOf(
            ContentBlock(
                id = 1L,
                pageId = 10L,
                stableKey = "b1",
                blockType = ContentBlockType.RICH_TEXT,
                payloadJson = "{\"text\":\"Initial text\"}",
                plainText = "Initial text",
                sortOrder = 0,
                createdAt = 100L,
                updatedAt = 500L
            )
        )
    )

    override fun observeFolders(): Flow<List<Folder>> = MutableStateFlow(emptyList())
    override fun observeActiveNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeArchivedNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeTrashedNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeRecentNotebooks(limit: Int): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeFavoriteNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeNotebook(notebookId: Long): Flow<Notebook?> = MutableStateFlow(null)
    override fun observeNotesForNotebook(notebookId: Long): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeRecentNotes(limit: Int): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observePinnedNotes(): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeFavoriteNotes(): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeSections(notebookId: Long): Flow<List<Section>> = MutableStateFlow(emptyList())
    override fun observePages(notebookId: Long): Flow<List<ScholarPage>> = MutableStateFlow(listOfNotNull(pageFlow.value))
    override fun observePage(pageId: Long): Flow<ScholarPage?> = pageFlow
    override fun observeContentBlocks(pageId: Long): Flow<List<ContentBlock>> = blocksFlow
    override fun observeAllTags(): Flow<List<Tag>> = MutableStateFlow(emptyList())
    override fun observeTagsForNotebook(notebookId: Long): Flow<List<Tag>> = MutableStateFlow(emptyList())
    override fun observeStorageSummary(): Flow<StorageSummary> = MutableStateFlow(StorageSummary(0L, 0L, 0L, 0, 0, 0))
    override fun searchGlobal(query: String): Flow<GlobalSearchResults> = MutableStateFlow(GlobalSearchResults(query, emptyList(), emptyList(), emptyList()))

    override suspend fun createFolder(name: String, parentFolderId: Long?, subject: AcademicSubject, colorArgb: Long): Long = 0L
    override suspend fun renameFolder(folderId: Long, newName: String) {}
    override suspend fun deleteFolder(folderId: Long) {}
    override suspend fun createNotebook(title: String, subject: AcademicSubject, folderId: Long?, coverStyle: CoverStyle, colorArgb: Long, paperTemplate: PaperTemplate, description: String): Long = 0L
    override suspend fun updateNotebook(notebookId: Long, title: String, subject: AcademicSubject, folderId: Long?, coverStyle: CoverStyle, colorArgb: Long, paperTemplate: PaperTemplate, description: String) {}
    override suspend fun duplicateNotebook(notebookId: Long): Long? = null
    override suspend fun swapNotebookOrder(firstId: Long, secondId: Long) {}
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
    override suspend fun savePageContent(pageId: Long, title: String, paperTemplate: PaperTemplate, backgroundColorArgb: Long, blocks: List<ContentBlockDraft>) {
        saveCalls += 1
        savedBlocks = blocks
        draftOnDisk = null
    }
    override suspend fun writePageDraft(snapshot: PageDraftSnapshot) {
        draftOnDisk = snapshot
    }
    override suspend fun readPageDraft(pageId: Long): PageDraftSnapshot? = draftOnDisk
    override suspend fun clearPageDraft(pageId: Long) {
        draftOnDisk = null
    }
    override suspend fun importUriAttachment(uriString: String, fallbackName: String): Pair<String, String>? = null
    override suspend fun attachTagToNotebook(notebookId: Long, tagName: String, colorArgb: Long) {}
    override suspend fun detachTagFromNotebook(notebookId: Long, tagId: Long) {}
    override suspend fun seedStarterAcademicWorkspace() {}
}
