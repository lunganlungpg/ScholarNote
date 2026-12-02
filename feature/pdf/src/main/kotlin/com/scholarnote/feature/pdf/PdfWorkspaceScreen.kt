package com.scholarnote.feature.pdf

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixNormal
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scholarnote.core.common.Formatters
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.CanvasToolMode
import com.scholarnote.core.model.PenToolType
import com.scholarnote.core.ui.EmptyWorkspaceCard
import com.scholarnote.feature.editor.HandwritingInkCanvas

@Composable
fun PdfWorkspaceRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PdfWorkspaceViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.selectedPdf != null) {
        viewModel.closePdf()
    }

    PdfWorkspaceScreen(
        uiState = uiState,
        onBack = {
            if (uiState.selectedPdf != null) viewModel.closePdf() else onBack()
        },
        onImportPdfUri = viewModel::importPdfFromUri,
        onOpenPdf = viewModel::openPdf,
        onDeletePdf = viewModel::deletePdf,
        onGoToPage = viewModel::goToPage,
        onToggleBookmark = viewModel::toggleBookmark,
        onSelectToolMode = viewModel::selectToolMode,
        onSelectPen = viewModel::selectPen,
        onCommitStroke = viewModel::commitInkStroke,
        onErasePath = viewModel::eraseInkAt,
        onUpdatePageNote = viewModel::updatePageNote,
        onExportPdfUri = viewModel::exportAnnotatedPdfToUri,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfWorkspaceScreen(
    uiState: PdfWorkspaceUiState,
    onBack: () -> Unit,
    onImportPdfUri: (String) -> Unit,
    onOpenPdf: (com.scholarnote.core.model.PdfDocumentRecord) -> Unit,
    onDeletePdf: (Long) -> Unit,
    onGoToPage: (Int) -> Unit,
    onToggleBookmark: () -> Unit,
    onSelectToolMode: (CanvasToolMode) -> Unit,
    onSelectPen: (PenToolType, Long) -> Unit,
    onCommitStroke: (com.scholarnote.core.model.InkStroke) -> Unit,
    onErasePath: (List<com.scholarnote.core.model.InkPoint>, Float, Boolean) -> Unit,
    onUpdatePageNote: (String) -> Unit,
    onExportPdfUri: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    var showNoteDialog by remember { mutableStateOf(false) }
    var zoomScale by remember(uiState.selectedPdf?.id, uiState.currentPageIndex) { mutableStateOf(1f) }
    var panOffset by remember(uiState.selectedPdf?.id, uiState.currentPageIndex) { mutableStateOf(Offset.Zero) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onImportPdfUri(it.toString()) }
    }
    val pdfExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { onExportPdfUri(it.toString()) }
    }

    val activeDoc = uiState.selectedPdf
    val isBookmarked = activeDoc?.bookmarks?.contains(uiState.currentPageIndex) == true

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = scholarColors.deskBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scholarColors.paperElevated,
                    titleContentColor = scholarColors.inkPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = activeDoc?.title ?: "PDF Research Workspace",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeDoc != null) {
                            Text(
                                text = "Page ${uiState.currentPageIndex + 1} of ${activeDoc.pageCount} • Offline Annotation",
                                style = MaterialTheme.typography.labelSmall,
                                color = scholarColors.mutedInk
                            )
                        }
                    }
                },
                actions = {
                    if (activeDoc != null) {
                        IconButton(onClick = onToggleBookmark) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark PDF page"
                            )
                        }
                        IconButton(onClick = { showNoteDialog = true }) {
                            Icon(Icons.Outlined.Notes, contentDescription = "Page margin note")
                        }
                        IconButton(
                            enabled = !uiState.isExporting,
                            onClick = {
                                val safeName = activeDoc.title.replace(Regex("[^A-Za-z0-9._-]"), "_")
                                pdfExporter.launch("${safeName}_annotated.pdf")
                            }
                        ) {
                            Icon(Icons.Outlined.IosShare, contentDescription = "Export annotated PDF")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeDoc == null) {
                FloatingActionButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Import PDF")
                }
            }
        },
        bottomBar = {
            if (activeDoc != null) {
                Surface(
                    color = scholarColors.paperElevated,
                    border = BorderStroke(1.dp, scholarColors.paperBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = uiState.activeTool == CanvasToolMode.PEN && uiState.activePen == PenToolType.HIGHLIGHTER,
                                onClick = { onSelectPen(PenToolType.HIGHLIGHTER, 0xFFFACC15) },
                                leadingIcon = { Icon(Icons.Outlined.Highlight, null, Modifier.size(16.dp)) },
                                label = { Text("Highlight") }
                            )
                            FilterChip(
                                selected = uiState.activeTool == CanvasToolMode.PEN && uiState.activePen == PenToolType.FOUNTAIN,
                                onClick = { onSelectPen(PenToolType.FOUNTAIN, 0xFFB91C1C) },
                                leadingIcon = { Icon(Icons.Outlined.Draw, null, Modifier.size(16.dp)) },
                                label = { Text("Red Ink") }
                            )
                            FilterChip(
                                selected = uiState.activeTool == CanvasToolMode.PEN && uiState.activePen == PenToolType.BALLPOINT,
                                onClick = { onSelectPen(PenToolType.BALLPOINT, 0xFF1D3557) },
                                leadingIcon = { Icon(Icons.Outlined.Draw, null, Modifier.size(16.dp)) },
                                label = { Text("Blue Pen") }
                            )
                            FilterChip(
                                selected = uiState.activeTool == CanvasToolMode.STROKE_ERASER,
                                onClick = { onSelectToolMode(CanvasToolMode.STROKE_ERASER) },
                                leadingIcon = { Icon(Icons.Outlined.AutoFixNormal, null, Modifier.size(16.dp)) },
                                label = { Text("Eraser") }
                            )
                            FilterChip(
                                selected = uiState.activeTool == CanvasToolMode.PAN_ZOOM,
                                onClick = { onSelectToolMode(CanvasToolMode.PAN_ZOOM) },
                                leadingIcon = { Icon(Icons.Outlined.PanTool, null, Modifier.size(16.dp)) },
                                label = { Text("Pan/Zoom") }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                enabled = uiState.currentPageIndex > 0,
                                onClick = { onGoToPage(uiState.currentPageIndex - 1) }
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.NavigateBefore, null, Modifier.size(18.dp))
                                Text("Prev")
                            }
                            Text(
                                text = "Page ${uiState.currentPageIndex + 1} / ${activeDoc.pageCount}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            OutlinedButton(
                                enabled = uiState.currentPageIndex < activeDoc.pageCount - 1,
                                onClick = { onGoToPage(uiState.currentPageIndex + 1) }
                            ) {
                                Text("Next")
                                Icon(Icons.AutoMirrored.Outlined.NavigateNext, null, Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (activeDoc == null) {
            if (uiState.documents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyWorkspaceCard(
                        title = "No research PDFs imported",
                        message = "Import papers, textbooks, or lecture slides from your device to highlight, write stylus annotations, add margin notes, and export offline.",
                        primaryActionLabel = "Import PDF Document",
                        onPrimaryAction = { pdfPicker.launch(arrayOf("application/pdf")) }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.documents, key = { it.id }) { doc ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPdf(doc) },
                            shape = RoundedCornerShape(16.dp),
                            color = scholarColors.paperElevated,
                            border = BorderStroke(1.dp, scholarColors.paperBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scholarColors.inkPrimary
                                    )
                                    Text(
                                        text = "${doc.pageCount} pages • ${doc.bookmarks.size} bookmarks • ${
                                            Formatters.formatRelativeTime(doc.updatedAt)
                                        }",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scholarColors.mutedInk
                                    )
                                }
                                IconButton(onClick = { onDeletePdf(doc.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, "Delete PDF", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                uiState.statusMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
                if (uiState.currentPageAnnotation.notesText.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Note: ${uiState.currentPageAnnotation.notesText}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val ratio = (uiState.pageLogicalWidthDp / uiState.pageLogicalHeightDp.coerceAtLeast(1f))
                        .coerceIn(0.45f, 1.8f)
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .aspectRatio(ratio)
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        shadowElevation = 4.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            uiState.renderedPageBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "PDF Page ${uiState.currentPageIndex + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            HandwritingInkCanvas(
                                strokes = uiState.currentPageAnnotation.inkStrokes,
                                logicalWidthDp = uiState.pageLogicalWidthDp,
                                logicalHeightDp = uiState.pageLogicalHeightDp,
                                isDarkPaper = false,
                                activeMode = uiState.activeTool,
                                activePen = uiState.activePen,
                                activeColorArgb = uiState.activeColorArgb,
                                activeWidthDp = uiState.activeWidthDp,
                                eraserRadiusDp = 16f,
                                stylusPreferences = uiState.stylusPreferences,
                                systemStylusProfile = uiState.systemStylusProfile,
                                selectedStrokeIds = emptySet(),
                                captureTouchInput = true,
                                onCommitStroke = onCommitStroke,
                                onErasePath = onErasePath,
                                onCompleteLasso = {},
                                onTransformSelected = { _, _, _, _ -> },
                                onCommitTransform = {},
                                onDuplicateSelected = {},
                                onDeleteSelected = {},
                                onClearSelection = {},
                                onBarrelButtonUndo = {},
                                onZoomPanChanged = { z, p ->
                                    zoomScale = z
                                    panOffset = p
                                },
                                zoomScale = zoomScale,
                                panOffset = panOffset,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        var noteDraft by remember(uiState.currentPageIndex) {
            mutableStateOf(uiState.currentPageAnnotation.notesText)
        }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Margin Note • Page ${uiState.currentPageIndex + 1}") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Research commentary or citation note") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePageNote(noteDraft)
                        showNoteDialog = false
                    }
                ) {
                    Text("Save Note")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") }
            }
        )
    }
}
