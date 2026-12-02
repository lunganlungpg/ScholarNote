package com.scholarnote.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scholarnote.core.designsystem.components.NotebookCoverArtwork
import com.scholarnote.core.designsystem.components.PaperTemplatePreview
import com.scholarnote.core.model.AcademicSubject
import com.scholarnote.core.model.CoverStyle
import com.scholarnote.core.model.Folder
import com.scholarnote.core.model.Notebook
import com.scholarnote.core.model.NotebookColorPalette
import com.scholarnote.core.model.PageSizePreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.Section

@Composable
fun NotebookEditorDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        description: String,
        subject: AcademicSubject,
        folderId: Long?,
        coverStyle: CoverStyle,
        colorArgb: Long,
        paperTemplate: PaperTemplate
    ) -> Unit,
    availableFolders: List<Folder>,
    existingNotebook: Notebook? = null,
    initialFolderId: Long? = null,
    defaultPaperTemplate: PaperTemplate = PaperTemplate.DOTTED
) {
    var title by remember { mutableStateOf(existingNotebook?.title.orEmpty()) }
    var description by remember { mutableStateOf(existingNotebook?.description.orEmpty()) }
    var subject by remember {
        mutableStateOf(existingNotebook?.subject ?: AcademicSubject.MATHEMATICS)
    }
    var selectedFolderId by remember {
        mutableStateOf(existingNotebook?.folderId ?: initialFolderId)
    }
    var coverStyle by remember {
        mutableStateOf(existingNotebook?.coverStyle ?: CoverStyle.CLASSIC_SPINE)
    }
    var colorArgb by remember {
        mutableLongStateOf(
            existingNotebook?.colorArgb ?: AcademicSubject.MATHEMATICS.defaultColorArgb
        )
    }
    var userCustomizedColor by remember { mutableStateOf(existingNotebook != null) }
    var paperTemplate by remember {
        mutableStateOf(existingNotebook?.paperTemplate ?: defaultPaperTemplate)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingNotebook == null) "Create Notebook" else "Edit Notebook",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    NotebookCoverArtwork(
                        title = title.ifBlank { "Untitled Notebook" },
                        subjectLabel = subject.shortCode,
                        colorArgb = colorArgb,
                        coverStyle = coverStyle,
                        paperTemplate = paperTemplate,
                        pageCount = existingNotebook?.pageCount ?: 1,
                        modifier = Modifier
                            .width(116.dp)
                            .height(148.dp)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Notebook title") },
                    placeholder = { Text("e.g., Linear Regression & Design") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / course code (optional)") },
                    placeholder = { Text("e.g., STAT 510 • Generalized Linear Models") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Subject discipline",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AcademicSubject.entries) { candidate ->
                        FilterChip(
                            selected = subject == candidate,
                            onClick = {
                                subject = candidate
                                if (!userCustomizedColor) {
                                    colorArgb = candidate.defaultColorArgb
                                }
                            },
                            label = { Text(candidate.displayName) }
                        )
                    }
                }

                if (availableFolders.isNotEmpty()) {
                    Text(
                        text = "Folder placement",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedFolderId == null,
                                onClick = { selectedFolderId = null },
                                label = { Text("Library Root") }
                            )
                        }
                        items(availableFolders) { folder ->
                            FilterChip(
                                selected = selectedFolderId == folder.id,
                                onClick = { selectedFolderId = folder.id },
                                label = { Text(folder.name) }
                            )
                        }
                    }
                }

                Text(
                    text = "Cover style",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CoverStyle.entries) { style ->
                        FilterChip(
                            selected = coverStyle == style,
                            onClick = { coverStyle = style },
                            label = { Text(style.displayName) }
                        )
                    }
                }

                Text(
                    text = "Cover color",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(NotebookColorPalette.presets) { (label, presetArgb) ->
                        val selected = colorArgb == presetArgb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(presetArgb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        Color.White.copy(alpha = 0.6f)
                                    },
                                    shape = CircleShape
                                )
                                .clickable {
                                    userCustomizedColor = true
                                    colorArgb = presetArgb
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = label,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Default paper template",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PaperTemplate.entries) { candidate ->
                        val selected = paperTemplate == candidate
                        Surface(
                            modifier = Modifier
                                .width(88.dp)
                                .clickable { paperTemplate = candidate },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                PaperTemplatePreview(
                                    template = candidate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = candidate.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.trim().isNotEmpty(),
                onClick = {
                    onConfirm(
                        title.trim(),
                        description.trim(),
                        subject,
                        selectedFolderId,
                        coverStyle,
                        colorArgb,
                        paperTemplate
                    )
                }
            ) {
                Text(if (existingNotebook == null) "Create" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun FolderEditorDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, subject: AcademicSubject, colorArgb: Long) -> Unit,
    initialName: String = "",
    initialSubject: AcademicSubject = AcademicSubject.OTHER,
    initialColorArgb: Long = AcademicSubject.OTHER.defaultColorArgb,
    parentFolderName: String? = null,
    isRename: Boolean = false
) {
    var name by remember { mutableStateOf(initialName) }
    var subject by remember { mutableStateOf(initialSubject) }
    var colorArgb by remember { mutableLongStateOf(initialColorArgb) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    isRename -> "Rename Folder"
                    parentFolderName != null -> "New Subfolder in $parentFolderName"
                    else -> "Create Folder"
                },
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name") },
                    placeholder = { Text("e.g., Fall Semester / Lab Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isRename) {
                    Text(
                        text = "Primary subject",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AcademicSubject.entries) { candidate ->
                            FilterChip(
                                selected = subject == candidate,
                                onClick = {
                                    subject = candidate
                                    colorArgb = candidate.defaultColorArgb
                                },
                                label = { Text(candidate.displayName) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty(),
                onClick = { onConfirm(name.trim(), subject, colorArgb) }
            ) {
                Text(if (isRename) "Save" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CreateNoteDialog(
    notebooks: List<Notebook>,
    onDismiss: () -> Unit,
    onConfirm: (
        notebookId: Long,
        title: String,
        previewText: String,
        paperTemplate: PaperTemplate
    ) -> Unit,
    preselectedNotebookId: Long? = null
) {
    var selectedNotebookId by remember {
        mutableLongStateOf(
            preselectedNotebookId ?: notebooks.firstOrNull()?.id ?: -1L
        )
    }
    val chosenNotebook = notebooks.firstOrNull { it.id == selectedNotebookId }
    var title by remember { mutableStateOf("") }
    var previewText by remember { mutableStateOf("") }
    var paperTemplate by remember(chosenNotebook?.id) {
        mutableStateOf(chosenNotebook?.paperTemplate ?: PaperTemplate.DOTTED)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Note", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (notebooks.isEmpty()) {
                    Text(
                        text = "Create at least one notebook first before adding a note.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    if (preselectedNotebookId == null) {
                        Text(
                            text = "Target notebook",
                            style = MaterialTheme.typography.labelLarge
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(notebooks) { nb ->
                                FilterChip(
                                    selected = selectedNotebookId == nb.id,
                                    onClick = { selectedNotebookId = nb.id },
                                    label = { Text(nb.title) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Note title") },
                        placeholder = { Text("e.g., Week 4 — Variance Components") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = previewText,
                        onValueChange = { previewText = it },
                        label = { Text("Opening summary / lecture topic (optional)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Page template",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PaperTemplate.entries) { candidate ->
                            FilterChip(
                                selected = paperTemplate == candidate,
                                onClick = { paperTemplate = candidate },
                                label = { Text(candidate.displayName) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = notebooks.isNotEmpty() && selectedNotebookId > 0L && title.trim().isNotEmpty(),
                onClick = {
                    onConfirm(
                        selectedNotebookId,
                        title.trim(),
                        previewText.trim(),
                        paperTemplate
                    )
                }
            ) {
                Text("Create Note")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String = "Delete"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SectionEditorDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String) -> Unit,
    initialTitle: String = "",
    isRename: Boolean = false
) {
    var title by remember { mutableStateOf(initialTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isRename) "Rename Section" else "Create Section",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Section title") },
                placeholder = { Text("e.g., Week 3 Lectures / Lab Protocols") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                enabled = title.trim().isNotEmpty(),
                onClick = { onConfirm(title.trim()) }
            ) {
                Text(if (isRename) "Save" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CreatePageDialog(
    sections: List<Section>,
    initialSectionId: Long?,
    defaultPaperTemplate: PaperTemplate,
    onDismiss: () -> Unit,
    onConfirm: (
        sectionId: Long?,
        title: String,
        paperTemplate: PaperTemplate,
        pageSize: PageSizePreset
    ) -> Unit
) {
    var selectedSectionId by remember {
        mutableStateOf(initialSectionId ?: sections.firstOrNull()?.id)
    }
    var title by remember { mutableStateOf("") }
    var paperTemplate by remember { mutableStateOf(defaultPaperTemplate) }
    var pageSize by remember { mutableStateOf(PageSizePreset.A4) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Page", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Page title (optional)") },
                    placeholder = { Text("e.g., Derivation of Normal Equations") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (sections.isNotEmpty()) {
                    Text(
                        text = "Section",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sections) { sec ->
                            FilterChip(
                                selected = selectedSectionId == sec.id,
                                onClick = { selectedSectionId = sec.id },
                                label = { Text(sec.title) }
                            )
                        }
                    }
                }

                Text(
                    text = "Page size",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PageSizePreset.entries) { preset ->
                        FilterChip(
                            selected = pageSize == preset,
                            onClick = { pageSize = preset },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Text(
                    text = "Paper template",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PaperTemplate.entries) { candidate ->
                        val selected = paperTemplate == candidate
                        Surface(
                            modifier = Modifier
                                .width(84.dp)
                                .clickable { paperTemplate = candidate },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                PaperTemplatePreview(
                                    template = candidate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = candidate.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(selectedSectionId, title.trim(), paperTemplate, pageSize)
                }
            ) {
                Text("Add Page")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddTagDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorArgb: Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var colorArgb by remember { mutableLongStateOf(NotebookColorPalette.presets.first().second) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Notebook Tag", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tag label") },
                    placeholder = { Text("e.g., Exam Prep, Lab 2, Thesis") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(NotebookColorPalette.presets) { (label, presetArgb) ->
                        val selected = colorArgb == presetArgb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(presetArgb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.6f),
                                    shape = CircleShape
                                )
                                .clickable { colorArgb = presetArgb },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = label,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty(),
                onClick = { onConfirm(name.trim(), colorArgb) }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
