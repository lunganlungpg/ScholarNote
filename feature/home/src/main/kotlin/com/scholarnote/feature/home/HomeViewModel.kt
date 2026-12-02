package com.scholarnote.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.StorageSummary
import com.scholarnote.core.model.ThemeMode
import com.scholarnote.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoaded: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val selectedSubject: AcademicSubject? = null,
    val folders: List<Folder> = emptyList(),
    val allActiveNotebooks: List<Notebook> = emptyList(),
    val recentNotebooks: List<Notebook> = emptyList(),
    val favoriteNotebooks: List<Notebook> = emptyList(),
    val pinnedNotes: List<NoteItem> = emptyList(),
    val recentNotes: List<NoteItem> = emptyList(),
    val recentlyEditedNotes: List<NoteItem> = emptyList(),
    val favoriteNotes: List<NoteItem> = emptyList(),
    val storageSummary: StorageSummary = StorageSummary(
        totalUsedBytes = 0L,
        databaseBytes = 0L,
        filesBytes = 0L,
        notebookCount = 0,
        noteCount = 0,
        folderCount = 0
    )
)

private data class HomeNotebookSlice(
    val folders: List<Folder>,
    val allActiveNotebooks: List<Notebook>,
    val recentNotebooks: List<Notebook>,
    val favoriteNotebooks: List<Notebook>,
    val storageSummary: StorageSummary
)

private data class HomeNoteSlice(
    val pinnedNotes: List<NoteItem>,
    val recentNotes: List<NoteItem>,
    val favoriteNotes: List<NoteItem>
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val scholarRepository: ScholarRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val selectedSubject = MutableStateFlow<AcademicSubject?>(null)

    private val notebookSliceFlow = combine(
        scholarRepository.observeFolders(),
        scholarRepository.observeActiveNotebooks(),
        scholarRepository.observeRecentNotebooks(limit = 12),
        scholarRepository.observeFavoriteNotebooks(),
        scholarRepository.observeStorageSummary()
    ) { folders, allActive, recent, favorites, storage ->
        HomeNotebookSlice(
            folders = folders,
            allActiveNotebooks = allActive,
            recentNotebooks = recent,
            favoriteNotebooks = favorites,
            storageSummary = storage
        )
    }

    private val noteSliceFlow = combine(
        scholarRepository.observePinnedNotes(),
        scholarRepository.observeRecentNotes(limit = 24),
        scholarRepository.observeFavoriteNotes()
    ) { pinned, recent, favorites ->
        HomeNoteSlice(
            pinnedNotes = pinned,
            recentNotes = recent,
            favoriteNotes = favorites
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        preferencesRepository.preferences,
        selectedSubject,
        notebookSliceFlow,
        noteSliceFlow
    ) { prefs, subject, notebookSlice, noteSlice ->
        val filteredRecentNotebooks = subject?.let { filter ->
            notebookSlice.recentNotebooks.filter { it.subject == filter }
        } ?: notebookSlice.recentNotebooks

        val filteredFavoriteNotebooks = subject?.let { filter ->
            notebookSlice.favoriteNotebooks.filter { it.subject == filter }
        } ?: notebookSlice.favoriteNotebooks

        val filteredPinnedNotes = subject?.let { filter ->
            noteSlice.pinnedNotes.filter { it.subject == filter }
        } ?: noteSlice.pinnedNotes

        val filteredNotesAll = subject?.let { filter ->
            noteSlice.recentNotes.filter { it.subject == filter }
        } ?: noteSlice.recentNotes

        val filteredRecentNotes = filteredNotesAll.take(10)
        val filteredRecentlyEditedNotes = filteredNotesAll
            .sortedByDescending { it.updatedAt }
            .take(6)

        val filteredFavoriteNotes = subject?.let { filter ->
            noteSlice.favoriteNotes.filter { it.subject == filter }
        } ?: noteSlice.favoriteNotes

        HomeUiState(
            isLoaded = true,
            preferences = prefs,
            selectedSubject = subject,
            folders = notebookSlice.folders,
            allActiveNotebooks = notebookSlice.allActiveNotebooks,
            recentNotebooks = filteredRecentNotebooks,
            favoriteNotebooks = filteredFavoriteNotebooks,
            pinnedNotes = filteredPinnedNotes,
            recentNotes = filteredRecentNotes,
            recentlyEditedNotes = filteredRecentlyEditedNotes,
            favoriteNotes = filteredFavoriteNotes,
            storageSummary = notebookSlice.storageSummary
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    fun selectSubject(subject: AcademicSubject?) {
        selectedSubject.value = subject
    }

    fun previewThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun previewAccentPreset(preset: AccentPreset) {
        viewModelScope.launch {
            preferencesRepository.setAccentPreset(preset)
        }
    }

    fun completeOnboarding(
        researcherName: String,
        themeMode: ThemeMode,
        accentPreset: AccentPreset,
        createStarterWorkspace: Boolean
    ) {
        viewModelScope.launch {
            preferencesRepository.setResearcherName(researcherName.ifBlank { "Researcher" })
            preferencesRepository.setThemeMode(themeMode)
            preferencesRepository.setAccentPreset(accentPreset)
            if (createStarterWorkspace) {
                scholarRepository.seedStarterAcademicWorkspace()
            }
            preferencesRepository.setOnboardingCompleted(true)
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

    fun createNote(
        notebookId: Long,
        title: String,
        previewText: String,
        paperTemplate: PaperTemplate
    ) {
        viewModelScope.launch {
            scholarRepository.createNote(
                notebookId = notebookId,
                title = title,
                previewText = previewText,
                paperTemplate = paperTemplate
            )
        }
    }

    fun toggleNotebookFavorite(notebook: Notebook) {
        viewModelScope.launch {
            scholarRepository.toggleNotebookFavorite(notebook.id, !notebook.isFavorite)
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

    fun openNotebook(notebookId: Long) {
        viewModelScope.launch {
            scholarRepository.markNotebookOpened(notebookId)
        }
    }

    fun openNote(note: NoteItem) {
        viewModelScope.launch {
            scholarRepository.markNoteOpened(note.id)
        }
    }
}
