package com.scholarnote.feature.notebooks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.LibraryViewMode
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.NotebookSortOption
import com.scholarnote.core.ui.ConfirmDeleteDialog
import com.scholarnote.core.ui.EmptyWorkspaceCard
import com.scholarnote.core.ui.FolderChipCard
import com.scholarnote.core.ui.FolderEditorDialog
import com.scholarnote.core.ui.NotebookCard
import com.scholarnote.core.ui.NotebookEditorDialog
import com.scholarnote.core.ui.NotebookListRow
import com.scholarnote.core.ui.ScholarSectionHeader
import com.scholarnote.core.ui.SubjectFilterRow

@Composable
fun NotebooksRoute(
    onOpenNotebook: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotebooksViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NotebooksScreen(
        uiState = uiState,
        onNavigateToFolder = viewModel::navigateToFolder,
        onNavigateUp = viewModel::navigateUp,
        onSelectSubject = viewModel::selectSubject,
        onSetShowArchived = viewModel::setShowArchived,
        onLibraryQueryChange = viewModel::setLibraryQuery,
        onSortOptionSelected = viewModel::setSortOption,
        onToggleViewMode = viewModel::toggleViewMode,
        onCreateFolder = viewModel::createFolder,
        onRenameFolder = viewModel::renameFolder,
        onDeleteFolder = viewModel::deleteFolder,
        onCreateNotebook = viewModel::createNotebook,
        onUpdateNotebook = viewModel::updateNotebook,
        onDuplicateNotebook = viewModel::duplicateNotebook,
        onMoveNotebookEarlier = viewModel::moveNotebookEarlier,
        onMoveNotebookLater = viewModel::moveNotebookLater,
        onToggleFavorite = viewModel::toggleFavorite,
        onToggleArchived = viewModel::toggleArchived,
        onDeleteNotebook = viewModel::deleteNotebook,
        onOpenNotebook = { notebookId ->
            viewModel.openNotebook(notebookId)
            onOpenNotebook(notebookId)
        },
        modifier = modifier
    )
}

@Composable
internal fun NotebooksScreen(
    uiState: NotebooksUiState,
    onNavigateToFolder: (Long?) -> Unit,
    onNavigateUp: () -> Unit,
    onSelectSubject: (AcademicSubject?) -> Unit,
    onSetShowArchived: (Boolean) -> Unit,
    onLibraryQueryChange: (String) -> Unit,
    onSortOptionSelected: (NotebookSortOption) -> Unit,
    onToggleViewMode: () -> Unit,
    onCreateFolder: (String, AcademicSubject, Long) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onDeleteFolder: (Folder) -> Unit,
    onCreateNotebook: (String, AcademicSubject, Long?, com.scholarnote.core.model.CoverStyle, Long, com.scholarnote.core.model.PaperTemplate) -> Unit,
    onUpdateNotebook: (Long, String, AcademicSubject, Long?, com.scholarnote.core.model.CoverStyle, Long, com.scholarnote.core.model.PaperTemplate) -> Unit,
    onDuplicateNotebook: (Long) -> Unit,
    onMoveNotebookEarlier: (Long) -> Unit,
    onMoveNotebookLater: (Long) -> Unit,
    onToggleFavorite: (Notebook) -> Unit,
    onToggleArchived: (Notebook) -> Unit,
    onDeleteNotebook: (Long) -> Unit,
    onOpenNotebook: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    var showCreateNotebookDialog by remember { mutableStateOf(false) }
    var editingNotebook by remember { mutableStateOf<Notebook?>(null) }
    var notebookPendingDelete by remember { mutableStateOf<Notebook?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renamingFolder by remember { mutableStateOf<Folder?>(null) }
    var folderPendingDelete by remember { mutableStateOf<Folder?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    val currentFolderName = uiState.breadcrumbs.lastOrNull()?.name

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 166.dp),
        modifier = modifier
            .fillMaxSize()
            .background(scholarColors.deskBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.currentFolderId != null && !uiState.showArchived) {
                        IconButton(onClick = onNavigateUp) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Up one folder",
                                tint = scholarColors.inkPrimary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = when {
                                uiState.showArchived -> "Archived Notebooks"
                                currentFolderName != null -> currentFolderName
                                else -> "Notebook Library"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = scholarColors.inkPrimary
                        )
                        Text(
                            text = if (uiState.showArchived) {
                                "Restore or permanently remove archived binders"
                            } else {
                                "Organize academic binders, folders, and paper templates"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = scholarColors.mutedInk
                        )
                    }
                }

                if (!uiState.showArchived) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showCreateFolderDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CreateNewFolder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Folder")
                        }
                        Button(onClick = { showCreateNotebookDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Notebook")
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !uiState.showArchived,
                        onClick = { onSetShowArchived(false) },
                        label = { Text("Active Library") }
                    )
                    FilterChip(
                        selected = uiState.showArchived,
                        onClick = { onSetShowArchived(true) },
                        label = { Text("Archived (${uiState.archivedCount})") }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        OutlinedButton(onClick = { showSortMenu = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Sort,
                                contentDescription = "Sort notebooks",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = uiState.sortOption.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            NotebookSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    trailingIcon = if (uiState.sortOption == option) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null) }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        showSortMenu = false
                                        onSortOptionSelected(option)
                                    }
                                )
                            }
                        }
                    }

                    IconButton(onClick = onToggleViewMode) {
                        Icon(
                            imageVector = if (uiState.viewMode == LibraryViewMode.GRID) {
                                Icons.AutoMirrored.Outlined.ViewList
                            } else {
                                Icons.Outlined.GridView
                            },
                            contentDescription = if (uiState.viewMode == LibraryViewMode.GRID) {
                                "Switch to list view"
                            } else {
                                "Switch to grid view"
                            },
                            tint = scholarColors.inkPrimary
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = uiState.libraryQuery,
                onValueChange = onLibraryQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                placeholder = { Text("Filter current folder by title or discipline...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (uiState.libraryQuery.isNotEmpty()) {
                        IconButton(onClick = { onLibraryQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear filter")
                        }
                    }
                }
            )
        }

        if (!uiState.showArchived && uiState.breadcrumbs.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        TextButton(onClick = { onNavigateToFolder(null) }) {
                            Text("All Folders")
                        }
                    }
                    items(uiState.breadcrumbs, key = { it.id }) { crumb ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = scholarColors.mutedInk,
                                modifier = Modifier.size(16.dp)
                            )
                            TextButton(onClick = { onNavigateToFolder(crumb.id) }) {
                                Text(
                                    text = crumb.name,
                                    fontWeight = if (crumb.id == uiState.currentFolderId) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SubjectFilterRow(
                selectedSubject = uiState.selectedSubject,
                onSelectSubject = onSelectSubject
            )
        }

        if (!uiState.showArchived && uiState.childFolders.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ScholarSectionHeader(
                    title = if (currentFolderName == null) "Folders" else "Subfolders",
                    subtitle = "Tap a folder to open nested notebooks"
                )
            }
            itemsIndexed(
                items = uiState.childFolders,
                key = { _, folder -> "folder_${folder.id}" },
                span = { _, _ -> GridItemSpan(maxLineSpan) }
            ) { _, folder ->
                FolderChipCard(
                    name = folder.name,
                    subjectLabel = folder.subject.displayName,
                    colorArgb = folder.colorArgb,
                    onOpen = { onNavigateToFolder(folder.id) },
                    onRename = { renamingFolder = folder },
                    onDelete = { folderPendingDelete = folder },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            ScholarSectionHeader(
                title = if (uiState.showArchived) "Archived Binders" else "Notebooks",
                subtitle = "${uiState.visibleNotebooks.size} item(s) in current view"
            )
        }

        if (uiState.visibleNotebooks.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyWorkspaceCard(
                    title = if (uiState.showArchived) {
                        "No archived notebooks"
                    } else {
                        "No notebooks in this location"
                    },
                    message = if (uiState.showArchived) {
                        "Notebooks you archive from your library appear here safely until restored or deleted."
                    } else {
                        "Create a new notebook here or organize subfolders by semester, module, or research study."
                    },
                    primaryActionLabel = if (uiState.showArchived) null else "Create Notebook",
                    onPrimaryAction = if (uiState.showArchived) null else {
                        { showCreateNotebookDialog = true }
                    }
                )
            }
        } else {
            val allowManualReorder = !uiState.showArchived &&
                uiState.sortOption == NotebookSortOption.CUSTOM_ORDER &&
                uiState.libraryQuery.isBlank()

            itemsIndexed(
                items = uiState.visibleNotebooks,
                key = { _, nb -> "nb_${nb.id}" },
                span = { _, _ ->
                    if (uiState.viewMode == LibraryViewMode.LIST) {
                        GridItemSpan(maxLineSpan)
                    } else {
                        GridItemSpan(1)
                    }
                }
            ) { index, notebook ->
                val moveEarlier = if (allowManualReorder && index > 0) {
                    { onMoveNotebookEarlier(notebook.id) }
                } else {
                    null
                }
                val moveLater = if (allowManualReorder && index < uiState.visibleNotebooks.lastIndex) {
                    { onMoveNotebookLater(notebook.id) }
                } else {
                    null
                }

                if (uiState.viewMode == LibraryViewMode.LIST) {
                    NotebookListRow(
                        notebook = notebook,
                        onOpen = { onOpenNotebook(notebook.id) },
                        onToggleFavorite = { onToggleFavorite(notebook) },
                        onEdit = { editingNotebook = notebook },
                        onDuplicate = { onDuplicateNotebook(notebook.id) },
                        onMoveEarlier = moveEarlier,
                        onMoveLater = moveLater,
                        onToggleArchive = { onToggleArchived(notebook) },
                        onDelete = { notebookPendingDelete = notebook }
                    )
                } else {
                    NotebookCard(
                        notebook = notebook,
                        onOpen = { onOpenNotebook(notebook.id) },
                        onToggleFavorite = { onToggleFavorite(notebook) },
                        onEdit = { editingNotebook = notebook },
                        onDuplicate = { onDuplicateNotebook(notebook.id) },
                        onMoveEarlier = moveEarlier,
                        onMoveLater = moveLater,
                        onToggleArchive = { onToggleArchived(notebook) },
                        onDelete = { notebookPendingDelete = notebook }
                    )
                }
            }
        }
    }

    if (showCreateNotebookDialog) {
        NotebookEditorDialog(
            onDismiss = { showCreateNotebookDialog = false },
            onConfirm = { title, subject, folderId, coverStyle, colorArgb, paperTemplate ->
                onCreateNotebook(title, subject, folderId, coverStyle, colorArgb, paperTemplate)
                showCreateNotebookDialog = false
            },
            availableFolders = uiState.allFolders,
            initialFolderId = uiState.currentFolderId,
            defaultPaperTemplate = uiState.defaultPaperTemplate
        )
    }

    editingNotebook?.let { target ->
        NotebookEditorDialog(
            onDismiss = { editingNotebook = null },
            onConfirm = { title, subject, folderId, coverStyle, colorArgb, paperTemplate ->
                onUpdateNotebook(
                    target.id,
                    title,
                    subject,
                    folderId,
                    coverStyle,
                    colorArgb,
                    paperTemplate
                )
                editingNotebook = null
            },
            availableFolders = uiState.allFolders,
            existingNotebook = target
        )
    }

    notebookPendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Notebook?",
            message = "Delete \"${target.title}\" and all notes inside it from local device storage? This cannot be undone.",
            onDismiss = { notebookPendingDelete = null },
            onConfirm = {
                onDeleteNotebook(target.id)
                notebookPendingDelete = null
            }
        )
    }

    if (showCreateFolderDialog) {
        FolderEditorDialog(
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name, subject, colorArgb ->
                onCreateFolder(name, subject, colorArgb)
                showCreateFolderDialog = false
            },
            parentFolderName = currentFolderName
        )
    }

    renamingFolder?.let { target ->
        FolderEditorDialog(
            onDismiss = { renamingFolder = null },
            onConfirm = { name, _, _ ->
                onRenameFolder(target.id, name)
                renamingFolder = null
            },
            initialName = target.name,
            initialSubject = target.subject,
            initialColorArgb = target.colorArgb,
            isRename = true
        )
    }

    folderPendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Folder?",
            message = "Delete folder \"${target.name}\" and any nested subfolders inside it? Notebooks directly in it move to Library Root without losing notes.",
            onDismiss = { folderPendingDelete = null },
            onConfirm = {
                onDeleteFolder(target)
                folderPendingDelete = null
            }
        )
    }
}
