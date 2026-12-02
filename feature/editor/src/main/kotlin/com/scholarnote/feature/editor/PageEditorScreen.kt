package com.scholarnote.feature.editor

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.AutoFixNormal
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scholarnote.core.common.Formatters
import com.scholarnote.core.designsystem.components.PaperTemplatePreview
import com.scholarnote.core.designsystem.theme.LocalScholarColors
import com.scholarnote.core.model.CanvasToolMode
import com.scholarnote.core.model.ContentBlockType
import com.scholarnote.core.model.GraphBlockPayload
import com.scholarnote.core.model.GraphPlotType
import com.scholarnote.core.model.InkColorPalette
import com.scholarnote.core.model.InkPoint
import com.scholarnote.core.model.InkStroke
import com.scholarnote.core.model.PageTintPalette
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.ParagraphAlignment
import com.scholarnote.core.model.PenToolType
import com.scholarnote.core.model.RichSpanOps
import com.scholarnote.core.model.RichTextBlockPayload
import com.scholarnote.core.model.RichTextColorPalette
import com.scholarnote.core.model.RichTextHighlightPalette
import com.scholarnote.core.model.SaveStatus
import com.scholarnote.core.model.StylusPreferences
import com.scholarnote.core.model.SystemStylusProfile
import com.scholarnote.core.model.TextBlockStyle
import com.scholarnote.core.science.math.LatexAstParser
import com.scholarnote.core.science.stats.StatisticsEngine
import com.scholarnote.core.ui.EmptyWorkspaceCard
import com.scholarnote.core.ui.LatexEquationView
import com.scholarnote.core.ui.ScientificChartView
import java.io.File

@Composable
fun PageEditorRoute(
    onBack: () -> Unit,
    onSwitchPage: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PageEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.saveNow(onSaved = onBack)
    }

    PageEditorScreen(
        uiState = uiState,
        onBack = { viewModel.saveNow(onSaved = onBack) },
        onSaveNow = { viewModel.saveNow() },
        onSwitchPage = { targetId -> viewModel.saveNow { onSwitchPage(targetId) } },
        onRecoverDraft = viewModel::recoverUnsavedDraft,
        onDiscardDraft = viewModel::discardUnsavedDraft,
        onUpdateTitle = viewModel::updateTitle,
        onUpdateTemplate = viewModel::updatePaperTemplate,
        onUpdateBackgroundColor = viewModel::updateBackgroundColor,
        onFocusBlock = viewModel::focusBlock,
        onUpdateRichText = viewModel::updateRichText,
        onSetTextStyle = viewModel::setFocusedTextBlockStyle,
        onSetAlignment = viewModel::setFocusedParagraphAlignment,
        onAdjustFontSize = viewModel::adjustFocusedFontSize,
        onToggleBold = viewModel::toggleBold,
        onToggleItalic = viewModel::toggleItalic,
        onToggleUnderline = viewModel::toggleUnderline,
        onToggleStrikethrough = viewModel::toggleStrikethrough,
        onApplyHighlight = viewModel::applyHighlight,
        onApplyTextColor = viewModel::applyTextColor,
        onSetHyperlink = viewModel::setFocusedHyperlink,
        onToggleChecklistItem = viewModel::toggleChecklistItem,
        onUpdateChecklistText = viewModel::updateChecklistItemText,
        onAddChecklistItem = viewModel::addChecklistItem,
        onRemoveChecklistItem = viewModel::removeChecklistItem,
        onUpdateTableHeader = viewModel::updateTableHeader,
        onUpdateTableCell = viewModel::updateTableCell,
        onAddTableRow = viewModel::addTableRow,
        onAddTableColumn = viewModel::addTableColumn,
        onUpdateEquation = viewModel::updateEquation,
        onUpdateGraph = viewModel::updateGraph,
        onInsertRichText = viewModel::insertRichTextBlock,
        onInsertTable = viewModel::insertTableBlock,
        onInsertEquation = viewModel::insertEquationBlock,
        onInsertHandwriting = viewModel::insertHandwritingBlock,
        onInsertGraph = viewModel::insertGraphBlock,
        onImportAttachmentUri = viewModel::importAttachmentFromUri,
        onUpdateAttachmentCaption = viewModel::updateAttachmentCaption,
        onSetInkMode = viewModel::setInkModeEnabled,
        onSelectCanvasTool = viewModel::selectCanvasTool,
        onSelectPenTool = viewModel::selectPenTool,
        onSelectInkColor = viewModel::setInkColor,
        onSelectStrokeWidth = viewModel::setStrokeWidthDp,
        onToggleStylusOnlyMode = viewModel::toggleStylusOnlyMode,
        onCommitInkStroke = viewModel::commitInkStroke,
        onEraseInkPath = viewModel::eraseInkAt,
        onCompleteLasso = viewModel::completeLassoSelection,
        onTransformSelectedInk = viewModel::transformSelectedInk,
        onCommitInkTransform = viewModel::commitInkTransform,
        onDuplicateSelectedInk = viewModel::duplicateSelectedInk,
        onDeleteSelectedInk = viewModel::deleteSelectedInk,
        onClearInkSelection = viewModel::clearInkSelection,
        onMoveBlockUp = viewModel::moveBlockUp,
        onMoveBlockDown = viewModel::moveBlockDown,
        onDeleteBlock = viewModel::deleteBlock,
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onToggleSearch = viewModel::toggleSearchVisible,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onJumpToMatch = viewModel::jumpToNextMatch,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageEditorScreen(
    uiState: PageEditorUiState,
    onBack: () -> Unit,
    onSaveNow: () -> Unit,
    onSwitchPage: (Long) -> Unit,
    onRecoverDraft: () -> Unit,
    onDiscardDraft: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateTemplate: (PaperTemplate) -> Unit,
    onUpdateBackgroundColor: (Long) -> Unit,
    onFocusBlock: (String, Int, Int) -> Unit,
    onUpdateRichText: (String, String, Int, Int) -> Unit,
    onSetTextStyle: (TextBlockStyle) -> Unit,
    onSetAlignment: (ParagraphAlignment) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onToggleStrikethrough: () -> Unit,
    onApplyHighlight: (Long?) -> Unit,
    onApplyTextColor: (Long?) -> Unit,
    onSetHyperlink: (String?) -> Unit,
    onToggleChecklistItem: (String, String) -> Unit,
    onUpdateChecklistText: (String, String, String) -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onRemoveChecklistItem: (String, String) -> Unit,
    onUpdateTableHeader: (String, Int, String) -> Unit,
    onUpdateTableCell: (String, Int, Int, String) -> Unit,
    onAddTableRow: (String) -> Unit,
    onAddTableColumn: (String) -> Unit,
    onUpdateEquation: (String, String, String) -> Unit,
    onUpdateGraph: (String, GraphBlockPayload) -> Unit,
    onInsertRichText: (TextBlockStyle) -> Unit,
    onInsertTable: () -> Unit,
    onInsertEquation: () -> Unit,
    onInsertHandwriting: () -> Unit,
    onInsertGraph: () -> Unit,
    onImportAttachmentUri: (String, Boolean) -> Unit,
    onUpdateAttachmentCaption: (String, String) -> Unit,
    onSetInkMode: (Boolean) -> Unit,
    onSelectCanvasTool: (CanvasToolMode) -> Unit,
    onSelectPenTool: (PenToolType) -> Unit,
    onSelectInkColor: (Long) -> Unit,
    onSelectStrokeWidth: (Float) -> Unit,
    onToggleStylusOnlyMode: () -> Unit,
    onCommitInkStroke: (String, InkStroke) -> Unit,
    onEraseInkPath: (String, List<InkPoint>, Float, Boolean) -> Unit,
    onCompleteLasso: (String, List<InkPoint>) -> Unit,
    onTransformSelectedInk: (String, Float, Float, Float, Float) -> Unit,
    onCommitInkTransform: () -> Unit,
    onDuplicateSelectedInk: (String) -> Unit,
    onDeleteSelectedInk: (String) -> Unit,
    onClearInkSelection: (String?) -> Unit,
    onMoveBlockUp: (String) -> Unit,
    onMoveBlockDown: (String) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onJumpToMatch: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scholarColors = LocalScholarColors.current
    var showPaperDialog by remember { mutableStateOf(false) }
    var showHyperlinkDialog by remember { mutableStateOf(false) }
    var showInsertMenu by remember { mutableStateOf(false) }
    var showHighlightMenu by remember { mutableStateOf(false) }
    var showTextColorMenu by remember { mutableStateOf(false) }
    var showStyleMenu by remember { mutableStateOf(false) }
    var pageZoomScale by remember(uiState.pageId) { mutableStateOf(1f) }
    var pagePanOffset by remember(uiState.pageId) { mutableStateOf(Offset.Zero) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onImportAttachmentUri(it.toString(), true) }
    }
    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onImportAttachmentUri(it.toString(), false) }
    }
    val context = LocalContext.current
    val markdownExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        uri?.let {
            val md = EditorSerialization.exportToMarkdown(uiState.title, uiState.blocks)
            runCatching {
                context.contentResolver.openOutputStream(it)?.use { out ->
                    out.write(md.toByteArray())
                }
            }
        }
    }

    val paperColor = Color(uiState.backgroundColorArgb)
    val paperIsDark = paperColor.luminance() < 0.35f
    val paperInk = if (paperIsDark) Color(0xFFECEFF4) else Color(0xFF151922)
    val paperMutedInk = if (paperIsDark) Color(0xFFA3AEBF) else Color(0xFF5D6675)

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
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Save and return"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = uiState.title.ifBlank { "Page ${uiState.pageNumber}" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val statusDetail = when (uiState.saveStatus) {
                            SaveStatus.SAVED -> if (uiState.lastSavedEpochMs > 0L) {
                                "Saved • ${Formatters.formatRelativeTime(uiState.lastSavedEpochMs)}"
                            } else "Saved"
                            SaveStatus.UNSAVED_CHANGES -> "Unsaved edits • Auto-saving"
                            SaveStatus.SAVING -> "Saving to Room..."
                            SaveStatus.RECOVERED_DRAFT -> "Draft recovered • Saving"
                        }
                        Text(
                            text = statusDetail,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.saveStatus == SaveStatus.UNSAVED_CHANGES) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                scholarColors.mutedInk
                            }
                        )
                    }
                },
                actions = {
                    FilterChip(
                        selected = uiState.inkModeEnabled,
                        onClick = { onSetInkMode(!uiState.inkModeEnabled) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Draw,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (uiState.inkModeEnabled) "Ink" else "Write",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    IconButton(onClick = onUndo, enabled = uiState.canUndo) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = onRedo, enabled = uiState.canRedo) {
                        Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = onToggleSearch) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search in page")
                    }
                    IconButton(onClick = { showPaperDialog = true }) {
                        Icon(Icons.Outlined.GridOn, contentDescription = "Paper template & tint")
                    }
                    IconButton(
                        onClick = {
                            val safeName = uiState.title.ifBlank { "page_${uiState.pageNumber}" }
                                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                            markdownExporter.launch("$safeName.md")
                        }
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Export Markdown")
                    }
                    IconButton(
                        onClick = onSaveNow,
                        enabled = uiState.saveStatus != SaveStatus.SAVED
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = "Save now")
                    }
                }
            )
        },
        bottomBar = {
            if (uiState.isLoaded && uiState.pageFound) {
                Surface(
                    color = scholarColors.paperElevated,
                    border = BorderStroke(1.dp, scholarColors.paperBorder),
                    shadowElevation = 4.dp
                ) {
                    if (uiState.inkModeEnabled) {
                        InkStylusToolbar(
                            activeMode = uiState.activeCanvasTool,
                            activePen = uiState.activePenTool,
                            activeColorArgb = uiState.activeInkColorArgb,
                            activeWidthDp = uiState.activeStrokeWidthDp,
                            stylusOnlyMode = uiState.stylusPreferences.stylusOnlyMode,
                            systemStylusConnected = uiState.systemStylusProfile.hasActiveStylusHardware,
                            zoomScale = pageZoomScale,
                            onSelectToolMode = onSelectCanvasTool,
                            onSelectPenTool = onSelectPenTool,
                            onSelectColor = onSelectInkColor,
                            onSelectWidth = onSelectStrokeWidth,
                            onToggleStylusOnly = onToggleStylusOnlyMode,
                            onResetZoom = {
                                pageZoomScale = 1f
                                pagePanOffset = Offset.Zero
                            }
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                Button(
                                    onClick = { showInsertMenu = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Insert", style = MaterialTheme.typography.labelLarge)
                                }
                                DropdownMenu(
                                    expanded = showInsertMenu,
                                    onDismissRequest = { showInsertMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Paragraph") },
                                        onClick = {
                                            showInsertMenu = false
                                            onInsertRichText(TextBlockStyle.BODY)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Heading (H1)") },
                                        onClick = {
                                            showInsertMenu = false
                                            onInsertRichText(TextBlockStyle.HEADING_1)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Bulleted List") },
                                        onClick = {
                                            showInsertMenu = false
                                            onInsertRichText(TextBlockStyle.BULLET_LIST)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Checklist") },
                                        onClick = {
                                            showInsertMenu = false
                                            onInsertRichText(TextBlockStyle.CHECKLIST)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Callout Text Box") },
                                        onClick = {
                                            showInsertMenu = false
                                            onInsertRichText(TextBlockStyle.TEXT_BOX)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Handwriting Canvas") },
                                        leadingIcon = { Icon(Icons.Outlined.Draw, null) },
                                        onClick = {
                                            showInsertMenu = false
                                            onInsertHandwriting()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Table") },
                                        leadingIcon = { Icon(Icons.Outlined.TableChart, null) },
                                        onClick = {
                                            showInsertMenu = false
                                            onInsertTable()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("LaTeX Equation") },
                                        leadingIcon = { Icon(Icons.Outlined.Functions, null) },
                                        onClick = {
                                            showInsertMenu = false
                                            onInsertEquation()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Scientific Graph") },
                                        leadingIcon = { Icon(Icons.Outlined.Insights, null) },
                                        onClick = {
                                            showInsertMenu = false
                                            onInsertGraph()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Image from Device") },
                                        leadingIcon = { Icon(Icons.Outlined.Image, null) },
                                        onClick = {
                                            showInsertMenu = false
                                            imagePicker.launch(arrayOf("image/*"))
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("PDF / File Attachment") },
                                        leadingIcon = { Icon(Icons.Outlined.AttachFile, null) },
                                        onClick = {
                                            showInsertMenu = false
                                            documentPicker.launch(arrayOf("application/pdf", "*/*"))
                                        }
                                    )
                                }
                            }

                            val focusedRich = uiState.focusedRichTextBlock
                            if (focusedRich != null) {
                                val selStart = uiState.selectionStart
                                val selEnd = uiState.selectionEnd
                                val effectiveEnd = if (selStart < selEnd) selEnd else focusedRich.payload.text.length
                                val effectiveStart = if (selStart < selEnd) selStart else 0

                                Box {
                                    OutlinedButton(
                                        onClick = { showStyleMenu = true },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = focusedRich.payload.style.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showStyleMenu,
                                        onDismissRequest = { showStyleMenu = false }
                                    ) {
                                        TextBlockStyle.entries.forEach { st ->
                                            DropdownMenuItem(
                                                text = { Text(st.label) },
                                                onClick = {
                                                    showStyleMenu = false
                                                    onSetTextStyle(st)
                                                }
                                            )
                                        }
                                    }
                                }

                                ToolbarToggleIcon(
                                    active = RichSpanOps.hasStyleInRange(focusedRich.payload.spans, effectiveStart, effectiveEnd) { it.bold },
                                    icon = Icons.Outlined.FormatBold,
                                    description = "Bold",
                                    onClick = onToggleBold
                                )
                                ToolbarToggleIcon(
                                    active = RichSpanOps.hasStyleInRange(focusedRich.payload.spans, effectiveStart, effectiveEnd) { it.italic },
                                    icon = Icons.Outlined.FormatItalic,
                                    description = "Italic",
                                    onClick = onToggleItalic
                                )
                                ToolbarToggleIcon(
                                    active = RichSpanOps.hasStyleInRange(focusedRich.payload.spans, effectiveStart, effectiveEnd) { it.underline },
                                    icon = Icons.Outlined.FormatUnderlined,
                                    description = "Underline",
                                    onClick = onToggleUnderline
                                )
                                ToolbarToggleIcon(
                                    active = RichSpanOps.hasStyleInRange(focusedRich.payload.spans, effectiveStart, effectiveEnd) { it.strikethrough },
                                    icon = Icons.Outlined.FormatStrikethrough,
                                    description = "Strikethrough",
                                    onClick = onToggleStrikethrough
                                )

                                Box {
                                    IconButton(onClick = { showHighlightMenu = true }) {
                                        Icon(Icons.Outlined.Highlight, contentDescription = "Highlight")
                                    }
                                    DropdownMenu(
                                        expanded = showHighlightMenu,
                                        onDismissRequest = { showHighlightMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("No Highlight") },
                                            onClick = {
                                                showHighlightMenu = false
                                                onApplyHighlight(null)
                                            }
                                        )
                                        RichTextHighlightPalette.presets.forEach { (name, argb) ->
                                            DropdownMenuItem(
                                                text = { Text(name) },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(argb))
                                                    )
                                                },
                                                onClick = {
                                                    showHighlightMenu = false
                                                    onApplyHighlight(argb)
                                                }
                                            )
                                        }
                                    }
                                }

                                Box {
                                    IconButton(onClick = { showTextColorMenu = true }) {
                                        Icon(Icons.Outlined.FormatColorText, contentDescription = "Text color")
                                    }
                                    DropdownMenu(
                                        expanded = showTextColorMenu,
                                        onDismissRequest = { showTextColorMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Theme Default") },
                                            onClick = {
                                                showTextColorMenu = false
                                                onApplyTextColor(null)
                                            }
                                        )
                                        RichTextColorPalette.presets.forEach { (name, argb) ->
                                            DropdownMenuItem(
                                                text = { Text(name) },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(argb))
                                                    )
                                                },
                                                onClick = {
                                                    showTextColorMenu = false
                                                    onApplyTextColor(argb)
                                                }
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        val next = when (focusedRich.payload.alignment) {
                                            ParagraphAlignment.START -> ParagraphAlignment.CENTER
                                            ParagraphAlignment.CENTER -> ParagraphAlignment.END
                                            ParagraphAlignment.END -> ParagraphAlignment.START
                                        }
                                        onSetAlignment(next)
                                    }
                                ) {
                                    val alignIcon = when (focusedRich.payload.alignment) {
                                        ParagraphAlignment.START -> Icons.AutoMirrored.Outlined.FormatAlignLeft
                                        ParagraphAlignment.CENTER -> Icons.Outlined.FormatAlignCenter
                                        ParagraphAlignment.END -> Icons.AutoMirrored.Outlined.FormatAlignRight
                                    }
                                    Icon(alignIcon, contentDescription = "Alignment")
                                }

                                TextButton(onClick = { onAdjustFontSize(-2f) }) {
                                    Text("A-", style = MaterialTheme.typography.labelMedium)
                                }
                                Icon(
                                    Icons.Outlined.FormatSize,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = scholarColors.mutedInk
                                )
                                Text(
                                    text = "${focusedRich.payload.fontSizeSp.toInt()}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                TextButton(onClick = { onAdjustFontSize(2f) }) {
                                    Text("A+", style = MaterialTheme.typography.labelMedium)
                                }

                                IconButton(onClick = { showHyperlinkDialog = true }) {
                                    Icon(Icons.Outlined.Link, contentDescription = "Add hyperlink")
                                }
                            }
                        }
                    }
                    }
                }
            }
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

        if (!uiState.pageFound) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyWorkspaceCard(
                    title = "Page not found",
                    message = "This page may have been deleted from the notebook.",
                    primaryActionLabel = "Back",
                    onPrimaryAction = onBack
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            uiState.recoverableDraft?.let { draft ->
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Recovered unsaved draft from ${Formatters.formatRelativeTime(draft.savedAtEpochMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            TextButton(onClick = onDiscardDraft) { Text("Discard") }
                            Button(onClick = onRecoverDraft) { Text("Recover") }
                        }
                    }
                }
            }

            if (uiState.searchVisible) {
                Surface(
                    color = scholarColors.paperElevated,
                    border = BorderStroke(1.dp, scholarColors.paperBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Search within this page...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (uiState.matchedBlockKeys.isEmpty()) {
                                "0"
                            } else {
                                "${uiState.activeMatchIndex + 1}/${uiState.matchedBlockKeys.size}"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                        IconButton(
                            onClick = { onJumpToMatch(-1) },
                            enabled = uiState.matchedBlockKeys.isNotEmpty()
                        ) {
                            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous match")
                        }
                        IconButton(
                            onClick = { onJumpToMatch(1) },
                            enabled = uiState.matchedBlockKeys.isNotEmpty()
                        ) {
                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Next match")
                        }
                        IconButton(onClick = onToggleSearch) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close search")
                        }
                    }
                }
            }

            if (uiState.siblingPages.size > 1) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.siblingPages, key = { it.id }) { sibling ->
                        FilterChip(
                            selected = sibling.id == uiState.pageId,
                            onClick = {
                                if (sibling.id != uiState.pageId) {
                                    onSwitchPage(sibling.id)
                                }
                            },
                            label = {
                                Text("P${sibling.pageNumber}: ${sibling.title}", maxLines = 1)
                            }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .graphicsLayer {
                            scaleX = pageZoomScale
                            scaleY = pageZoomScale
                            translationX = pagePanOffset.x
                            translationY = pagePanOffset.y
                        },
                    shape = RoundedCornerShape(18.dp),
                    color = paperColor,
                    border = BorderStroke(1.dp, scholarColors.paperBorder),
                    shadowElevation = 2.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PageSheetBackgroundCanvas(
                            template = uiState.paperTemplate,
                            isDarkPaper = paperIsDark,
                            modifier = Modifier.fillMaxSize()
                        )

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            userScrollEnabled = !uiState.inkModeEnabled,
                            contentPadding = PaddingValues(
                                start = if (uiState.paperTemplate == PaperTemplate.RULED) 48.dp else 20.dp,
                                end = 20.dp,
                                top = 20.dp,
                                bottom = 48.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Column {
                                    Text(
                                        text = "Page ${uiState.pageNumber} • ${uiState.pageSize.label} • ${uiState.paperTemplate.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = paperMutedInk
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    BasicTextField(
                                        value = uiState.title,
                                        onValueChange = onUpdateTitle,
                                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                                            color = paperInk,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth(),
                                        decorationBox = { innerTextField ->
                                            if (uiState.title.isEmpty()) {
                                                Text(
                                                    text = "Untitled Page",
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = paperMutedInk.copy(alpha = 0.55f)
                                                )
                                            }
                                            innerTextField()
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = paperMutedInk.copy(alpha = 0.25f))
                                }
                            }

                            val flowBlocks = uiState.visibleContentBlocks
                            val numberedCounters = computeNumberedListIndices(flowBlocks)

                            itemsIndexed(
                                items = flowBlocks,
                                key = { _, item -> item.stableKey }
                            ) { index, block ->
                                val isFocused = uiState.focusedBlockKey == block.stableKey
                                val isMatch = uiState.matchedBlockKeys.contains(block.stableKey)
                                val borderColor = when {
                                    isMatch -> MaterialTheme.colorScheme.tertiary
                                    isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else -> Color.Transparent
                                }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isFocused || isMatch) 1.5.dp else 0.dp,
                                            color = borderColor,
                                            shape = RoundedCornerShape(12.dp)
                                        ),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (
                                        block is EditorBlockItem.RichText &&
                                        block.payload.style == TextBlockStyle.TEXT_BOX
                                    ) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                    } else {
                                        Color.Transparent
                                    }
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        when (block) {
                                            is EditorBlockItem.RichText -> RichTextBlockView(
                                                block = block,
                                                listOrdinal = numberedCounters[index] ?: 1,
                                                paperInk = paperInk,
                                                paperMutedInk = paperMutedInk,
                                                searchQuery = if (uiState.searchVisible) uiState.searchQuery else "",
                                                onFocus = { s, e -> onFocusBlock(block.stableKey, s, e) },
                                                onValueChange = { text, s, e ->
                                                    onUpdateRichText(block.stableKey, text, s, e)
                                                },
                                                onToggleChecklist = { id -> onToggleChecklistItem(block.stableKey, id) },
                                                onUpdateChecklistText = { id, text ->
                                                    onUpdateChecklistText(block.stableKey, id, text)
                                                },
                                                onAddChecklistItem = { onAddChecklistItem(block.stableKey) },
                                                onRemoveChecklistItem = { id ->
                                                    onRemoveChecklistItem(block.stableKey, id)
                                                }
                                            )

                                            is EditorBlockItem.Table -> TableBlockView(
                                                block = block,
                                                paperInk = paperInk,
                                                paperMutedInk = paperMutedInk,
                                                onFocus = { onFocusBlock(block.stableKey, 0, 0) },
                                                onHeaderChange = { c, v -> onUpdateTableHeader(block.stableKey, c, v) },
                                                onCellChange = { r, c, v -> onUpdateTableCell(block.stableKey, r, c, v) },
                                                onAddRow = { onAddTableRow(block.stableKey) },
                                                onAddColumn = { onAddTableColumn(block.stableKey) }
                                            )

                                            is EditorBlockItem.Equation -> EquationBlockView(
                                                block = block,
                                                paperInk = paperInk,
                                                paperMutedInk = paperMutedInk,
                                                onFocus = { onFocusBlock(block.stableKey, 0, 0) },
                                                onChange = { latex, cap -> onUpdateEquation(block.stableKey, latex, cap) }
                                            )

                                            is EditorBlockItem.Graph -> GraphBlockView(
                                                block = block,
                                                paperInk = paperInk,
                                                paperMutedInk = paperMutedInk,
                                                onFocus = { onFocusBlock(block.stableKey, 0, 0) },
                                                onChange = { updated -> onUpdateGraph(block.stableKey, updated) }
                                            )

                                            is EditorBlockItem.Attachment -> AttachmentBlockView(
                                                block = block,
                                                paperInk = paperInk,
                                                paperMutedInk = paperMutedInk,
                                                onFocus = { onFocusBlock(block.stableKey, 0, 0) },
                                                onCaptionChange = { cap ->
                                                    onUpdateAttachmentCaption(block.stableKey, cap)
                                                }
                                            )

                                            is EditorBlockItem.Handwriting -> HandwritingBlockView(
                                                block = block,
                                                isDarkPaper = paperIsDark,
                                                paperMutedInk = paperMutedInk,
                                                activeMode = if (uiState.inkModeEnabled) CanvasToolMode.PAN_ZOOM else uiState.activeCanvasTool,
                                                activePen = uiState.activePenTool,
                                                activeColorArgb = uiState.activeInkColorArgb,
                                                activeWidthDp = uiState.activeStrokeWidthDp,
                                                eraserRadiusDp = uiState.eraserRadiusDp,
                                                stylusPreferences = uiState.stylusPreferences,
                                                systemStylusProfile = uiState.systemStylusProfile,
                                                selectedStrokeIds = uiState.selectedStrokeIdsByKey[block.stableKey].orEmpty(),
                                                captureTouchInput = !uiState.inkModeEnabled,
                                                onFocus = { onFocusBlock(block.stableKey, 0, 0) },
                                                onSelectToolMode = onSelectCanvasTool,
                                                onSelectPenTool = onSelectPenTool,
                                                onCommitStroke = { stroke -> onCommitInkStroke(block.stableKey, stroke) },
                                                onErasePath = { pts, r, whole -> onEraseInkPath(block.stableKey, pts, r, whole) },
                                                onCompleteLasso = { poly -> onCompleteLasso(block.stableKey, poly) },
                                                onTransformSelected = { dx, dy, s, a ->
                                                    onTransformSelectedInk(block.stableKey, dx, dy, s, a)
                                                },
                                                onCommitTransform = onCommitInkTransform,
                                                onDuplicateSelected = { onDuplicateSelectedInk(block.stableKey) },
                                                onDeleteSelected = { onDeleteSelectedInk(block.stableKey) },
                                                onClearSelection = { onClearInkSelection(block.stableKey) },
                                                onBarrelButtonUndo = onUndo
                                            )
                                        }

                                        if (isFocused) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                if (index > 0) {
                                                    IconButton(
                                                        onClick = { onMoveBlockUp(block.stableKey) },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Outlined.ArrowUpward,
                                                            contentDescription = "Move block up",
                                                            tint = paperMutedInk,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                if (index < flowBlocks.lastIndex) {
                                                    IconButton(
                                                        onClick = { onMoveBlockDown(block.stableKey) },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Outlined.ArrowDownward,
                                                            contentDescription = "Move block down",
                                                            tint = paperMutedInk,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                if (flowBlocks.size > 1) {
                                                    IconButton(
                                                        onClick = { onDeleteBlock(block.stableKey) },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Outlined.DeleteOutline,
                                                            contentDescription = "Remove block",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Full-page Goodnotes handwriting ink layer rendered right over the page sheet
                        val overlayKey = uiState.pageOverlayKey
                        HandwritingInkCanvas(
                            strokes = uiState.pageOverlayStrokes,
                            logicalWidthDp = uiState.pageSize.widthDp,
                            logicalHeightDp = uiState.pageSize.heightDp,
                            isDarkPaper = paperIsDark,
                            activeMode = uiState.activeCanvasTool,
                            activePen = uiState.activePenTool,
                            activeColorArgb = uiState.activeInkColorArgb,
                            activeWidthDp = uiState.activeStrokeWidthDp,
                            eraserRadiusDp = uiState.eraserRadiusDp,
                            stylusPreferences = uiState.stylusPreferences,
                            systemStylusProfile = uiState.systemStylusProfile,
                            selectedStrokeIds = uiState.selectedStrokeIdsByKey[overlayKey].orEmpty(),
                            captureTouchInput = uiState.inkModeEnabled,
                            onCommitStroke = { stroke -> onCommitInkStroke(overlayKey, stroke) },
                            onErasePath = { pts, r, whole -> onEraseInkPath(overlayKey, pts, r, whole) },
                            onCompleteLasso = { poly -> onCompleteLasso(overlayKey, poly) },
                            onTransformSelected = { dx, dy, s, a ->
                                onTransformSelectedInk(overlayKey, dx, dy, s, a)
                            },
                            onCommitTransform = onCommitInkTransform,
                            onDuplicateSelected = { onDuplicateSelectedInk(overlayKey) },
                            onDeleteSelected = { onDeleteSelectedInk(overlayKey) },
                            onClearSelection = { onClearInkSelection(overlayKey) },
                            onBarrelButtonUndo = onUndo,
                            onZoomPanChanged = { nextZoom, nextPan ->
                                pageZoomScale = nextZoom
                                pagePanOffset = nextPan
                            },
                            zoomScale = pageZoomScale,
                            panOffset = pagePanOffset,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    if (showPaperDialog) {
        PaperAppearanceDialog(
            currentTemplate = uiState.paperTemplate,
            currentTintArgb = uiState.backgroundColorArgb,
            onDismiss = { showPaperDialog = false },
            onSelectTemplate = onUpdateTemplate,
            onSelectTint = onUpdateBackgroundColor
        )
    }

    if (showHyperlinkDialog) {
        val currentUrl = uiState.focusedRichTextBlock?.payload?.hyperlinkUrl.orEmpty()
        HyperlinkInputDialog(
            initialUrl = currentUrl,
            onDismiss = { showHyperlinkDialog = false },
            onConfirm = { url ->
                onSetHyperlink(url)
                showHyperlinkDialog = false
            }
        )
    }
}

@Composable
private fun ToolbarToggleIcon(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else LocalScholarColors.current.inkPrimary,
            modifier = Modifier
                .padding(7.dp)
                .size(18.dp)
        )
    }
}

@Composable
private fun RichTextBlockView(
    block: EditorBlockItem.RichText,
    listOrdinal: Int,
    paperInk: Color,
    paperMutedInk: Color,
    searchQuery: String,
    onFocus: (Int, Int) -> Unit,
    onValueChange: (String, Int, Int) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onUpdateChecklistText: (String, String) -> Unit,
    onAddChecklistItem: () -> Unit,
    onRemoveChecklistItem: (String) -> Unit
) {
    val payload = block.payload
    val uriHandler = LocalUriHandler.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (payload.style == TextBlockStyle.CHECKLIST) {
            payload.checklistItems.forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = entry.checked,
                        onCheckedChange = { onToggleChecklist(entry.id) }
                    )
                    BasicTextField(
                        value = entry.text,
                        onValueChange = { onUpdateChecklistText(entry.id, it) },
                        textStyle = TextStyle(
                            color = if (entry.checked) paperMutedInk else paperInk,
                            fontSize = payload.fontSizeSp.sp,
                            textDecoration = if (entry.checked) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onFocus(0, 0) },
                        decorationBox = { inner ->
                            if (entry.text.isEmpty()) {
                                Text(
                                    text = "Checklist item...",
                                    color = paperMutedInk.copy(alpha = 0.5f),
                                    fontSize = payload.fontSizeSp.sp
                                )
                            }
                            inner()
                        }
                    )
                    if (payload.checklistItems.size > 1) {
                        IconButton(
                            onClick = { onRemoveChecklistItem(entry.id) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove item", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
            TextButton(onClick = onAddChecklistItem) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add item")
            }
        } else {
            var selection by remember(block.stableKey) {
                mutableStateOf(TextRange(payload.text.length))
            }
            val safeStart = selection.start.coerceIn(0, payload.text.length)
            val safeEnd = selection.end.coerceIn(0, payload.text.length)
            val annotated = remember(payload.text, payload.spans, searchQuery) {
                buildRichAnnotatedString(payload, searchQuery)
            }
            val tfv = TextFieldValue(
                annotatedString = annotated,
                selection = TextRange(safeStart, safeEnd)
            )
            val textAlign = when (payload.alignment) {
                ParagraphAlignment.START -> TextAlign.Start
                ParagraphAlignment.CENTER -> TextAlign.Center
                ParagraphAlignment.END -> TextAlign.End
            }
            val computedWeight = when (payload.style) {
                TextBlockStyle.HEADING_1, TextBlockStyle.HEADING_2 -> FontWeight.Bold
                TextBlockStyle.HEADING_3 -> FontWeight.SemiBold
                else -> FontWeight.Normal
            }
            val computedSize = (payload.fontSizeSp * payload.style.fontScale).sp

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                when (payload.style) {
                    TextBlockStyle.BULLET_LIST -> Text(
                        text = "•  ",
                        style = TextStyle(color = paperInk, fontSize = computedSize, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    TextBlockStyle.NUMBERED_LIST -> Text(
                        text = "$listOrdinal. ",
                        style = TextStyle(color = paperInk, fontSize = computedSize, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    else -> Unit
                }

                BasicTextField(
                    value = tfv,
                    onValueChange = { next ->
                        selection = next.selection
                        if (next.text != payload.text) {
                            onValueChange(next.text, next.selection.start, next.selection.end)
                        } else {
                            onFocus(next.selection.start, next.selection.end)
                        }
                    },
                    textStyle = TextStyle(
                        color = paperInk,
                        fontSize = computedSize,
                        fontWeight = computedWeight,
                        textAlign = textAlign,
                        lineHeight = (payload.fontSizeSp * payload.style.fontScale * 1.4f).sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 28.dp),
                    decorationBox = { inner ->
                        if (payload.text.isEmpty()) {
                            Text(
                                text = when (payload.style) {
                                    TextBlockStyle.HEADING_1 -> "Heading 1..."
                                    TextBlockStyle.HEADING_2 -> "Section heading..."
                                    TextBlockStyle.HEADING_3 -> "Subheading..."
                                    TextBlockStyle.TEXT_BOX -> "Callout / theorem box..."
                                    else -> "Start typing academic notes..."
                                },
                                fontSize = computedSize,
                                fontWeight = computedWeight,
                                color = paperMutedInk.copy(alpha = 0.5f)
                            )
                        }
                        inner()
                    }
                )
            }
        }

        payload.hyperlinkUrl?.takeIf { it.isNotBlank() }?.let { url ->
            AssistChip(
                onClick = { runCatching { uriHandler.openUri(url) } },
                label = { Text(url, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }
    }
}

@Composable
private fun TableBlockView(
    block: EditorBlockItem.Table,
    paperInk: Color,
    paperMutedInk: Color,
    onFocus: () -> Unit,
    onHeaderChange: (Int, String) -> Unit,
    onCellChange: (Int, Int, String) -> Unit,
    onAddRow: () -> Unit,
    onAddColumn: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onFocus() },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Data Table",
            style = MaterialTheme.typography.labelSmall,
            color = paperMutedInk
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .border(1.dp, paperMutedInk.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
        ) {
            Row(modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))) {
                block.payload.headers.forEachIndexed { colIndex, headerText ->
                    BasicTextField(
                        value = headerText,
                        onValueChange = { onHeaderChange(colIndex, it) },
                        textStyle = TextStyle(
                            color = paperInk,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        ),
                        modifier = Modifier
                            .width(120.dp)
                            .border(0.5.dp, paperMutedInk.copy(alpha = 0.25f))
                            .padding(8.dp)
                    )
                }
            }
            block.payload.rows.forEachIndexed { rowIndex, row ->
                Row {
                    row.forEachIndexed { colIndex, cellText ->
                        BasicTextField(
                            value = cellText,
                            onValueChange = { onCellChange(rowIndex, colIndex, it) },
                            textStyle = TextStyle(color = paperInk, fontSize = 13.sp),
                            modifier = Modifier
                                .width(120.dp)
                                .border(0.5.dp, paperMutedInk.copy(alpha = 0.2f))
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAddRow) { Text("+ Row") }
            OutlinedButton(onClick = onAddColumn) { Text("+ Column") }
        }
    }
}

@Composable
private fun EquationBlockView(
    block: EditorBlockItem.Equation,
    paperInk: Color,
    paperMutedInk: Color,
    onFocus: () -> Unit,
    onChange: (String, String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onFocus() },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Outlined.Functions,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Rendered LaTeX Equation",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    LatexEquationView(
                        latex = block.payload.latex,
                        inkColor = paperInk,
                        fontSizeSp = 19f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LatexAstParser.symbolKeyboard.take(12)) { sym ->
                    AssistChip(
                        onClick = { onChange("${block.payload.latex}${sym.latexInsert}", block.payload.caption) },
                        label = { Text(sym.display, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
            OutlinedTextField(
                value = block.payload.latex,
                onValueChange = { onChange(it, block.payload.caption) },
                label = { Text("LaTeX expression") },
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = paperInk),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = block.payload.caption,
                onValueChange = { onChange(block.payload.latex, it) },
                label = { Text("Label / note (optional)") },
                singleLine = true,
                textStyle = TextStyle(color = paperInk),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GraphBlockView(
    block: EditorBlockItem.Graph,
    paperInk: Color,
    paperMutedInk: Color,
    onFocus: () -> Unit,
    onChange: (GraphBlockPayload) -> Unit
) {
    val payload = block.payload
    var xDraft by remember(block.stableKey, payload.seriesX) {
        mutableStateOf(payload.seriesX.joinToString(", "))
    }
    var yDraft by remember(block.stableKey, payload.seriesY) {
        mutableStateOf(payload.seriesY.joinToString(", "))
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onFocus() },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScientificChartView(
                payload = payload,
                inkColor = paperInk,
                mutedColor = paperMutedInk
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GraphPlotType.entries) { kind ->
                    FilterChip(
                        selected = payload.plotType == kind,
                        onClick = { onChange(payload.copy(plotType = kind)) },
                        label = { Text(kind.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = payload.title,
                onValueChange = { onChange(payload.copy(title = it)) },
                label = { Text("Chart title") },
                singleLine = true,
                textStyle = TextStyle(color = paperInk),
                modifier = Modifier.fillMaxWidth()
            )
            if (payload.plotType == GraphPlotType.FUNCTION_CURVE) {
                OutlinedTextField(
                    value = payload.expression,
                    onValueChange = { onChange(payload.copy(expression = it)) },
                    label = { Text("Function f(x), e.g. sin(x) + 0.2*x^2") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = paperInk),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = yDraft,
                    onValueChange = { raw ->
                        yDraft = raw
                        runCatching { StatisticsEngine.parseNumericSeries(raw) }.getOrNull()?.let { parsed ->
                            if (parsed.isNotEmpty()) {
                                val nextX = if (payload.seriesX.size == parsed.size) payload.seriesX
                                else List(parsed.size) { (it + 1).toDouble() }
                                val nextLabels = List(parsed.size) { "C${it + 1}" }
                                onChange(
                                    payload.copy(
                                        seriesX = nextX,
                                        seriesY = parsed,
                                        categoryLabels = nextLabels
                                    )
                                )
                            }
                        }
                    },
                    label = { Text("Y values (comma separated)") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = paperInk),
                    modifier = Modifier.fillMaxWidth()
                )
                if (payload.plotType == GraphPlotType.SCATTER_REGRESSION) {
                    OutlinedTextField(
                        value = xDraft,
                        onValueChange = { raw ->
                            xDraft = raw
                            runCatching { StatisticsEngine.parseNumericSeries(raw) }.getOrNull()?.let { parsed ->
                                if (parsed.size == payload.seriesY.size) {
                                    onChange(payload.copy(seriesX = parsed))
                                }
                            }
                        },
                        label = { Text("X values (comma separated)") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = paperInk),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachmentBlockView(
    block: EditorBlockItem.Attachment,
    paperInk: Color,
    paperMutedInk: Color,
    onFocus: () -> Unit,
    onCaptionChange: (String) -> Unit
) {
    val context = LocalContext.current
    val file = remember(block.payload.relativePath) {
        if (block.payload.relativePath.isBlank()) null
        else File(context.filesDir, "scholarnote/${block.payload.relativePath}")
    }
    val bitmap = remember(file?.absolutePath, block.blockType) {
        if (block.blockType == ContentBlockType.IMAGE && file?.exists() == true) {
            runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
        } else {
            null
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onFocus() },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, paperMutedInk.copy(alpha = 0.35f)),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = block.payload.caption.ifBlank { block.payload.displayName },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = block.payload.displayName.ifBlank { "Offline Attachment" },
                            style = MaterialTheme.typography.titleSmall,
                            color = paperInk
                        )
                        Text(
                            text = "Stored offline in workspace attachments",
                            style = MaterialTheme.typography.labelSmall,
                            color = paperMutedInk
                        )
                    }
                }
            }
            OutlinedTextField(
                value = block.payload.caption,
                onValueChange = onCaptionChange,
                label = { Text("Caption (optional)") },
                singleLine = true,
                textStyle = TextStyle(color = paperInk),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PageSheetBackgroundCanvas(
    template: PaperTemplate,
    isDarkPaper: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isDarkPaper) Color(0xFF333B4B) else Color(0xFFDDE3EC)
    val marginAccent = Color(0xFFD97757).copy(alpha = 0.55f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val spacing = 36.dp.toPx()

        when (template) {
            PaperTemplate.BLANK -> Unit
            PaperTemplate.RULED -> {
                drawLine(marginAccent, Offset(38.dp.toPx(), 0f), Offset(38.dp.toPx(), h), strokeWidth = 1.4f)
                var y = spacing * 1.5f
                while (y < h) {
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += spacing
                }
            }
            PaperTemplate.DOTTED -> {
                val dotStep = 24.dp.toPx()
                var y = dotStep
                while (y < h) {
                    var x = dotStep
                    while (x < w) {
                        drawCircle(lineColor, radius = 1.6f, center = Offset(x, y))
                        x += dotStep
                    }
                    y += dotStep
                }
            }
            PaperTemplate.GRID, PaperTemplate.GRAPH_MATH -> {
                val step = if (template == PaperTemplate.GRAPH_MATH) 22.dp.toPx() else 28.dp.toPx()
                var x = step
                while (x < w) {
                    drawLine(lineColor.copy(alpha = 0.7f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(lineColor.copy(alpha = 0.7f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += step
                }
            }
            PaperTemplate.CORNELL -> {
                drawLine(marginAccent, Offset(w * 0.26f, 76.dp.toPx()), Offset(w * 0.26f, h * 0.84f), 1.4f)
                drawLine(marginAccent, Offset(0f, 76.dp.toPx()), Offset(w, 76.dp.toPx()), 1.4f)
                drawLine(marginAccent, Offset(0f, h * 0.84f), Offset(w, h * 0.84f), 1.4f)
                var y = 108.dp.toPx()
                while (y < h * 0.84f) {
                    drawLine(lineColor, Offset(w * 0.26f, y), Offset(w, y), 0.9f)
                    y += spacing
                }
            }
            PaperTemplate.MUSIC -> {
                var staffY = 72.dp.toPx()
                while (staffY < h - 80.dp.toPx()) {
                    for (line in 0..4) {
                        val y = staffY + line * 9.dp.toPx()
                        drawLine(lineColor, Offset(24.dp.toPx(), y), Offset(w - 24.dp.toPx(), y), 1f)
                    }
                    staffY += 86.dp.toPx()
                }
            }
            PaperTemplate.CUSTOM -> {
                drawRect(
                    color = marginAccent.copy(alpha = 0.28f),
                    topLeft = Offset(16.dp.toPx(), 16.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(w - 32.dp.toPx(), h - 32.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f)
                )
            }
        }
    }
}

@Composable
private fun InkStylusToolbar(
    activeMode: CanvasToolMode,
    activePen: PenToolType,
    activeColorArgb: Long,
    activeWidthDp: Float,
    stylusOnlyMode: Boolean,
    systemStylusConnected: Boolean,
    zoomScale: Float,
    onSelectToolMode: (CanvasToolMode) -> Unit,
    onSelectPenTool: (PenToolType) -> Unit,
    onSelectColor: (Long) -> Unit,
    onSelectWidth: (Float) -> Unit,
    onToggleStylusOnly: () -> Unit,
    onResetZoom: () -> Unit
) {
    val scholarColors = LocalScholarColors.current
    val palette = if (activePen == PenToolType.HIGHLIGHTER) {
        InkColorPalette.highlighterColors
    } else {
        InkColorPalette.penColors
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PenToolType.entries.forEach { pen ->
                val selected = activeMode == CanvasToolMode.PEN && activePen == pen
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPenTool(pen) },
                    leadingIcon = {
                        Icon(
                            imageVector = when (pen) {
                                PenToolType.BALLPOINT -> Icons.Outlined.Edit
                                PenToolType.FOUNTAIN -> Icons.Outlined.Draw
                                PenToolType.PENCIL -> Icons.Outlined.Brush
                                PenToolType.HIGHLIGHTER -> Icons.Outlined.Highlight
                                PenToolType.SHAPE_PEN -> Icons.Outlined.AutoFixHigh
                            },
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text(pen.displayName, style = MaterialTheme.typography.labelSmall) }
                )
            }
            FilterChip(
                selected = activeMode == CanvasToolMode.STROKE_ERASER,
                onClick = { onSelectToolMode(CanvasToolMode.STROKE_ERASER) },
                leadingIcon = { Icon(Icons.Outlined.AutoFixNormal, null, Modifier.size(15.dp)) },
                label = { Text("Stroke Erase", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = activeMode == CanvasToolMode.AREA_ERASER,
                onClick = { onSelectToolMode(CanvasToolMode.AREA_ERASER) },
                leadingIcon = { Icon(Icons.Outlined.AutoFixNormal, null, Modifier.size(15.dp)) },
                label = { Text("Area Erase", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = activeMode == CanvasToolMode.LASSO_SELECT,
                onClick = { onSelectToolMode(CanvasToolMode.LASSO_SELECT) },
                leadingIcon = { Icon(Icons.Outlined.Gesture, null, Modifier.size(15.dp)) },
                label = { Text("Lasso", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = activeMode == CanvasToolMode.PAN_ZOOM,
                onClick = { onSelectToolMode(CanvasToolMode.PAN_ZOOM) },
                leadingIcon = { Icon(Icons.Outlined.PanTool, null, Modifier.size(15.dp)) },
                label = { Text("Pan", style = MaterialTheme.typography.labelSmall) }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            palette.forEach { (name, argb) ->
                val selected = activeColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else scholarColors.paperBorder,
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(argb) }
                )
            }

            Spacer(modifier = Modifier.width(6.dp))
            val widthStops = if (activePen == PenToolType.HIGHLIGHTER) {
                listOf("S" to 12f, "M" to 18f, "L" to 26f)
            } else {
                listOf("Fine" to 1.6f, "Med" to 2.8f, "Bold" to 5.2f)
            }
            widthStops.forEach { (label, widthDp) ->
                val selected = kotlin.math.abs(activeWidthDp - widthDp) < 0.7f
                AssistChip(
                    onClick = { onSelectWidth(widthDp) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }

            FilterChip(
                selected = stylusOnlyMode,
                onClick = onToggleStylusOnly,
                leadingIcon = { Icon(Icons.Outlined.TouchApp, null, Modifier.size(15.dp)) },
                label = {
                    Text(
                        text = if (systemStylusConnected) "Stylus Only" else "Finger Pan",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            )

            if (zoomScale > 1.02f) {
                AssistChip(
                    onClick = onResetZoom,
                    label = { Text("${(zoomScale * 100).toInt()}% Reset", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun HandwritingBlockView(
    block: EditorBlockItem.Handwriting,
    isDarkPaper: Boolean,
    paperMutedInk: Color,
    activeMode: CanvasToolMode,
    activePen: PenToolType,
    activeColorArgb: Long,
    activeWidthDp: Float,
    eraserRadiusDp: Float,
    stylusPreferences: StylusPreferences,
    systemStylusProfile: SystemStylusProfile,
    selectedStrokeIds: Set<String>,
    captureTouchInput: Boolean,
    onFocus: () -> Unit,
    onSelectToolMode: (CanvasToolMode) -> Unit,
    onSelectPenTool: (PenToolType) -> Unit,
    onCommitStroke: (InkStroke) -> Unit,
    onErasePath: (List<InkPoint>, Float, Boolean) -> Unit,
    onCompleteLasso: (List<InkPoint>) -> Unit,
    onTransformSelected: (Float, Float, Float, Float) -> Unit,
    onCommitTransform: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onClearSelection: () -> Unit,
    onBarrelButtonUndo: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onFocus() },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, paperMutedInk.copy(alpha = 0.35f)),
        color = Color.Transparent
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Handwriting Canvas • ${block.payload.strokes.size} strokes",
                    style = MaterialTheme.typography.labelSmall,
                    color = paperMutedInk
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            onFocus()
                            onSelectPenTool(activePen)
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(activePen.displayName, style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = {
                            onFocus()
                            onSelectToolMode(
                                if (activeMode == CanvasToolMode.STROKE_ERASER) CanvasToolMode.PEN
                                else CanvasToolMode.STROKE_ERASER
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (activeMode == CanvasToolMode.STROKE_ERASER) "Erasing" else "Erase",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    TextButton(
                        onClick = {
                            onFocus()
                            onSelectToolMode(
                                if (activeMode == CanvasToolMode.LASSO_SELECT) CanvasToolMode.PEN
                                else CanvasToolMode.LASSO_SELECT
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (activeMode == CanvasToolMode.LASSO_SELECT) "Lasso On" else "Lasso",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            HorizontalDivider(color = paperMutedInk.copy(alpha = 0.2f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(block.payload.canvasHeightDp.coerceIn(200f, 420f).dp)
            ) {
                HandwritingInkCanvas(
                    strokes = block.payload.strokes,
                    logicalWidthDp = block.payload.canvasWidthDp,
                    logicalHeightDp = block.payload.canvasHeightDp,
                    isDarkPaper = isDarkPaper,
                    activeMode = activeMode,
                    activePen = activePen,
                    activeColorArgb = activeColorArgb,
                    activeWidthDp = activeWidthDp,
                    eraserRadiusDp = eraserRadiusDp,
                    stylusPreferences = stylusPreferences,
                    systemStylusProfile = systemStylusProfile,
                    selectedStrokeIds = selectedStrokeIds,
                    captureTouchInput = captureTouchInput,
                    onCommitStroke = onCommitStroke,
                    onErasePath = onErasePath,
                    onCompleteLasso = onCompleteLasso,
                    onTransformSelected = onTransformSelected,
                    onCommitTransform = onCommitTransform,
                    onDuplicateSelected = onDuplicateSelected,
                    onDeleteSelected = onDeleteSelected,
                    onClearSelection = onClearSelection,
                    onBarrelButtonUndo = onBarrelButtonUndo,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun PaperAppearanceDialog(
    currentTemplate: PaperTemplate,
    currentTintArgb: Long,
    onDismiss: () -> Unit,
    onSelectTemplate: (PaperTemplate) -> Unit,
    onSelectTint: (Long) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paper Template & Tint", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Template", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaperTemplate.entries) { candidate ->
                        val selected = currentTemplate == candidate
                        Surface(
                            modifier = Modifier
                                .width(84.dp)
                                .clickable { onSelectTemplate(candidate) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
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
                                        .height(54.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(candidate.displayName, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
                Text("Paper Tint", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PageTintPalette.presets) { (label, argb) ->
                        val selected = currentTintArgb == argb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { onSelectTint(argb) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun HyperlinkInputDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Block Hyperlink", fontWeight = FontWeight.SemiBold) },
        text = {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("URL (leave blank to clear)") },
                placeholder = { Text("https://arxiv.org/...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(url.trim().ifBlank { null }) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun buildRichAnnotatedString(
    payload: RichTextBlockPayload,
    searchQuery: String
): AnnotatedString = buildAnnotatedString {
    append(payload.text)
    val len = payload.text.length
    payload.spans.forEach { span ->
        val s = span.start.coerceIn(0, len)
        val e = span.end.coerceIn(0, len)
        if (s < e) {
            val decorations = buildList {
                if (span.underline) add(TextDecoration.Underline)
                if (span.strikethrough) add(TextDecoration.LineThrough)
            }
            val combinedDecoration = when {
                decorations.isEmpty() -> null
                decorations.size == 1 -> decorations.first()
                else -> TextDecoration.combine(decorations)
            }
            addStyle(
                style = SpanStyle(
                    fontWeight = if (span.bold) FontWeight.Bold else null,
                    fontStyle = if (span.italic) FontStyle.Italic else null,
                    textDecoration = combinedDecoration,
                    background = span.highlightArgb?.let { Color(it) } ?: Color.Unspecified,
                    color = span.textColorArgb?.let { Color(it) } ?: Color.Unspecified
                ),
                start = s,
                end = e
            )
        }
    }
    val q = searchQuery.trim()
    if (q.isNotEmpty()) {
        var idx = payload.text.indexOf(q, ignoreCase = true)
        while (idx >= 0) {
            addStyle(
                style = SpanStyle(
                    background = Color(0x99F59E0B),
                    color = Color.Black
                ),
                start = idx,
                end = (idx + q.length).coerceAtMost(len)
            )
            idx = payload.text.indexOf(q, startIndex = idx + q.length, ignoreCase = true)
        }
    }
}

private fun computeNumberedListIndices(blocks: List<EditorBlockItem>): Map<Int, Int> {
    val map = mutableMapOf<Int, Int>()
    var counter = 0
    blocks.forEachIndexed { index, item ->
        if (item is EditorBlockItem.RichText && item.payload.style == TextBlockStyle.NUMBERED_LIST) {
            counter += 1
            map[index] = counter
        } else {
            counter = 0
        }
    }
    return map
}
