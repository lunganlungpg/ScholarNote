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
import androidx.compose.material.icons.outlined.DeleteForever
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
import com.scholarnote.core.model.LibraryBucket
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
        onSelectBucket = viewModel::selectBucket,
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
        onMoveNotebookToTrash = viewModel::moveNotebookToTrash,
        onRestoreNotebookFromTrash = viewModel::restoreNotebookFromTrash,
        onEmptyTrash = viewModel::emptyTrash,
        onDeleteNotebookForever = viewModel::deleteNotebookForever,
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
    onSelectBucket: (LibraryBucket) -> Unit,
    onLibraryQueryChange: (String) -> Unit,
    onSortOptionSelected: (NotebookSortOption) -> Unit,
    onToggleViewMode: () -> Unit,
    onCreateFolder: (String, AcademicSubject, Long) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onDeleteFolder: (Folder) -> Unit,
    onCreateNotebook: (String, String, AcademicSubject, Long?, com.scholarnote.core.model.CoverStyle, Long, com.scholarnote.core.model.PaperTemplate) -> Unit,
    onUpdateNotebook: (Long, String, String, AcademicSubject, Long?, com.scholarnote.core.model.CoverStyle, Long, com.scholarnote.core.model.PaperTemplate) -> Unit,
    onDuplicateNotebook: (Long) -> Unit,
    onMoveNotebookEarlier: (Long) -> Unit,
    onMoveNotebookLater: (Long) -> Unit,
    onToggleFavorite: (Notebook) -> Unit,
    onToggleArchived: (Notebook) -> Unit,
    onMoveNotebookToTrash: (Long) -> Unit,
    onRestoreNotebookFromTrash: (Long) -> Unit,
    onEmptyTrash: () -> Unit,
    onDeleteNotebookForever: (Long) -> Unit,
    onOpenNotebook: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    var showCreateNotebookDialog by remember { mutableStateOf(false) }
    var editingNotebook by remember { mutableStateOf<Notebook?>(null) }
    var notebookPendingPermanentDelete by remember { mutableStateOf<Notebook?>(null) }
    var confirmEmptyTrash by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renamingFolder by remember { mutableStateOf<Folder?>(null) }
    var folderPendingDelete by remember { mutableStateOf<Folder?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    val currentFolderName = uiState.breadcrumbs.lastOrNull()?.name
    val isActiveBucket = uiState.libraryBucket == LibraryBucket.ACTIVE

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
                    if (uiState.currentFolderId != null && isActiveBucket) {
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
                                uiState.showTrash -> "Trash"
                                currentFolderName != null -> currentFolderName
                                else -> "Notebook Library"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = scholarColors.inkPrimary
                        )
                        Text(
                            text = when {
                                uiState.showArchived -> "Restore or move archived binders back to Active Library"
                                uiState.showTrash -> "Recover trashed notebooks or delete permanently"
                                else -> "Organize academic binders, folders, and paper templates"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = scholarColors.mutedInk
                        )
                    }
                }

                when {
                    isActiveBucket -> {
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
                    uiState.showTrash && uiState.trashedCount > 0 -> {
                        OutlinedButton(onClick = { confirmEmptyTrash = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Empty Trash")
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
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.libraryBucket == LibraryBucket.ACTIVE,
                            onClick = { onSelectBucket(LibraryBucket.ACTIVE) },
                            label = { Text("Active") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = uiState.libraryBucket == LibraryBucket.ARCHIVED,
                            onClick = { onSelectBucket(LibraryBucket.ARCHIVED) },
                            label = { Text("Archived (${uiState.archivedCount})") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = uiState.libraryBucket == LibraryBucket.TRASH,
                            onClick = { onSelectBucket(LibraryBucket.TRASH) },
                            label = { Text("Trash (${uiState.trashedCount})") }
                        )
                    }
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
                placeholder = { Text("Filter current view by title, description, or discipline...") },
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

        if (isActiveBucket && uiState.breadcrumbs.isNotEmpty()) {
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

        if (isActiveBucket && uiState.childFolders.isNotEmpty()) {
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
                title = when (uiState.libraryBucket) {
                    LibraryBucket.ACTIVE -> "Notebooks"
                    LibraryBucket.ARCHIVED -> "Archived Binders"
                    LibraryBucket.TRASH -> "Trashed Binders"
                },
                subtitle = "${uiState.visibleNotebooks.size} item(s) in current view"
            )
        }

        if (uiState.visibleNotebooks.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyWorkspaceCard(
                    title = when (uiState.libraryBucket) {
                        LibraryBucket.ACTIVE -> "No notebooks in this location"
                        LibraryBucket.ARCHIVED -> "No archived notebooks"
                        LibraryBucket.TRASH -> "Trash is empty"
                    },
                    message = when (uiState.libraryBucket) {
                        LibraryBucket.ACTIVE -> "Create a new notebook here or organize subfolders by semester, module, or research study."
                        LibraryBucket.ARCHIVED -> "Notebooks you archive appear here safely until restored."
                        LibraryBucket.TRASH -> "Moved notebooks appear here so you can restore them anytime or delete permanently."
                    },
                    primaryActionLabel = if (isActiveBucket) "Create Notebook" else null,
                    onPrimaryAction = if (isActiveBucket) {
                        { showCreateNotebookDialog = true }
                    } else {
                        null
                    }
                )
            }
        } else {
            val allowManualReorder = isActiveBucket &&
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

                val onEditAction = if (!uiState.showTrash) {
                    { editingNotebook = notebook }
                } else null
                val onDuplicateAction = if (!uiState.showTrash) {
                    { onDuplicateNotebook(notebook.id) }
                } else null
                val onArchiveAction = if (!uiState.showTrash) {
                    { onToggleArchived(notebook) }
                } else null
                val onRestoreAction = if (uiState.showTrash) {
                    { onRestoreNotebookFromTrash(notebook.id) }
                } else null
                val onDeleteAction: () -> Unit = if (uiState.showTrash) {
                    { notebookPendingPermanentDelete = notebook }
                } else {
                    { onMoveNotebookToTrash(notebook.id) }
                }
                val deleteLabel = if (uiState.showTrash) "Delete forever" else "Move to Trash"

                if (uiState.viewMode == LibraryViewMode.LIST) {
                    NotebookListRow(
                        notebook = notebook,
                        onOpen = {
                            if (!uiState.showTrash) onOpenNotebook(notebook.id)
                        },
                        onToggleFavorite = { onToggleFavorite(notebook) },
                        onEdit = onEditAction,
                        onDuplicate = onDuplicateAction,
                        onMoveEarlier = moveEarlier,
                        onMoveLater = moveLater,
                        onToggleArchive = onArchiveAction,
                        onRestore = onRestoreAction,
                        onDelete = onDeleteAction,
                        deleteActionLabel = deleteLabel
                    )
                } else {
                    NotebookCard(
                        notebook = notebook,
                        onOpen = {
                            if (!uiState.showTrash) onOpenNotebook(notebook.id)
                        },
                        onToggleFavorite = { onToggleFavorite(notebook) },
                        onEdit = onEditAction,
                        onDuplicate = onDuplicateAction,
                        onMoveEarlier = moveEarlier,
                        onMoveLater = moveLater,
                        onToggleArchive = onArchiveAction,
                        onRestore = onRestoreAction,
                        onDelete = onDeleteAction,
                        deleteActionLabel = deleteLabel
                    )
                }
            }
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
            availableFolders = uiState.allFolders,
            initialFolderId = uiState.currentFolderId,
            defaultPaperTemplate = uiState.defaultPaperTemplate
        )
    }

    editingNotebook?.let { target ->
        NotebookEditorDialog(
            onDismiss = { editingNotebook = null },
            onConfirm = { title, description, subject, folderId, coverStyle, colorArgb, paperTemplate ->
                onUpdateNotebook(
                    target.id,
                    title,
                    description,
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

    notebookPendingPermanentDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Forever?",
            message = "Permanently erase \"${target.title}\" and all sections, pages, and blocks inside it? This cannot be undone.",
            confirmLabel = "Delete Forever",
            onDismiss = { notebookPendingPermanentDelete = null },
            onConfirm = {
                onDeleteNotebookForever(target.id)
                notebookPendingPermanentDelete = null
            }
        )
    }

    if (confirmEmptyTrash) {
        ConfirmDeleteDialog(
            title = "Empty Trash?",
            message = "Permanently delete all ${uiState.trashedCount} notebook(s) currently in Trash? This cannot be undone.",
            confirmLabel = "Empty Trash",
            onDismiss = { confirmEmptyTrash = false },
            onConfirm = {
                onEmptyTrash()
                confirmEmptyTrash = false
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
