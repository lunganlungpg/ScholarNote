package com.scholarnote.feature.notebooks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scholarnote.core.common.Formatters
import com.scholarnote.core.designsystem.components.NotebookCoverArtwork
import com.scholarnote.core.designsystem.components.PaperTemplatePreview
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.ui.ConfirmDeleteDialog
import com.scholarnote.core.ui.CreateNoteDialog
import com.scholarnote.core.ui.EmptyWorkspaceCard
import com.scholarnote.core.ui.NoteSummaryCard
import com.scholarnote.core.ui.NotebookEditorDialog
import com.scholarnote.core.ui.ScholarSectionHeader

@Composable
fun NotebookDetailRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotebookDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NotebookDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onCreateNote = viewModel::createNote,
        onUpdateNotebook = viewModel::updateNotebook,
        onToggleNotebookFavorite = viewModel::toggleNotebookFavorite,
        onOpenNote = viewModel::openNote,
        onToggleNotePinned = viewModel::toggleNotePinned,
        onToggleNoteFavorite = viewModel::toggleNoteFavorite,
        onDeleteNote = viewModel::deleteNote,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotebookDetailScreen(
    uiState: NotebookDetailUiState,
    onBack: () -> Unit,
    onCreateNote: (String, String, com.scholarnote.core.model.PaperTemplate) -> Unit,
    onUpdateNotebook: (String, com.scholarnote.core.model.AcademicSubject, Long?, com.scholarnote.core.model.CoverStyle, Long, com.scholarnote.core.model.PaperTemplate) -> Unit,
    onToggleNotebookFavorite: () -> Unit,
    onOpenNote: (NoteItem) -> Unit,
    onToggleNotePinned: (NoteItem) -> Unit,
    onToggleNoteFavorite: (NoteItem) -> Unit,
    onDeleteNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    val notebook = uiState.notebook
    var showCreateNoteDialog by remember { mutableStateOf(false) }
    var showEditNotebookDialog by remember { mutableStateOf(false) }
    var inspectedNote by remember { mutableStateOf<NoteItem?>(null) }
    var notePendingDelete by remember { mutableStateOf<NoteItem?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = scholarColors.deskBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scholarColors.deskBackground,
                    titleContentColor = scholarColors.inkPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to library"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = notebook?.title ?: "Notebook",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (notebook != null) {
                            Text(
                                text = "${notebook.subject.displayName} • ${notebook.paperTemplate.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = scholarColors.mutedInk
                            )
                        }
                    }
                },
                actions = {
                    if (notebook != null) {
                        IconButton(onClick = onToggleNotebookFavorite) {
                            Icon(
                                imageVector = if (notebook.isFavorite) {
                                    Icons.Rounded.Star
                                } else {
                                    Icons.Outlined.StarBorder
                                },
                                contentDescription = "Favorite notebook",
                                tint = if (notebook.isFavorite) Color(0xFFE09F3E) else scholarColors.inkPrimary
                            )
                        }
                        IconButton(onClick = { showEditNotebookDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit notebook"
                            )
                        }
                        Button(
                            onClick = { showCreateNoteDialog = true },
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Note")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!uiState.isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        if (notebook == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyWorkspaceCard(
                    title = "Notebook not found",
                    message = "This notebook may have been removed from local storage.",
                    primaryActionLabel = "Return",
                    onPrimaryAction = onBack
                )
            }
            return@Scaffold
        }

        val folderName = notebook.folderId?.let { id ->
            uiState.allFolders.firstOrNull { it.id == id }?.name
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = scholarColors.paperElevated,
                    border = BorderStroke(1.dp, scholarColors.paperBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NotebookCoverArtwork(
                            title = notebook.title,
                            subjectLabel = notebook.subject.shortCode,
                            colorArgb = notebook.colorArgb,
                            coverStyle = notebook.coverStyle,
                            paperTemplate = notebook.paperTemplate,
                            pageCount = notebook.pageCount,
                            modifier = Modifier
                                .width(104.dp)
                                .height(136.dp)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = notebook.subject.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${uiState.notes.size} note section(s) • ${notebook.pageCount} page(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scholarColors.inkPrimary
                            )
                            Text(
                                text = "Template: ${notebook.paperTemplate.displayName} (${notebook.paperTemplate.subtitle})",
                                style = MaterialTheme.typography.bodySmall,
                                color = scholarColors.mutedInk
                            )
                            Text(
                                text = "Folder: ${folderName ?: "Library Root"}  •  Opened ${Formatters.formatRelativeTime(notebook.lastOpenedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = scholarColors.mutedInk
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            PaperTemplatePreview(
                                template = notebook.paperTemplate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Phase 2 Binder Foundation: Notebook metadata, folder placement, paper template selection, and note entries are saved offline in Room. Rich-text blocks and low-latency stylus ink canvas open inside notes in Phases 3–4.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            item {
                ScholarSectionHeader(
                    title = "Notes & Lecture Sections",
                    subtitle = "Tap any note to inspect its saved metadata and summary"
                )
            }

            if (uiState.notes.isEmpty()) {
                item {
                    EmptyWorkspaceCard(
                        title = "No notes inside \"${notebook.title}\" yet",
                        message = "Add structured lecture topics, lab notes, or derivation sections to organize this binder.",
                        primaryActionLabel = "Create First Note",
                        onPrimaryAction = { showCreateNoteDialog = true }
                    )
                }
            } else {
                items(uiState.notes, key = { it.id }) { note ->
                    NoteSummaryCard(
                        note = note,
                        onOpen = {
                            onOpenNote(note)
                            inspectedNote = note
                        },
                        onTogglePinned = { onToggleNotePinned(note) },
                        onToggleFavorite = { onToggleNoteFavorite(note) },
                        onDelete = { notePendingDelete = note }
                    )
                }
            }
        }
    }

    if (showCreateNoteDialog && notebook != null) {
        CreateNoteDialog(
            notebooks = listOf(notebook),
            preselectedNotebookId = notebook.id,
            onDismiss = { showCreateNoteDialog = false },
            onConfirm = { _, title, previewText, paperTemplate ->
                onCreateNote(title, previewText, paperTemplate)
                showCreateNoteDialog = false
            }
        )
    }

    if (showEditNotebookDialog && notebook != null) {
        NotebookEditorDialog(
            onDismiss = { showEditNotebookDialog = false },
            onConfirm = { title, subject, folderId, coverStyle, colorArgb, paperTemplate ->
                onUpdateNotebook(title, subject, folderId, coverStyle, colorArgb, paperTemplate)
                showEditNotebookDialog = false
            },
            availableFolders = uiState.allFolders,
            existingNotebook = notebook
        )
    }

    inspectedNote?.let { note ->
        AlertDialog(
            onDismissRequest = { inspectedNote = null },
            title = {
                Text(text = note.title, fontWeight = FontWeight.SemiBold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${note.subject.displayName} • ${note.paperTemplate.displayName} paper",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    PaperTemplatePreview(
                        template = note.paperTemplate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                    )
                    Text(
                        text = note.previewText.ifBlank { "No opening summary recorded yet." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Created ${Formatters.formatRelativeTime(note.createdAt)} • Updated ${Formatters.formatRelativeTime(note.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scholarColors.mutedInk
                    )
                    Text(
                        text = "Interactive page editor (rich text, handwriting strokes, LaTeX blocks) unlocks in Phases 3–6.",
                        style = MaterialTheme.typography.labelSmall,
                        color = scholarColors.mutedInk
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedNote = null }) {
                    Text("Close")
                }
            }
        )
    }

    notePendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Note?",
            message = "Remove \"${target.title}\" from \"${notebook?.title ?: "this notebook"}\"?",
            onDismiss = { notePendingDelete = null },
            onConfirm = {
                onDeleteNote(target.id)
                notePendingDelete = null
            }
        )
    }
}
