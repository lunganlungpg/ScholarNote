package com.scholarnote.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.model.GlobalSearchResults
import com.scholarnote.core.model.NoteItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val recentSearches: List<String> = emptyList(),
    val results: GlobalSearchResults = GlobalSearchResults(
        query = "",
        notebooks = emptyList(),
        notes = emptyList(),
        folders = emptyList()
    )
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val scholarRepository: ScholarRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val resultsFlow = queryFlow
        .debounce(150L)
        .flatMapLatest { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                flowOf(
                    GlobalSearchResults(
                        query = "",
                        notebooks = emptyList(),
                        notes = emptyList(),
                        folders = emptyList()
                    )
                )
            } else {
                scholarRepository.searchGlobal(trimmed)
            }
        }

    val uiState: StateFlow<SearchUiState> = combine(
        queryFlow,
        preferencesRepository.preferences,
        resultsFlow
    ) { query, prefs, results ->
        SearchUiState(
            query = query,
            recentSearches = prefs.recentSearches,
            results = results
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SearchUiState()
    )

    fun updateQuery(newQuery: String) {
        queryFlow.value = newQuery
    }

    fun submitCurrentQuery() {
        val trimmed = queryFlow.value.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            preferencesRepository.addRecentSearch(trimmed)
        }
    }

    fun applySuggestion(suggestion: String) {
        queryFlow.value = suggestion
        viewModelScope.launch {
            preferencesRepository.addRecentSearch(suggestion)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            preferencesRepository.clearRecentSearches()
        }
    }

    fun openNotebook(notebookId: Long) {
        submitCurrentQuery()
        viewModelScope.launch {
            scholarRepository.markNotebookOpened(notebookId)
        }
    }

    fun openNote(note: NoteItem) {
        submitCurrentQuery()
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

    fun toggleNotebookFavorite(notebookId: Long, currentlyFavorite: Boolean) {
        viewModelScope.launch {
            scholarRepository.toggleNotebookFavorite(notebookId, !currentlyFavorite)
        }
    }
}
