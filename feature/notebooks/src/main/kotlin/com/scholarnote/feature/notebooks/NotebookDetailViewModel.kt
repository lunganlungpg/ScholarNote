package com.scholarnote.feature.notebooks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.PaperTemplate
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotebookDetailUiState(
    val isLoaded: Boolean = false,
    val notebook: Notebook? = null,
    val notes: List<NoteItem> = emptyList(),
    val allFolders: List<Folder> = emptyList()
)

@HiltViewModel
class NotebookDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val scholarRepository: ScholarRepository
) : ViewModel() {

    private val notebookId: Long = savedStateHandle.get<Long>("notebookId")
        ?: savedStateHandle.get<String>("notebookId")?.toLongOrNull()
        ?: -1L

    init {
        if (notebookId > 0L) {
            viewModelScope.launch {
                scholarRepository.markNotebookOpened(notebookId)
            }
        }
    }

    val uiState: StateFlow<NotebookDetailUiState> = combine(
        scholarRepository.observeNotebook(notebookId),
        scholarRepository.observeNotesForNotebook(notebookId),
        scholarRepository.observeFolders()
    ) { notebook, notes, folders ->
        NotebookDetailUiState(
            isLoaded = true,
            notebook = notebook,
            notes = notes,
            allFolders = folders
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NotebookDetailUiState()
    )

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
                paperTemplate = paperTemplate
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
