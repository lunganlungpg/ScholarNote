package com.scholarnote.feature.notebooks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.ContentBlock
import com.scholarnote.core.model.ContentBlockType
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.PageSizePreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.ScholarPage
import com.scholarnote.core.model.Section
import com.scholarnote.core.model.Tag
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotebookDetailUiState(
    val isLoaded: Boolean = false,
    val notebook: Notebook? = null,
    val sections: List<Section> = emptyList(),
    val selectedSectionId: Long? = null,
    val pages: List<ScholarPage> = emptyList(),
    val visiblePages: List<ScholarPage> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val allFolders: List<Folder> = emptyList(),
    val inspectedPage: ScholarPage? = null,
    val inspectedPageBlocks: List<ContentBlock> = emptyList()
)

private data class BinderCoreSlice(
    val notebook: Notebook?,
    val sections: List<Section>,
    val pages: List<ScholarPage>,
    val tags: List<Tag>,
    val notes: List<NoteItem>
)

@HiltViewModel
class NotebookDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val scholarRepository: ScholarRepository
) : ViewModel() {

    private val notebookId: Long = savedStateHandle.get<Long>("notebookId")
        ?: savedStateHandle.get<String>("notebookId")?.toLongOrNull()
        ?: -1L

    private val selectedSectionId = MutableStateFlow<Long?>(null)
    private val inspectedPageId = MutableStateFlow<Long?>(null)

    init {
        if (notebookId > 0L) {
            viewModelScope.launch {
                scholarRepository.markNotebookOpened(notebookId)
            }
        }
    }

    private val coreSliceFlow = combine(
        scholarRepository.observeNotebook(notebookId),
        scholarRepository.observeSections(notebookId),
        scholarRepository.observePages(notebookId),
        scholarRepository.observeTagsForNotebook(notebookId),
        scholarRepository.observeNotesForNotebook(notebookId)
    ) { notebook, sections, pages, tags, notes ->
        BinderCoreSlice(
            notebook = notebook,
            sections = sections,
            pages = pages,
            tags = tags,
            notes = notes
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val inspectedBlocksFlow = inspectedPageId.flatMapLatest { pageId ->
        if (pageId == null) {
            flowOf(emptyList())
        } else {
            scholarRepository.observeContentBlocks(pageId)
        }
    }

    val uiState: StateFlow<NotebookDetailUiState> = combine(
        coreSliceFlow,
        scholarRepository.observeFolders(),
        selectedSectionId,
        inspectedPageId,
        inspectedBlocksFlow
    ) { core, folders, sectionFilter, openPageId, blocks ->
        val validSectionFilter = sectionFilter?.takeIf { id ->
            core.sections.any { it.id == id }
        }
        val filteredPages = if (validSectionFilter == null) {
            core.pages
        } else {
            core.pages.filter { it.sectionId == validSectionFilter }
        }
        val inspected = openPageId?.let { id -> core.pages.firstOrNull { it.id == id } }

        NotebookDetailUiState(
            isLoaded = true,
            notebook = core.notebook,
            sections = core.sections,
            selectedSectionId = validSectionFilter,
            pages = core.pages,
            visiblePages = filteredPages,
            tags = core.tags,
            notes = core.notes,
            allFolders = folders,
            inspectedPage = inspected,
            inspectedPageBlocks = if (inspected != null) blocks else emptyList()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NotebookDetailUiState()
    )

    fun selectSection(sectionId: Long?) {
        selectedSectionId.value = sectionId
    }

    fun inspectPage(pageId: Long?) {
        inspectedPageId.value = pageId
    }

    fun createSection(title: String) {
        if (notebookId <= 0L) return
        viewModelScope.launch {
            val newId = scholarRepository.createSection(notebookId, title)
            selectedSectionId.value = newId
        }
    }

    fun renameSection(sectionId: Long, newTitle: String) {
        viewModelScope.launch {
            scholarRepository.renameSection(sectionId, newTitle)
        }
    }

    fun deleteSection(sectionId: Long) {
        viewModelScope.launch {
            if (selectedSectionId.value == sectionId) {
                selectedSectionId.value = null
            }
            scholarRepository.deleteSection(sectionId)
        }
    }

    fun createPage(
        sectionId: Long?,
        title: String,
        paperTemplate: PaperTemplate,
        pageSize: PageSizePreset
    ) {
        if (notebookId <= 0L) return
        viewModelScope.launch {
            scholarRepository.createPage(
                notebookId = notebookId,
                sectionId = sectionId,
                title = title,
                paperTemplate = paperTemplate,
                pageSize = pageSize
            )
        }
    }

    fun duplicatePage(pageId: Long) {
        viewModelScope.launch {
            scholarRepository.duplicatePage(pageId)
        }
    }

    fun movePageEarlier(pageId: Long) {
        val list = uiState.value.visiblePages
        val index = list.indexOfFirst { it.id == pageId }
        if (index <= 0) return
        viewModelScope.launch {
            scholarRepository.swapPageOrder(pageId, list[index - 1].id)
        }
    }

    fun movePageLater(pageId: Long) {
        val list = uiState.value.visiblePages
        val index = list.indexOfFirst { it.id == pageId }
        if (index < 0 || index >= list.lastIndex) return
        viewModelScope.launch {
            scholarRepository.swapPageOrder(pageId, list[index + 1].id)
        }
    }

    fun togglePageFavorite(page: ScholarPage) {
        viewModelScope.launch {
            scholarRepository.togglePageFavorite(page.id, !page.isFavorite)
        }
    }

    fun deletePage(pageId: Long) {
        viewModelScope.launch {
            if (inspectedPageId.value == pageId) {
                inspectedPageId.value = null
            }
            scholarRepository.deletePage(pageId)
        }
    }

    fun addBlockToInspectedPage(
        blockType: ContentBlockType,
        content: String
    ) {
        val pageId = inspectedPageId.value ?: return
        val clean = content.trim()
        if (clean.isEmpty()) return
        val escaped = clean.replace("\\", "\\\\").replace("\"", "\\\"")
        val payload = when (blockType) {
            ContentBlockType.EQUATION -> "{\"latex\":\"$escaped\"}"
            else -> "{\"text\":\"$escaped\"}"
        }
        viewModelScope.launch {
            scholarRepository.addContentBlock(
                pageId = pageId,
                blockType = blockType,
                payloadJson = payload,
                plainText = clean
            )
        }
    }

    fun deleteBlock(blockId: Long) {
        viewModelScope.launch {
            scholarRepository.deleteContentBlock(blockId)
        }
    }

    fun attachTag(name: String, colorArgb: Long) {
        if (notebookId <= 0L) return
        viewModelScope.launch {
            scholarRepository.attachTagToNotebook(notebookId, name, colorArgb)
        }
    }

    fun detachTag(tagId: Long) {
        if (notebookId <= 0L) return
        viewModelScope.launch {
            scholarRepository.detachTagFromNotebook(notebookId, tagId)
        }
    }

    fun createNote(
        title: String,
        previewText: String,
        paperTemplate: PaperTemplate
    ) {
        if (notebookId <= 0L) return
        viewModelScope.launch {
            scholarRepository.createNote(
                notebookId = notebookId,
                title = title,
                previewText = previewText,
                paperTemplate = paperTemplate
            )
        }
    }

    fun updateNotebook(
        title: String,
        description: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate
    ) {
        if (notebookId <= 0L) return
        viewModelScope.launch {
            scholarRepository.updateNotebook(
                notebookId = notebookId,
                title = title,
                subject = subject,
                folderId = folderId,
                coverStyle = coverStyle,
                colorArgb = colorArgb,
                paperTemplate = paperTemplate,
                description = description
            )
        }
    }

    fun toggleNotebookFavorite() {
        val current = uiState.value.notebook ?: return
        viewModelScope.launch {
            scholarRepository.toggleNotebookFavorite(current.id, !current.isFavorite)
        }
    }

    fun openNote(note: NoteItem) {
        viewModelScope.launch {
            scholarRepository.markNoteOpened(note.id)
        }
    }

    fun toggleNotePinned(note: NoteItem) {
        viewModelScope.launch {
            scholarRepository.toggleNotePinned(note.id, !note.isPinned)
        }
    }

    fun toggleNoteFavorite(note: NoteItem) {
        viewModelScope.launch {
            scholarRepository.toggleNoteFavorite(note.id, !note.isFavorite)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            scholarRepository.deleteNote(noteId)
        }
    }
}
