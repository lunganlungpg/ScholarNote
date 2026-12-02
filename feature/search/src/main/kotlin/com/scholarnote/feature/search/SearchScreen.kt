package com.scholarnote.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.ui.EmptyWorkspaceCard
import com.scholarnote.core.ui.NoteSummaryCard
import com.scholarnote.core.ui.NotebookCard
import com.scholarnote.core.ui.ScholarSectionHeader

@Composable
fun SearchRoute(
    onOpenNotebook: (Long) -> Unit,
    onOpenPage: (Long) -> Unit,
    onBrowseNotebooks: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SearchScreen(
        uiState = uiState,
        onQueryChange = viewModel::updateQuery,
        onSubmitQuery = viewModel::submitCurrentQuery,
        onApplySuggestion = viewModel::applySuggestion,
        onClearRecentSearches = viewModel::clearRecentSearches,
        onOpenNotebook = { notebookId ->
            viewModel.openNotebook(notebookId)
            onOpenNotebook(notebookId)
        },
        onOpenPage = onOpenPage,
        onOpenNote = { note ->
            viewModel.openNote(note)
            onOpenNotebook(note.notebookId)
        },
        onToggleNotePinned = viewModel::toggleNotePinned,
        onToggleNoteFavorite = viewModel::toggleNoteFavorite,
        onToggleNotebookFavorite = viewModel::toggleNotebookFavorite,
        onBrowseFolderInLibrary = onBrowseNotebooks,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchScreen(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onApplySuggestion: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onOpenNotebook: (Long) -> Unit,
    onOpenPage: (Long) -> Unit,
    onOpenNote: (NoteItem) -> Unit,
    onToggleNotePinned: (NoteItem) -> Unit,
    onToggleNoteFavorite: (NoteItem) -> Unit,
    onToggleNotebookFavorite: (Long, Boolean) -> Unit,
    onBrowseFolderInLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    val focusManager = LocalFocusManager.current
    val trimmedQuery = uiState.query.trim()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(scholarColors.deskBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Global Search",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = scholarColors.inkPrimary
                )
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("Search notebooks, notes, folders, or subjects...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (uiState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onSubmitQuery()
                            focusManager.clearFocus()
                        }
                    )
                )
            }
        }

        if (trimmedQuery.isEmpty()) {
            if (uiState.recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Searches",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scholarColors.inkPrimary
                        )
                        TextButton(onClick = onClearRecentSearches) {
                            Text("Clear")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.recentSearches.forEach { term ->
                            AssistChip(
                                onClick = { onApplySuggestion(term) },
                                label = { Text(term) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick Academic Subject Queries",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scholarColors.inkPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AcademicSubject.entries.forEach { subject ->
                            AssistChip(
                                onClick = { onApplySuggestion(subject.displayName) },
                                label = { Text(subject.displayName) }
                            )
                        }
                    }
                }
            }

            item {
                EmptyWorkspaceCard(
                    title = "Search across your offline library",
                    message = "All notebook titles, lecture note summaries, folder names, and subject disciplines are indexed locally in Room."
                )
            }
        } else if (
            uiState.results.notebooks.isEmpty() &&
            uiState.results.notes.isEmpty() &&
            uiState.results.folders.isEmpty() &&
            uiState.results.sections.isEmpty() &&
            uiState.results.pages.isEmpty()
        ) {
            item {
                EmptyWorkspaceCard(
                    title = "No matches for \"$trimmedQuery\"",
                    message = "Try searching by subject (e.g., Statistics, Mathematics), notebook title, or note keyword."
                )
            }
        } else {
            if (uiState.results.notebooks.isNotEmpty()) {
                item {
                    ScholarSectionHeader(
                        title = "Matching Notebooks",
                        subtitle = "${uiState.results.notebooks.size} notebook(s)"
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(uiState.results.notebooks, key = { it.id }) { notebook: Notebook ->
                            NotebookCard(
                                notebook = notebook,
                                onOpen = { onOpenNotebook(notebook.id) },
                                onToggleFavorite = {
                                    onToggleNotebookFavorite(notebook.id, notebook.isFavorite)
                                },
                                modifier = Modifier.width(168.dp)
                            )
                        }
                    }
                }
            }

            if (uiState.results.notes.isNotEmpty()) {
                item {
                    ScholarSectionHeader(
                        title = "Matching Notes",
                        subtitle = "${uiState.results.notes.size} note(s)"
                    )
                }
                items(uiState.results.notes, key = { "note_${it.id}" }) { note ->
                    NoteSummaryCard(
                        note = note,
                        onOpen = { onOpenNote(note) },
                        onTogglePinned = { onToggleNotePinned(note) },
                        onToggleFavorite = { onToggleNoteFavorite(note) }
                    )
                }
            }

            if (uiState.results.pages.isNotEmpty()) {
                item {
                    ScholarSectionHeader(
                        title = "Matching Pages & Blocks",
                        subtitle = "${uiState.results.pages.size} page(s)"
                    )
                }
                items(uiState.results.pages, key = { "page_${it.id}" }) { page ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPage(page.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = scholarColors.paperElevated,
                        border = BorderStroke(1.dp, scholarColors.paperBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Article,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Page ${page.pageNumber}: ${page.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scholarColors.inkPrimary
                                )
                                Text(
                                    text = "${page.paperTemplate.displayName} • ${page.blockCount} block(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scholarColors.mutedInk
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.results.sections.isNotEmpty()) {
                item {
                    ScholarSectionHeader(
                        title = "Matching Sections",
                        subtitle = "${uiState.results.sections.size} section(s)"
                    )
                }
                items(uiState.results.sections, key = { "section_${it.id}" }) { section ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNotebook(section.notebookId) },
                        shape = RoundedCornerShape(14.dp),
                        color = scholarColors.paperElevated,
                        border = BorderStroke(1.dp, scholarColors.paperBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bookmarks,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scholarColors.inkPrimary
                            )
                        }
                    }
                }
            }

            if (uiState.results.folders.isNotEmpty()) {
                item {
                    ScholarSectionHeader(
                        title = "Matching Folders",
                        subtitle = "${uiState.results.folders.size} folder(s)"
                    )
                }
                items(uiState.results.folders, key = { "folder_${it.id}" }) { folder ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onBrowseFolderInLibrary),
                        shape = RoundedCornerShape(14.dp),
                        color = scholarColors.paperElevated,
                        border = BorderStroke(1.dp, scholarColors.paperBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = Color(folder.colorArgb)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scholarColors.inkPrimary
                                )
                                Text(
                                    text = folder.subject.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scholarColors.mutedInk
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
