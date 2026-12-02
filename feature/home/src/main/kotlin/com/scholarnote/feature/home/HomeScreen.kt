package com.scholarnote.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scholarnote.core.common.Formatters
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.ui.CreateNoteDialog
import com.scholarnote.core.ui.EmptyWorkspaceCard
import com.scholarnote.core.ui.NoteSummaryCard
import com.scholarnote.core.ui.NotebookCard
import com.scholarnote.core.ui.NotebookEditorDialog
import com.scholarnote.core.ui.ScholarSectionHeader
import com.scholarnote.core.ui.StorageOverviewCard
import com.scholarnote.core.ui.SubjectFilterRow
import com.scholarnote.core.ui.SubjectShortcutCard

@Composable
fun HomeRoute(
    onOpenNotebook: (Long) -> Unit,
    onOpenNotebooksLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState,
        onSelectSubject = viewModel::selectSubject,
        onPreviewTheme = viewModel::previewThemeMode,
        onPreviewAccent = viewModel::previewAccentPreset,
        onCompleteOnboarding = viewModel::completeOnboarding,
        onCreateNotebook = viewModel::createNotebook,
        onCreateNote = viewModel::createNote,
        onToggleNotebookFavorite = viewModel::toggleNotebookFavorite,
        onToggleNotePinned = viewModel::toggleNotePinned,
        onToggleNoteFavorite = viewModel::toggleNoteFavorite,
        onOpenNotebook = { notebookId ->
            viewModel.openNotebook(notebookId)
            onOpenNotebook(notebookId)
        },
        onOpenNote = { note ->
            viewModel.openNote(note)
            onOpenNotebook(note.notebookId)
        },
        onOpenNotebooksLibrary = onOpenNotebooksLibrary,
        onOpenSearch = onOpenSearch,
        onOpenSettings = onOpenSettings,
        modifier = modifier
    )
}

@Composable
internal fun HomeScreen(
    uiState: HomeUiState,
    onSelectSubject: (AcademicSubject?) -> Unit,
    onPreviewTheme: (com.scholarnote.core.model.ThemeMode) -> Unit,
    onPreviewAccent: (com.scholarnote.core.model.AccentPreset) -> Unit,
    onCompleteOnboarding: (String, com.scholarnote.core.model.ThemeMode, com.scholarnote.core.model.AccentPreset, Boolean) -> Unit,
    onCreateNotebook: (String, String, AcademicSubject, Long?, com.scholarnote.core.model.CoverStyle, Long, com.scholarnote.core.model.PaperTemplate) -> Unit,
    onCreateNote: (Long, String, String, com.scholarnote.core.model.PaperTemplate) -> Unit,
    onToggleNotebookFavorite: (com.scholarnote.core.model.Notebook) -> Unit,
    onToggleNotePinned: (com.scholarnote.core.model.NoteItem) -> Unit,
    onToggleNoteFavorite: (com.scholarnote.core.model.NoteItem) -> Unit,
    onOpenNotebook: (Long) -> Unit,
    onOpenNote: (com.scholarnote.core.model.NoteItem) -> Unit,
    onOpenNotebooksLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    var showCreateMenu by remember { mutableStateOf(false) }
    var showCreateNotebookDialog by remember { mutableStateOf(false) }
    var showCreateNoteDialog by remember { mutableStateOf(false) }

    if (!uiState.isLoaded) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(scholarColors.deskBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    if (!uiState.preferences.onboardingCompleted) {
        OnboardingScreen(
            initialName = uiState.preferences.researcherName,
            initialTheme = uiState.preferences.themeMode,
            initialAccent = uiState.preferences.accentPreset,
            onPreviewTheme = onPreviewTheme,
            onPreviewAccent = onPreviewAccent,
            onComplete = onCompleteOnboarding,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(scholarColors.deskBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            val formattedNow = remember { Formatters.formatHeaderDateTime() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formattedNow,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Welcome back, ${uiState.preferences.researcherName}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = scholarColors.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${uiState.storageSummary.notebookCount} notebooks • ${uiState.storageSummary.noteCount} notes • Offline ready",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scholarColors.mutedInk
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Open settings",
                            tint = scholarColors.inkPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box {
                        Button(onClick = { showCreateMenu = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create")
                        }
                        DropdownMenu(
                            expanded = showCreateMenu,
                            onDismissRequest = { showCreateMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("New Notebook") },
                                leadingIcon = { Icon(Icons.Outlined.Book, contentDescription = null) },
                                onClick = {
                                    showCreateMenu = false
                                    showCreateNotebookDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("New Note") },
                                enabled = uiState.allActiveNotebooks.isNotEmpty(),
                                leadingIcon = { Icon(Icons.Outlined.NoteAdd, contentDescription = null) },
                                onClick = {
                                    showCreateMenu = false
                                    showCreateNoteDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSearch),
                shape = RoundedCornerShape(16.dp),
                color = scholarColors.paperElevated,
                border = BorderStroke(1.dp, scholarColors.paperBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = scholarColors.mutedInk
                    )
                    Text(
                        text = "Search notebooks, lecture notes, folders, or subjects...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scholarColors.mutedInk
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ScholarSectionHeader(
                    title = "Subject Shortcuts",
                    subtitle = if (uiState.selectedSubject == null) {
                        "Filter your academic desk by discipline"
                    } else {
                        "Showing ${uiState.selectedSubject.displayName} (tap again to clear)"
                    },
                    actionLabel = if (uiState.selectedSubject != null) "Clear filter" else null,
                    onActionClick = if (uiState.selectedSubject != null) {
                        { onSelectSubject(null) }
                    } else {
                        null
                    }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AcademicSubject.entries, key = { it.name }) { subject ->
                        SubjectShortcutCard(
                            subject = subject,
                            selected = uiState.selectedSubject == subject,
                            onClick = {
                                onSelectSubject(
                                    if (uiState.selectedSubject == subject) null else subject
                                )
                            }
                        )
                    }
                }
            }
        }

        item {
            ScholarSectionHeader(
                title = "Recent Notebooks",
                subtitle = uiState.selectedSubject?.let { "Filtered by ${it.displayName}" }
                    ?: "Jump back into your latest research binders",
                actionLabel = "All Notebooks",
                onActionClick = onOpenNotebooksLibrary
            )
        }

        if (uiState.recentNotebooks.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    title = if (uiState.selectedSubject == null) {
                        "Your academic desk is empty"
                    } else {
                        "No ${uiState.selectedSubject.displayName} notebooks yet"
                    },
                    message = "Create a notebook with custom cover artwork, subject discipline, and academic paper template.",
                    primaryActionLabel = "Create Notebook",
                    onPrimaryAction = { showCreateNotebookDialog = true }
                )
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(uiState.recentNotebooks, key = { it.id }) { notebook ->
                        NotebookCard(
                            notebook = notebook,
                            onOpen = { onOpenNotebook(notebook.id) },
                            onToggleFavorite = { onToggleNotebookFavorite(notebook) },
                            modifier = Modifier.width(172.dp)
                        )
                    }
                }
            }
        }

        if (uiState.favoriteNotebooks.isNotEmpty()) {
            item {
                ScholarSectionHeader(
                    title = "Favorite Notebooks",
                    subtitle = "Starred binders pinned to your shelf"
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(uiState.favoriteNotebooks, key = { "fav_${it.id}" }) { notebook ->
                        NotebookCard(
                            notebook = notebook,
                            onOpen = { onOpenNotebook(notebook.id) },
                            onToggleFavorite = { onToggleNotebookFavorite(notebook) },
                            modifier = Modifier.width(164.dp)
                        )
                    }
                }
            }
        }

        if (uiState.pinnedNotes.isNotEmpty()) {
            item {
                ScholarSectionHeader(
                    title = "Pinned Notes",
                    subtitle = "High-priority theorems, derivations, and protocols"
                )
            }
            items(uiState.pinnedNotes, key = { "pin_${it.id}" }) { note ->
                NoteSummaryCard(
                    note = note,
                    onOpen = { onOpenNote(note) },
                    onTogglePinned = { onToggleNotePinned(note) },
                    onToggleFavorite = { onToggleNoteFavorite(note) }
                )
            }
        }

        item {
            ScholarSectionHeader(
                title = "Recently Opened Notes",
                subtitle = if (uiState.recentNotes.isEmpty()) {
                    "Create or open a note inside any notebook"
                } else {
                    "Across your academic notebooks"
                }
            )
        }

        if (uiState.recentNotes.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    title = "No notes recorded yet",
                    message = if (uiState.allActiveNotebooks.isEmpty()) {
                        "Create a notebook first, then add structured lecture notes or problem sets."
                    } else {
                        "Add a new note page inside one of your notebooks."
                    },
                    primaryActionLabel = if (uiState.allActiveNotebooks.isEmpty()) {
                        "Create Notebook"
                    } else {
                        "Create Note"
                    },
                    onPrimaryAction = {
                        if (uiState.allActiveNotebooks.isEmpty()) {
                            showCreateNotebookDialog = true
                        } else {
                            showCreateNoteDialog = true
                        }
                    }
                )
            }
        } else {
            items(uiState.recentNotes, key = { "recent_${it.id}" }) { note ->
                NoteSummaryCard(
                    note = note,
                    onOpen = { onOpenNote(note) },
                    onTogglePinned = { onToggleNotePinned(note) },
                    onToggleFavorite = { onToggleNoteFavorite(note) }
                )
            }
        }

        if (uiState.recentlyEditedNotes.isNotEmpty()) {
            item {
                ScholarSectionHeader(
                    title = "Recently Edited",
                    subtitle = "Latest updated pages and summaries"
                )
            }
            items(uiState.recentlyEditedNotes, key = { "edited_${it.id}" }) { note ->
                NoteSummaryCard(
                    note = note,
                    onOpen = { onOpenNote(note) },
                    onTogglePinned = { onToggleNotePinned(note) },
                    onToggleFavorite = { onToggleNoteFavorite(note) }
                )
            }
        }

        if (uiState.favoriteNotes.isNotEmpty()) {
            item {
                ScholarSectionHeader(
                    title = "Starred Notes",
                    subtitle = "Bookmarked for quick revision"
                )
            }
            items(uiState.favoriteNotes, key = { "fav_note_${it.id}" }) { note ->
                NoteSummaryCard(
                    note = note,
                    onOpen = { onOpenNote(note) },
                    onTogglePinned = { onToggleNotePinned(note) },
                    onToggleFavorite = { onToggleNoteFavorite(note) }
                )
            }
        }

        item {
            StorageOverviewCard(summary = uiState.storageSummary)
        }
    }

    if (showCreateNotebookDialog) {
        NotebookEditorDialog(
            onDismiss = { showCreateNotebookDialog = false },
            onConfirm = { title, description, subject, folderId, coverStyle, colorArgb, paperTemplate ->
                onCreateNotebook(
                    title,
                    description,
                    subject,
                    folderId,
                    coverStyle,
                    colorArgb,
                    paperTemplate
                )
                showCreateNotebookDialog = false
            },
            availableFolders = uiState.folders,
            defaultPaperTemplate = uiState.preferences.defaultPaperTemplate
        )
    }

    if (showCreateNoteDialog) {
        CreateNoteDialog(
            notebooks = uiState.allActiveNotebooks,
            onDismiss = { showCreateNoteDialog = false },
            onConfirm = { notebookId, title, previewText, paperTemplate ->
                onCreateNote(notebookId, title, previewText, paperTemplate)
                showCreateNoteDialog = false
            }
        )
    }
}
