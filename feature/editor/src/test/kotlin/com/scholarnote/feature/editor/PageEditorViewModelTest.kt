package com.scholarnote.feature.editor

import androidx.lifecycle.SavedStateHandle
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.model.AcademicSubject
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
import com.scholarnote.core.model.RichSpanOps
import com.scholarnote.core.model.SaveStatus
import com.scholarnote.core.model.ScholarPage
import com.scholarnote.core.model.Section
import com.scholarnote.core.model.StorageSummary
import com.scholarnote.core.model.Tag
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
            scholarRepository = repo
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
            scholarRepository = repo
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
