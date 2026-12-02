package com.scholarnote.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scholarnote.core.common.Formatters
import com.scholarnote.core.designsystem.components.NotebookCoverArtwork
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.NoteItem
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.StorageSummary

@Composable
fun ScholarSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalScholarColors.current.mutedInk
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
fun SubjectFilterRow(
    selectedSubject: AcademicSubject?,
    onSelectSubject: (AcademicSubject?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selectedSubject == null,
                onClick = { onSelectSubject(null) },
                label = { Text("All Disciplines") }
            )
        }
        items(AcademicSubject.entries) { subject ->
            FilterChip(
                selected = selectedSubject == subject,
                onClick = {
                    onSelectSubject(if (selectedSubject == subject) null else subject)
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(subject.defaultColorArgb))
                    )
                },
                label = { Text(subject.displayName) },
                colors = FilterChipDefaults.filterChipColors()
            )
        }
    }
}

@Composable
fun NotebookCard(
    notebook: Notebook,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onToggleArchive: (() -> Unit)? = null,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onRestore: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    deleteActionLabel: String = "Delete"
) {
    val scholarColors = LocalScholarColors.current
    val hasActions = onEdit != null ||
        onDuplicate != null ||
        onToggleArchive != null ||
        onMoveEarlier != null ||
        onMoveLater != null ||
        onRestore != null ||
        onDelete != null

    Surface(
        modifier = modifier.clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = scholarColors.paperElevated,
        border = BorderStroke(1.dp, scholarColors.paperBorder),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                NotebookCoverArtwork(
                    title = notebook.title,
                    subjectLabel = notebook.subject.shortCode,
                    colorArgb = notebook.colorArgb,
                    coverStyle = notebook.coverStyle,
                    paperTemplate = notebook.paperTemplate,
                    pageCount = notebook.pageCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.76f)
                )

                Surface(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.28f)
                ) {
                    Icon(
                        imageVector = if (notebook.isFavorite) {
                            Icons.Rounded.Star
                        } else {
                            Icons.Outlined.StarBorder
                        },
                        contentDescription = if (notebook.isFavorite) {
                            "Remove from favorites"
                        } else {
                            "Add to favorites"
                        },
                        tint = if (notebook.isFavorite) Color(0xFFFFD54F) else Color.White,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = notebook.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = scholarColors.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${notebook.subject.displayName} • ${notebook.paperTemplate.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = scholarColors.mutedInk
                    )
                    Text(
                        text = "Opened ${Formatters.formatRelativeTime(notebook.lastOpenedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = scholarColors.mutedInk
                    )
                }

                if (hasActions) {
                    NotebookActionsMenuButton(
                        notebook = notebook,
                        onEdit = onEdit,
                        onDuplicate = onDuplicate,
                        onMoveEarlier = onMoveEarlier,
                        onMoveLater = onMoveLater,
                        onToggleArchive = onToggleArchive,
                        onRestore = onRestore,
                        onDelete = onDelete,
                        deleteActionLabel = deleteActionLabel
                    )
                }
            }
        }
    }
}

@Composable
fun NotebookListRow(
    notebook: Notebook,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onToggleArchive: (() -> Unit)? = null,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onRestore: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    deleteActionLabel: String = "Delete"
) {
    val scholarColors = LocalScholarColors.current
    val hasActions = onEdit != null ||
        onDuplicate != null ||
        onToggleArchive != null ||
        onMoveEarlier != null ||
        onMoveLater != null ||
        onRestore != null ||
        onDelete != null

    Surface(
        modifier = modifier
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
            NotebookCoverArtwork(
                title = notebook.title,
                subjectLabel = notebook.subject.shortCode,
                colorArgb = notebook.colorArgb,
                coverStyle = notebook.coverStyle,
                paperTemplate = notebook.paperTemplate,
                pageCount = notebook.pageCount,
                modifier = Modifier
                    .width(56.dp)
                    .height(72.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notebook.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scholarColors.inkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${notebook.subject.displayName} • ${notebook.paperTemplate.displayName} • ${notebook.pageCount} page(s)",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scholarColors.mutedInk
                )
                Text(
                    text = "Modified ${Formatters.formatRelativeTime(notebook.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scholarColors.mutedInk
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (notebook.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (notebook.isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (notebook.isFavorite) Color(0xFFE09F3E) else scholarColors.mutedInk
                )
            }
            if (hasActions) {
                NotebookActionsMenuButton(
                    notebook = notebook,
                    onEdit = onEdit,
                    onDuplicate = onDuplicate,
                    onMoveEarlier = onMoveEarlier,
                    onMoveLater = onMoveLater,
                    onToggleArchive = onToggleArchive,
                    onRestore = onRestore,
                    onDelete = onDelete,
                    deleteActionLabel = deleteActionLabel
                )
            }
        }
    }
}

@Composable
private fun NotebookActionsMenuButton(
    notebook: Notebook,
    onEdit: (() -> Unit)?,
    onDuplicate: (() -> Unit)?,
    onMoveEarlier: (() -> Unit)?,
    onMoveLater: (() -> Unit)?,
    onToggleArchive: (() -> Unit)?,
    onRestore: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    deleteActionLabel: String
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val scholarColors = LocalScholarColors.current
    Box {
        IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = "Notebook actions",
                tint = scholarColors.mutedInk,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            onEdit?.let { action ->
                DropdownMenuItem(
                    text = { Text("Edit details") },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }
            onDuplicate?.let { action ->
                DropdownMenuItem(
                    text = { Text("Duplicate") },
                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }
            onMoveEarlier?.let { action ->
                DropdownMenuItem(
                    text = { Text("Move earlier") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }
            onMoveLater?.let { action ->
                DropdownMenuItem(
                    text = { Text("Move later") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }
            onToggleArchive?.let { action ->
                DropdownMenuItem(
                    text = { Text(if (notebook.isArchived) "Unarchive" else "Archive") },
                    leadingIcon = {
                        Icon(
                            if (notebook.isArchived) {
                                Icons.Outlined.Unarchive
                            } else {
                                Icons.Outlined.Archive
                            },
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }
            onRestore?.let { action ->
                DropdownMenuItem(
                    text = { Text("Restore") },
                    leadingIcon = { Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }
            onDelete?.let { action ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = deleteActionLabel,
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        action()
                    }
                )
            }
        }
    }
}

@Composable
fun SubjectShortcutCard(
    subject: AcademicSubject,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    val tint = Color(subject.defaultColorArgb)
    Surface(
        modifier = modifier
            .width(126.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) tint.copy(alpha = 0.14f) else scholarColors.paperElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) tint else scholarColors.paperBorder
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tint)
                )
                Text(
                    text = subject.shortCode,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subject.displayName,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = scholarColors.inkPrimary
            )
        }
    }
}

@Composable
fun NoteSummaryCard(
    note: NoteItem,
    onOpen: () -> Unit,
    onTogglePinned: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null
) {
    val scholarColors = LocalScholarColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(16.dp),
        color = scholarColors.paperSurface,
        border = BorderStroke(1.dp, scholarColors.paperBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(note.subject.defaultColorArgb))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scholarColors.inkPrimary
                )
                if (note.previewText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = note.previewText,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = scholarColors.mutedInk
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "${note.subject.shortCode} • ${note.paperTemplate.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${note.notebookTitle} • ${Formatters.formatRelativeTime(note.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = scholarColors.mutedInk
                    )
                }
            }
            IconButton(onClick = onTogglePinned) {
                Icon(
                    imageVector = if (note.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                    tint = if (note.isPinned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        scholarColors.mutedInk
                    }
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (note.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (note.isFavorite) "Unfavorite note" else "Favorite note",
                    tint = if (note.isFavorite) Color(0xFFE09F3E) else scholarColors.mutedInk
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete note",
                        tint = scholarColors.mutedInk
                    )
                }
            }
        }
    }
}

@Composable
fun StorageOverviewCard(
    summary: StorageSummary,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = scholarColors.paperElevated,
        border = BorderStroke(1.dp, scholarColors.paperBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Offline Local Storage",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scholarColors.inkPrimary
                    )
                    Text(
                        text = "All notebooks & metadata stored privately on device",
                        style = MaterialTheme.typography.bodySmall,
                        color = scholarColors.mutedInk
                    )
                }
                Text(
                    text = Formatters.formatBytes(summary.totalUsedBytes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StorageMetricPill(
                    label = "Notebooks",
                    value = summary.notebookCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                StorageMetricPill(
                    label = "Notes",
                    value = summary.noteCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                StorageMetricPill(
                    label = "Folders",
                    value = summary.folderCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Sections: ${summary.sectionCount}  •  Pages: ${summary.pageCount}  •  Trash: ${summary.trashedCount}",
                style = MaterialTheme.typography.labelSmall,
                color = scholarColors.inkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Room DB: ${Formatters.formatBytes(summary.databaseBytes)}  •  Workspace files: ${Formatters.formatBytes(summary.filesBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = scholarColors.mutedInk
            )
        }
    }
}

@Composable
private fun StorageMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = scholarColors.paperSurface,
        border = BorderStroke(1.dp, scholarColors.paperBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scholarColors.inkPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = scholarColors.mutedInk
            )
        }
    }
}

@Composable
fun EmptyWorkspaceCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null
) {
    val scholarColors = LocalScholarColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = scholarColors.paperSurface,
        border = BorderStroke(1.dp, scholarColors.paperBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = scholarColors.inkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = scholarColors.mutedInk
            )
            if (!primaryActionLabel.isNullOrBlank() && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onPrimaryAction) {
                    Text(primaryActionLabel)
                }
            }
        }
    }
}

@Composable
fun FolderChipCard(
    name: String,
    subjectLabel: String,
    colorArgb: Long,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val scholarColors = LocalScholarColors.current

    Surface(
        modifier = modifier.clickable(onClick = onOpen),
        shape = RoundedCornerShape(16.dp),
        color = scholarColors.paperElevated,
        border = BorderStroke(1.dp, scholarColors.paperBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(colorArgb).copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = Color(colorArgb),
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scholarColors.inkPrimary
                )
                Text(
                    text = subjectLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = scholarColors.mutedInk
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Folder actions",
                        tint = scholarColors.mutedInk
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename folder") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text("Delete folder", color = MaterialTheme.colorScheme.error)
                        },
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
