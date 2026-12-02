package com.scholarnote.feature.notebooks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scholarnote.core.common.Formatters
import com.scholarnote.core.designsystem.components.NotebookCoverArtwork
import com.scholarnote.core.designsystem.components.PaperTemplatePreview
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.ContentBlock
import com.scholarnote.core.model.ContentBlockType
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.PageSizePreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.ScholarPage
import com.scholarnote.core.model.Section
import com.scholarnote.core.ui.AddTagDialog
import com.scholarnote.core.ui.ConfirmDeleteDialog
import com.scholarnote.core.ui.CreateNoteDialog
import com.scholarnote.core.ui.CreatePageDialog
import com.scholarnote.core.ui.EmptyWorkspaceCard
import com.scholarnote.core.ui.NoteSummaryCard
import com.scholarnote.core.ui.NotebookEditorDialog
import com.scholarnote.core.ui.ScholarSectionHeader
import com.scholarnote.core.ui.SectionEditorDialog

@Composable
fun NotebookDetailRoute(
    onBack: () -> Unit,
    onOpenPage: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotebookDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NotebookDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenPage = onOpenPage,
        onSelectSection = viewModel::selectSection,
        onInspectPage = viewModel::inspectPage,
        onCreateSection = viewModel::createSection,
        onRenameSection = viewModel::renameSection,
        onDeleteSection = viewModel::deleteSection,
        onCreatePage = viewModel::createPage,
        onDuplicatePage = viewModel::duplicatePage,
        onMovePageEarlier = viewModel::movePageEarlier,
        onMovePageLater = viewModel::movePageLater,
        onTogglePageFavorite = viewModel::togglePageFavorite,
        onDeletePage = viewModel::deletePage,
        onAddBlock = viewModel::addBlockToInspectedPage,
        onDeleteBlock = viewModel::deleteBlock,
        onAttachTag = viewModel::attachTag,
        onDetachTag = viewModel::detachTag,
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun NotebookDetailScreen(
    uiState: NotebookDetailUiState,
    onBack: () -> Unit,
    onOpenPage: (Long) -> Unit,
    onSelectSection: (Long?) -> Unit,
    onInspectPage: (Long?) -> Unit,
    onCreateSection: (String) -> Unit,
    onRenameSection: (Long, String) -> Unit,
    onDeleteSection: (Long) -> Unit,
    onCreatePage: (Long?, String, PaperTemplate, PageSizePreset) -> Unit,
    onDuplicatePage: (Long) -> Unit,
    onMovePageEarlier: (Long) -> Unit,
    onMovePageLater: (Long) -> Unit,
    onTogglePageFavorite: (ScholarPage) -> Unit,
    onDeletePage: (Long) -> Unit,
    onAddBlock: (ContentBlockType, String) -> Unit,
    onDeleteBlock: (Long) -> Unit,
    onAttachTag: (String, Long) -> Unit,
    onDetachTag: (Long) -> Unit,
    onCreateNote: (String, String, PaperTemplate) -> Unit,
    onUpdateNotebook: (String, String, com.scholarnote.core.model.AcademicSubject, Long?, com.scholarnote.core.model.CoverStyle, Long, PaperTemplate) -> Unit,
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
    var showCreatePageDialog by remember { mutableStateOf(false) }
    var showCreateSectionDialog by remember { mutableStateOf(false) }
    var renamingSection by remember { mutableStateOf<Section?>(null) }
    var sectionPendingDelete by remember { mutableStateOf<Section?>(null) }
    var pagePendingDelete by remember { mutableStateOf<ScholarPage?>(null) }
    var showEditNotebookDialog by remember { mutableStateOf(false) }
    var showAddTagDialog by remember { mutableStateOf(false) }
    var inspectedNote by remember { mutableStateOf<NoteItem?>(null) }
    var notePendingDelete by remember { mutableStateOf<NoteItem?>(null) }

    val selectedSection = uiState.selectedSectionId?.let { id ->
        uiState.sections.firstOrNull { it.id == id }
    }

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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (notebook != null) {
                            Text(
                                text = "${notebook.subject.displayName} • ${uiState.sections.size} section(s) • ${uiState.pages.size} page(s)",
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
                            onClick = { showCreatePageDialog = true },
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Page")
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NotebookCoverArtwork(
                                title = notebook.title,
                                subjectLabel = notebook.subject.shortCode,
                                colorArgb = notebook.colorArgb,
                                coverStyle = notebook.coverStyle,
                                paperTemplate = notebook.paperTemplate,
                                pageCount = uiState.pages.size.coerceAtLeast(notebook.pageCount),
                                modifier = Modifier
                                    .width(100.dp)
                                    .height(130.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = notebook.subject.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (notebook.description.isNotBlank()) {
                                    Text(
                                        text = notebook.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scholarColors.inkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Template: ${notebook.paperTemplate.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scholarColors.mutedInk
                                )
                                Text(
                                    text = "Folder: ${folderName ?: "Library Root"}  •  Opened ${Formatters.formatRelativeTime(notebook.lastOpenedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scholarColors.mutedInk
                                )
                                PaperTemplatePreview(
                                    template = notebook.paperTemplate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.tags.forEach { tag ->
                                AssistChip(
                                    onClick = { onDetachTag(tag.id) },
                                    label = { Text(tag.name) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Label,
                                            contentDescription = null,
                                            tint = Color(tag.colorArgb),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Remove tag ${tag.name}",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                            }
                            AssistChip(
                                onClick = { showAddTagDialog = true },
                                label = { Text("+ Tag") }
                            )
                        }
                    }
                }
            }

            item {
                ScholarSectionHeader(
                    title = "Sections",
                    subtitle = "Organize this notebook into chapters, topics, or lab modules",
                    actionLabel = "+ Section",
                    onActionClick = { showCreateSectionDialog = true }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.selectedSectionId == null,
                                onClick = { onSelectSection(null) },
                                label = { Text("All (${uiState.pages.size})") }
                            )
                        }
                        items(uiState.sections, key = { it.id }) { section ->
                            val count = uiState.pages.count { it.sectionId == section.id }
                            FilterChip(
                                selected = uiState.selectedSectionId == section.id,
                                onClick = { onSelectSection(section.id) },
                                label = { Text("${section.title} ($count)") }
                            )
                        }
                    }

                    if (selectedSection != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { renamingSection = selectedSection }) {
                                Text("Rename Section")
                            }
                            if (uiState.sections.size > 1) {
                                OutlinedButton(onClick = { sectionPendingDelete = selectedSection }) {
                                    Text("Delete Section")
                                }
                            }
                        }
                    }
                }
            }

            item {
                ScholarSectionHeader(
                    title = selectedSection?.let { "Pages in ${it.title}" } ?: "All Pages",
                    subtitle = "${uiState.visiblePages.size} page(s) • Tap a page to open the Rich Text Editor",
                    actionLabel = "+ Add Page",
                    onActionClick = { showCreatePageDialog = true }
                )
            }

            if (uiState.visiblePages.isEmpty()) {
                item {
                    EmptyWorkspaceCard(
                        title = "No pages in this section",
                        message = "Add a structured A4, Letter, or Slide page with your chosen academic paper template.",
                        primaryActionLabel = "Add Page",
                        onPrimaryAction = { showCreatePageDialog = true }
                    )
                }
            } else {
                itemsIndexed(uiState.visiblePages, key = { _, page -> "page_${page.id}" }) { index, page ->
                    val sectionLabel = uiState.sections.firstOrNull { it.id == page.sectionId }?.title
                    PageRowCard(
                        page = page,
                        sectionTitle = sectionLabel,
                        onOpen = { onOpenPage(page.id) },
                        onInspectBlocks = { onInspectPage(page.id) },
                        onToggleFavorite = { onTogglePageFavorite(page) },
                        onDuplicate = { onDuplicatePage(page.id) },
                        onMoveUp = if (index > 0) {
                            { onMovePageEarlier(page.id) }
                        } else null,
                        onMoveDown = if (index < uiState.visiblePages.lastIndex) {
                            { onMovePageLater(page.id) }
                        } else null,
                        onDelete = { pagePendingDelete = page }
                    )
                }
            }

            item {
                ScholarSectionHeader(
                    title = "Legacy Lecture Summaries",
                    subtitle = "${uiState.notes.size} note summary entry(ies)",
                    actionLabel = "+ Summary",
                    onActionClick = { showCreateNoteDialog = true }
                )
            }

            if (uiState.notes.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scholarColors.paperSurface,
                        border = BorderStroke(1.dp, scholarColors.paperBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Use Pages above or add quick summary entries synced to your Dashboard.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scholarColors.mutedInk,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showCreateNoteDialog = true }) {
                                Icon(Icons.AutoMirrored.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }
                }
            } else {
                items(uiState.notes, key = { "note_${it.id}" }) { note ->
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

    if (showCreatePageDialog && notebook != null) {
        CreatePageDialog(
            sections = uiState.sections,
            initialSectionId = uiState.selectedSectionId,
            defaultPaperTemplate = notebook.paperTemplate,
            onDismiss = { showCreatePageDialog = false },
            onConfirm = { secId, title, template, pageSize ->
                onCreatePage(secId, title, template, pageSize)
                showCreatePageDialog = false
            }
        )
    }

    if (showCreateSectionDialog) {
        SectionEditorDialog(
            onDismiss = { showCreateSectionDialog = false },
            onConfirm = { title ->
                onCreateSection(title)
                showCreateSectionDialog = false
            }
        )
    }

    renamingSection?.let { sec ->
        SectionEditorDialog(
            initialTitle = sec.title,
            isRename = true,
            onDismiss = { renamingSection = null },
            onConfirm = { newTitle ->
                onRenameSection(sec.id, newTitle)
                renamingSection = null
            }
        )
    }

    sectionPendingDelete?.let { sec ->
        ConfirmDeleteDialog(
            title = "Delete Section?",
            message = "Delete section \"${sec.title}\"? All pages in it will move safely to another section inside this notebook.",
            onDismiss = { sectionPendingDelete = null },
            onConfirm = {
                onDeleteSection(sec.id)
                sectionPendingDelete = null
            }
        )
    }

    pagePendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Page?",
            message = "Delete \"${target.title}\" and its stored content blocks?",
            onDismiss = { pagePendingDelete = null },
            onConfirm = {
                onDeletePage(target.id)
                pagePendingDelete = null
            }
        )
    }

    uiState.inspectedPage?.let { page ->
        PageBlocksInspectorDialog(
            page = page,
            blocks = uiState.inspectedPageBlocks,
            onDismiss = { onInspectPage(null) },
            onAddBlock = onAddBlock,
            onDeleteBlock = onDeleteBlock
        )
    }

    if (showAddTagDialog) {
        AddTagDialog(
            onDismiss = { showAddTagDialog = false },
            onConfirm = { name, colorArgb ->
                onAttachTag(name, colorArgb)
                showAddTagDialog = false
            }
        )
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
            onConfirm = { title, description, subject, folderId, coverStyle, colorArgb, paperTemplate ->
                onUpdateNotebook(
                    title,
                    description,
                    subject,
                    folderId,
                    coverStyle,
                    colorArgb,
                    paperTemplate
                )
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
            title = "Delete Summary Entry?",
            message = "Remove \"${target.title}\" from \"${notebook?.title ?: "this notebook"}\"?",
            onDismiss = { notePendingDelete = null },
            onConfirm = {
                onDeleteNote(target.id)
                notePendingDelete = null
            }
        )
    }
}

@Composable
private fun PageRowCard(
    page: ScholarPage,
    sectionTitle: String?,
    onOpen: () -> Unit,
    onInspectBlocks: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val scholarColors = LocalScholarColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    val sizePreset = PageSizePreset.matchingOrA4(page.widthDp, page.heightDp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(16.dp),
        color = scholarColors.paperElevated,
        border = BorderStroke(1.dp, scholarColors.paperBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaperTemplatePreview(
                template = page.paperTemplate,
                modifier = Modifier
                    .width(52.dp)
                    .height(68.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${page.pageNumber}. ${page.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scholarColors.inkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(
                        sectionTitle,
                        page.paperTemplate.displayName,
                        sizePreset.label,
                        "${page.blockCount} block(s)"
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scholarColors.mutedInk
                )
                Text(
                    text = "Updated ${Formatters.formatRelativeTime(page.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scholarColors.mutedInk
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (page.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Favorite page",
                    tint = if (page.isFavorite) Color(0xFFE09F3E) else scholarColors.mutedInk
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Page actions",
                        tint = scholarColors.mutedInk
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Inspect blocks") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onInspectBlocks()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate page") },
                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        }
                    )
                    onMoveUp?.let { action ->
                        DropdownMenuItem(
                            text = { Text("Move up") },
                            leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                action()
                            }
                        )
                    }
                    onMoveDown?.let { action ->
                        DropdownMenuItem(
                            text = { Text("Move down") },
                            leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                action()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Delete page", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PageBlocksInspectorDialog(
    page: ScholarPage,
    blocks: List<ContentBlock>,
    onDismiss: () -> Unit,
    onAddBlock: (ContentBlockType, String) -> Unit,
    onDeleteBlock: (Long) -> Unit
) {
    var draftType by remember { mutableStateOf(ContentBlockType.RICH_TEXT) }
    var draftContent by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Page ${page.pageNumber}: ${page.title}",
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${page.paperTemplate.displayName} • ${blocks.size} structured block(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (blocks.isEmpty()) {
                    Text(
                        text = "No content blocks yet. Add a structured text or equation block below (full rich-text & handwriting canvas opens in Milestones 3–4).",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    blocks.forEach { block ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${block.sortOrder + 1} • ${block.blockType.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = block.plainText.ifBlank { block.payloadJson },
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteBlock(block.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete block",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(ContentBlockType.RICH_TEXT, ContentBlockType.EQUATION)) { type ->
                        FilterChip(
                            selected = draftType == type,
                            onClick = { draftType = type },
                            label = { Text(type.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = draftContent,
                    onValueChange = { draftContent = it },
                    label = {
                        Text(
                            if (draftType == ContentBlockType.EQUATION) {
                                "LaTeX / equation text"
                            } else {
                                "Structured note block"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            if (draftType == ContentBlockType.EQUATION) {
                                "e.g., \\hat{\\beta} = (X^T X)^{-1} X^T y"
                            } else {
                                "Add paragraph, theorem, or note item..."
                            }
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    enabled = draftContent.trim().isNotEmpty(),
                    onClick = {
                        onAddBlock(draftType, draftContent.trim())
                        draftContent = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save ${draftType.label} Block")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
