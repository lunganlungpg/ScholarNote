package com.scholarnote.feature.notebooks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.LibraryBucket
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
    val libraryBucket: LibraryBucket = LibraryBucket.ACTIVE,
    val libraryQuery: String = "",
    val sortOption: NotebookSortOption = NotebookSortOption.CUSTOM_ORDER,
    val viewMode: LibraryViewMode = LibraryViewMode.GRID,
    val allFolders: List<Folder> = emptyList(),
    val childFolders: List<Folder> = emptyList(),
    val visibleNotebooks: List<Notebook> = emptyList(),
    val archivedCount: Int = 0,
    val trashedCount: Int = 0,
    val defaultPaperTemplate: PaperTemplate = PaperTemplate.DOTTED
) {
    val showArchived: Boolean get() = libraryBucket == LibraryBucket.ARCHIVED
    val showTrash: Boolean get() = libraryBucket == LibraryBucket.TRASH
}

private data class LibraryControls(
    val folderId: Long?,
    val subject: AcademicSubject?,
    val bucket: LibraryBucket,
    val query: String,
    val sortOption: NotebookSortOption,
    val viewMode: LibraryViewMode
)

private data class LibraryCollections(
    val allFolders: List<Folder>,
    val activeNotebooks: List<Notebook>,
    val archivedNotebooks: List<Notebook>,
    val trashedNotebooks: List<Notebook>
)

@HiltViewModel
class NotebooksViewModel @Inject constructor(
    private val scholarRepository: ScholarRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val currentFolderId = MutableStateFlow<Long?>(null)
    private val selectedSubject = MutableStateFlow<AcademicSubject?>(null)
    private val libraryBucket = MutableStateFlow(LibraryBucket.ACTIVE)
    private val libraryQuery = MutableStateFlow("")
    private val sortOption = MutableStateFlow(NotebookSortOption.CUSTOM_ORDER)
    private val viewMode = MutableStateFlow(LibraryViewMode.GRID)

    private val locationFilterFlow = combine(
        currentFolderId,
        selectedSubject,
        libraryBucket
    ) { folderId, subject, bucket ->
        Triple(folderId, subject, bucket)
    }

    private val controlsFlow = combine(
        locationFilterFlow,
        libraryQuery,
        sortOption,
        viewMode
    ) { (folderId, subject, bucket), query, sort, mode ->
        LibraryControls(
            folderId = folderId,
            subject = subject,
            bucket = bucket,
            query = query,
            sortOption = sort,
            viewMode = mode
        )
    }

    private val collectionsFlow = combine(
        scholarRepository.observeFolders(),
        scholarRepository.observeActiveNotebooks(),
        scholarRepository.observeArchivedNotebooks(),
        scholarRepository.observeTrashedNotebooks()
    ) { folders, active, archived, trashed ->
        LibraryCollections(
            allFolders = folders,
            activeNotebooks = active,
            archivedNotebooks = archived,
            trashedNotebooks = trashed
        )
    }

    val uiState: StateFlow<NotebooksUiState> = combine(
        controlsFlow,
        collectionsFlow,
        preferencesRepository.preferences
    ) { controls, collections, prefs ->
        val validFolderId = controls.folderId?.takeIf { id ->
            collections.allFolders.any { it.id == id }
        }
        val breadcrumbs = buildBreadcrumbs(validFolderId, collections.allFolders)
        val q = controls.query.trim()

        val visibleFolders = if (controls.bucket != LibraryBucket.ACTIVE) {
            emptyList()
        } else {
            collections.allFolders.filter { folder ->
                folder.parentFolderId == validFolderId &&
                    (controls.subject == null || folder.subject == controls.subject) &&
                    (q.isEmpty() || folder.name.contains(q, ignoreCase = true) ||
                        folder.subject.displayName.contains(q, ignoreCase = true))
            }
        }

        val sourceNotebooks = when (controls.bucket) {
            LibraryBucket.ACTIVE -> collections.activeNotebooks.filter { it.folderId == validFolderId }
            LibraryBucket.ARCHIVED -> collections.archivedNotebooks
            LibraryBucket.TRASH -> collections.trashedNotebooks
        }

        val filteredNotebooks = sourceNotebooks.filter { nb ->
            (controls.subject == null || nb.subject == controls.subject) &&
                (q.isEmpty() || nb.title.contains(q, ignoreCase = true) ||
                    nb.description.contains(q, ignoreCase = true) ||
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
            libraryBucket = controls.bucket,
            libraryQuery = controls.query,
            sortOption = controls.sortOption,
            viewMode = controls.viewMode,
            allFolders = collections.allFolders,
            childFolders = visibleFolders,
            visibleNotebooks = sortedNotebooks,
            archivedCount = collections.archivedNotebooks.size,
            trashedCount = collections.trashedNotebooks.size,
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
        if (libraryBucket.value != LibraryBucket.ACTIVE) {
            libraryBucket.value = LibraryBucket.ACTIVE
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

    fun selectBucket(bucket: LibraryBucket) {
        libraryBucket.value = bucket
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
        description: String,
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
                paperTemplate = paperTemplate,
                description = description
            )
        }
    }

    fun updateNotebook(
        notebookId: Long,
        title: String,
        description: String,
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
                paperTemplate = paperTemplate,
                description = description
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

    fun moveNotebookToTrash(notebookId: Long) {
        viewModelScope.launch {
            scholarRepository.moveNotebookToTrash(notebookId)
        }
    }

    fun restoreNotebookFromTrash(notebookId: Long) {
        viewModelScope.launch {
            scholarRepository.restoreNotebookFromTrash(notebookId)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            scholarRepository.emptyNotebookTrash()
        }
    }

    fun deleteNotebookForever(notebookId: Long) {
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
