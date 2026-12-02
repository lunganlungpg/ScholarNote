package com.scholarnote.feature.notebooks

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
import com.scholarnote.core.model.ScholarPage
import com.scholarnote.core.model.Section
import com.scholarnote.core.model.StorageSummary
import com.scholarnote.core.model.Tag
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
class NotebookDetailViewModelTest {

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
    fun `section filter filters visiblePages and inspectPage streams content blocks`() = runTest {
        val repo = FakeBinderRepository()
        val vm = NotebookDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("notebookId" to 10L)),
            scholarRepository = repo
        )
        val job = backgroundScope.launch(testDispatcher) { vm.uiState.collect() }

        assertEquals(2, vm.uiState.value.visiblePages.size)

        vm.selectSection(2L)
        assertEquals(listOf(20L), vm.uiState.value.visiblePages.map { it.id })

        vm.inspectPage(20L)
        assertEquals(20L, vm.uiState.value.inspectedPage?.id)
        assertEquals(1, vm.uiState.value.inspectedPageBlocks.size)

        vm.addBlockToInspectedPage(ContentBlockType.EQUATION, "y = mx + b")
        assertEquals("y = mx + b", repo.lastBlockText)
        assertEquals("{\"latex\":\"y = mx + b\"}", repo.lastBlockPayload)

        job.cancel()
    }
}

private class FakeBinderRepository : ScholarRepository {
    var lastBlockText: String? = null
    var lastBlockPayload: String? = null

    private val notebook = MutableStateFlow<Notebook?>(
        Notebook(10L, "Statistics", "Regression", AcademicSubject.STATISTICS, null, CoverStyle.CLASSIC_SPINE, 0xFF2B6CB0, PaperTemplate.CORNELL, 0, 2, true, false, false, null, 1L, 1L, 1L)
    )
    private val sections = MutableStateFlow(
        listOf(
            Section(1L, 10L, "Lectures", 0, 1L, 1L),
            Section(2L, 10L, "Exercises", 1, 1L, 1L)
        )
    )
    private val pages = MutableStateFlow(
        listOf(
            ScholarPage(10L, 10L, 1L, null, "OLS", 1, PaperTemplate.CORNELL, 595f, 842f, 0xFFFFFFFF, false, false, false, null, 0, 1L, 1L, 1L),
            ScholarPage(20L, 10L, 2L, null, "Homework 1", 2, PaperTemplate.GRID, 595f, 842f, 0xFFFFFFFF, false, false, false, null, 1, 1L, 1L, 1L)
        )
    )
    private val blocks = MutableStateFlow(
        listOf(
            ContentBlock(1L, 20L, "k1", ContentBlockType.RICH_TEXT, "{\"text\":\"Prompt\"}", "Prompt", 0, 1L, 1L)
        )
    )

    override fun observeFolders(): Flow<List<Folder>> = MutableStateFlow(emptyList())
    override fun observeActiveNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeArchivedNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeTrashedNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeRecentNotebooks(limit: Int): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeFavoriteNotebooks(): Flow<List<Notebook>> = MutableStateFlow(emptyList())
    override fun observeNotebook(notebookId: Long): Flow<Notebook?> = notebook
    override fun observeNotesForNotebook(notebookId: Long): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeRecentNotes(limit: Int): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observePinnedNotes(): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeFavoriteNotes(): Flow<List<NoteItem>> = MutableStateFlow(emptyList())
    override fun observeSections(notebookId: Long): Flow<List<Section>> = sections
    override fun observePages(notebookId: Long): Flow<List<ScholarPage>> = pages
    override fun observePage(pageId: Long): Flow<ScholarPage?> = MutableStateFlow(null)
    override fun observeContentBlocks(pageId: Long): Flow<List<ContentBlock>> = blocks
    override fun observeAllTags(): Flow<List<Tag>> = MutableStateFlow(emptyList())
    override fun observeTagsForNotebook(notebookId: Long): Flow<List<Tag>> = MutableStateFlow(emptyList())
    override fun observeStorageSummary(): Flow<StorageSummary> = MutableStateFlow(StorageSummary(0L, 0L, 0L, 1, 0, 0))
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
    override suspend fun createSection(notebookId: Long, title: String): Long = 3L
    override suspend fun renameSection(sectionId: Long, newTitle: String) {}
    override suspend fun swapSectionOrder(firstSectionId: Long, secondSectionId: Long) {}
    override suspend fun deleteSection(sectionId: Long) {}
    override suspend fun createPage(notebookId: Long, sectionId: Long?, title: String, paperTemplate: PaperTemplate?, pageSize: PageSizePreset, backgroundColorArgb: Long): Long = 30L
    override suspend fun duplicatePage(pageId: Long): Long? = null
    override suspend fun swapPageOrder(firstPageId: Long, secondPageId: Long) {}
    override suspend fun updatePageAppearance(pageId: Long, title: String?, paperTemplate: PaperTemplate?, backgroundColorArgb: Long?) {}
    override suspend fun togglePageFavorite(pageId: Long, isFavorite: Boolean) {}
    override suspend fun deletePage(pageId: Long) {}
    override suspend fun addContentBlock(pageId: Long, blockType: ContentBlockType, payloadJson: String, plainText: String): Long {
        lastBlockText = plainText
        lastBlockPayload = payloadJson
        return 2L
    }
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
