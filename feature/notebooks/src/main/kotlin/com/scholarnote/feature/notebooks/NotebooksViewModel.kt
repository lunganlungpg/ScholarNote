package com.scholarnote.feature.notebooks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.LibraryViewMode
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.NotebookSortOption
import com.scholarnote.core.model.PaperTemplate
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotebooksUiState(
    val currentFolderId: Long? = null,
    val breadcrumbs: List<Folder> = emptyList(),
    val selectedSubject: AcademicSubject? = null,
    val showArchived: Boolean = false,
    val libraryQuery: String = "",
    val sortOption: NotebookSortOption = NotebookSortOption.CUSTOM_ORDER,
    val viewMode: LibraryViewMode = LibraryViewMode.GRID,
    val allFolders: List<Folder> = emptyList(),
    val childFolders: List<Folder> = emptyList(),
    val visibleNotebooks: List<Notebook> = emptyList(),
    val archivedCount: Int = 0,
    val defaultPaperTemplate: PaperTemplate = PaperTemplate.DOTTED
)

private data class LibraryControls(
    val folderId: Long?,
    val subject: AcademicSubject?,
    val archived: Boolean,
    val query: String,
    val sortOption: NotebookSortOption,
    val viewMode: LibraryViewMode
)

@HiltViewModel
class NotebooksViewModel @Inject constructor(
    private val scholarRepository: ScholarRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val currentFolderId = MutableStateFlow<Long?>(null)
    private val selectedSubject = MutableStateFlow<AcademicSubject?>(null)
    private val showArchived = MutableStateFlow(false)
    private val libraryQuery = MutableStateFlow("")
    private val sortOption = MutableStateFlow(NotebookSortOption.CUSTOM_ORDER)
    private val viewMode = MutableStateFlow(LibraryViewMode.GRID)

    private val locationFilterFlow = combine(
        currentFolderId,
        selectedSubject,
        showArchived
    ) { folderId, subject, archived ->
        Triple(folderId, subject, archived)
    }

    private val controlsFlow = combine(
        locationFilterFlow,
        libraryQuery,
        sortOption,
        viewMode
    ) { (folderId, subject, archived), query, sort, mode ->
        LibraryControls(
            folderId = folderId,
            subject = subject,
            archived = archived,
            query = query,
            sortOption = sort,
            viewMode = mode
        )
    }

    val uiState: StateFlow<NotebooksUiState> = combine(
        controlsFlow,
        scholarRepository.observeFolders(),
        scholarRepository.observeActiveNotebooks(),
        scholarRepository.observeArchivedNotebooks(),
        preferencesRepository.preferences
    ) { controls, allFolders, activeNotebooks, archivedNotebooks, prefs ->
        val validFolderId = controls.folderId?.takeIf { id -> allFolders.any { it.id == id } }
        val breadcrumbs = buildBreadcrumbs(validFolderId, allFolders)
        val q = controls.query.trim()

        val visibleFolders = if (controls.archived) {
            emptyList()
        } else {
            allFolders.filter { folder ->
                folder.parentFolderId == validFolderId &&
                    (controls.subject == null || folder.subject == controls.subject) &&
                    (q.isEmpty() || folder.name.contains(q, ignoreCase = true) ||
                        folder.subject.displayName.contains(q, ignoreCase = true))
            }
        }

        val sourceNotebooks = if (controls.archived) {
            archivedNotebooks
        } else {
            activeNotebooks.filter { it.folderId == validFolderId }
        }

        val filteredNotebooks = sourceNotebooks.filter { nb ->
            (controls.subject == null || nb.subject == controls.subject) &&
                (q.isEmpty() || nb.title.contains(q, ignoreCase = true) ||
                    nb.subject.displayName.contains(q, ignoreCase = true))
        }

        val sortedNotebooks = when (controls.sortOption) {
            NotebookSortOption.CUSTOM_ORDER -> filteredNotebooks.sortedWith(
                compareBy<Notebook> { it.sortOrder }.thenByDescending { it.lastOpenedAt }
            )
            NotebookSortOption.RECENTLY_OPENED -> filteredNotebooks.sortedByDescending { it.lastOpenedAt }
            NotebookSortOption.LAST_MODIFIED -> filteredNotebooks.sortedByDescending { it.updatedAt }
            NotebookSortOption.NEWEST_CREATED -> filteredNotebooks.sortedByDescending { it.createdAt }
            NotebookSortOption.TITLE_ASC -> filteredNotebooks.sortedBy { it.title.lowercase() }
        }

        NotebooksUiState(
            currentFolderId = validFolderId,
            breadcrumbs = breadcrumbs,
            selectedSubject = controls.subject,
            showArchived = controls.archived,
            libraryQuery = controls.query,
            sortOption = controls.sortOption,
            viewMode = controls.viewMode,
            allFolders = allFolders,
            childFolders = visibleFolders,
            visibleNotebooks = sortedNotebooks,
            archivedCount = archivedNotebooks.size,
            defaultPaperTemplate = prefs.defaultPaperTemplate
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NotebooksUiState()
    )

    fun setLibraryQuery(query: String) {
        libraryQuery.value = query
    }

    fun setSortOption(option: NotebookSortOption) {
        sortOption.value = option
    }

    fun toggleViewMode() {
        viewMode.value = if (viewMode.value == LibraryViewMode.GRID) {
            LibraryViewMode.LIST
        } else {
            LibraryViewMode.GRID
        }
    }

    fun navigateToFolder(folderId: Long?) {
        currentFolderId.value = folderId
        if (showArchived.value) {
            showArchived.value = false
        }
    }

    fun navigateUp() {
        val currentId = uiState.value.currentFolderId ?: return
        val parentId = uiState.value.allFolders.firstOrNull { it.id == currentId }?.parentFolderId
        currentFolderId.value = parentId
    }

    fun selectSubject(subject: AcademicSubject?) {
        selectedSubject.value = subject
    }

    fun setShowArchived(archived: Boolean) {
        showArchived.value = archived
    }

    fun createFolder(name: String, subject: AcademicSubject, colorArgb: Long) {
        viewModelScope.launch {
            scholarRepository.createFolder(
                name = name,
                parentFolderId = currentFolderId.value,
                subject = subject,
                colorArgb = colorArgb
            )
        }
    }

    fun renameFolder(folderId: Long, newName: String) {
        viewModelScope.launch {
            scholarRepository.renameFolder(folderId, newName)
        }
    }

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch {
            if (currentFolderId.value == folder.id) {
                currentFolderId.value = folder.parentFolderId
            }
            scholarRepository.deleteFolder(folder.id)
        }
    }

    fun createNotebook(
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate
    ) {
        viewModelScope.launch {
            scholarRepository.createNotebook(
                title = title,
                subject = subject,
                folderId = folderId,
                coverStyle = coverStyle,
                colorArgb = colorArgb,
                paperTemplate = paperTemplate
            )
        }
    }

    fun updateNotebook(
        notebookId: Long,
        title: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate
    ) {
        viewModelScope.launch {
            scholarRepository.updateNotebook(
                notebookId = notebookId,
                title = title,
                subject = subject,
                folderId = folderId,
                coverStyle = coverStyle,
                colorArgb = colorArgb,
                paperTemplate = paperTemplate
            )
        }
    }

    fun duplicateNotebook(notebookId: Long) {
        viewModelScope.launch {
            scholarRepository.duplicateNotebook(notebookId)
        }
    }

    fun moveNotebookEarlier(notebookId: Long) {
        val visible = uiState.value.visibleNotebooks
        val index = visible.indexOfFirst { it.id == notebookId }
        if (index <= 0) return
        val previous = visible[index - 1]
        viewModelScope.launch {
            scholarRepository.swapNotebookOrder(notebookId, previous.id)
        }
    }

    fun moveNotebookLater(notebookId: Long) {
        val visible = uiState.value.visibleNotebooks
        val index = visible.indexOfFirst { it.id == notebookId }
        if (index < 0 || index >= visible.lastIndex) return
        val next = visible[index + 1]
        viewModelScope.launch {
            scholarRepository.swapNotebookOrder(notebookId, next.id)
        }
    }

    fun toggleFavorite(notebook: Notebook) {
        viewModelScope.launch {
            scholarRepository.toggleNotebookFavorite(notebook.id, !notebook.isFavorite)
        }
    }

    fun toggleArchived(notebook: Notebook) {
        viewModelScope.launch {
            scholarRepository.setNotebookArchived(notebook.id, !notebook.isArchived)
        }
    }

    fun deleteNotebook(notebookId: Long) {
        viewModelScope.launch {
            scholarRepository.deleteNotebook(notebookId)
        }
    }

    fun openNotebook(notebookId: Long) {
        viewModelScope.launch {
            scholarRepository.markNotebookOpened(notebookId)
        }
    }

    private fun buildBreadcrumbs(folderId: Long?, allFolders: List<Folder>): List<Folder> {
        if (folderId == null) return emptyList()
        val byId = allFolders.associateBy { it.id }
        val trail = mutableListOf<Folder>()
        val visited = mutableSetOf<Long>()
        var cursor: Long? = folderId
        while (cursor != null && visited.add(cursor)) {
            val folder = byId[cursor] ?: break
            trail.add(folder)
            cursor = folder.parentFolderId
        }
        return trail.asReversed()
    }
}
