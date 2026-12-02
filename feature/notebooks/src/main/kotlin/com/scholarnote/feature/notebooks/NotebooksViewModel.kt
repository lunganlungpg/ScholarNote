package com.scholarnote.feature.notebooks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.Notebook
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
    val allFolders: List<Folder> = emptyList(),
    val childFolders: List<Folder> = emptyList(),
    val visibleNotebooks: List<Notebook> = emptyList(),
    val archivedCount: Int = 0,
    val defaultPaperTemplate: PaperTemplate = PaperTemplate.DOTTED
)

@HiltViewModel
class NotebooksViewModel @Inject constructor(
    private val scholarRepository: ScholarRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val currentFolderId = MutableStateFlow<Long?>(null)
    private val selectedSubject = MutableStateFlow<AcademicSubject?>(null)
    private val showArchived = MutableStateFlow(false)

    private val filterStateFlow = combine(
        currentFolderId,
        selectedSubject,
        showArchived
    ) { folderId, subject, archived ->
        Triple(folderId, subject, archived)
    }

    val uiState: StateFlow<NotebooksUiState> = combine(
        filterStateFlow,
        scholarRepository.observeFolders(),
        scholarRepository.observeActiveNotebooks(),
        scholarRepository.observeArchivedNotebooks(),
        preferencesRepository.preferences
    ) { (folderId, subject, archived), allFolders, activeNotebooks, archivedNotebooks, prefs ->
        val validFolderId = folderId?.takeIf { id -> allFolders.any { it.id == id } }
        val breadcrumbs = buildBreadcrumbs(validFolderId, allFolders)

        val visibleFolders = if (archived) {
            emptyList()
        } else {
            allFolders.filter { folder ->
                folder.parentFolderId == validFolderId &&
                    (subject == null || folder.subject == subject)
            }
        }

        val sourceNotebooks = if (archived) {
            archivedNotebooks
        } else {
            activeNotebooks.filter { it.folderId == validFolderId }
        }

        val visibleNotebooks = subject?.let { filter ->
            sourceNotebooks.filter { it.subject == filter }
        } ?: sourceNotebooks

        NotebooksUiState(
            currentFolderId = validFolderId,
            breadcrumbs = breadcrumbs,
            selectedSubject = subject,
            showArchived = archived,
            allFolders = allFolders,
            childFolders = visibleFolders,
            visibleNotebooks = visibleNotebooks,
            archivedCount = archivedNotebooks.size,
            defaultPaperTemplate = prefs.defaultPaperTemplate
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NotebooksUiState()
    )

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
