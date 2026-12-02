package com.scholarnote.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.repository.ScholarRepository
import com.scholarnote.core.data.stylus.StylusSettingsGateway
import com.scholarnote.core.model.AttachmentBlockPayload
import com.scholarnote.core.model.CanvasToolMode
import com.scholarnote.core.model.ContentBlockType
import com.scholarnote.core.model.EquationBlockPayload
import com.scholarnote.core.model.GraphBlockPayload
import com.scholarnote.core.model.HandwritingBlockPayload
import com.scholarnote.core.model.InkColorPalette
import com.scholarnote.core.model.InkGeometryOps
import com.scholarnote.core.model.InkPoint
import com.scholarnote.core.model.InkStroke
import com.scholarnote.core.model.PageDraftSnapshot
import com.scholarnote.core.model.PageSizePreset
import com.scholarnote.core.model.PaperTemplate
import com.scholarnote.core.model.ParagraphAlignment
import com.scholarnote.core.model.PenToolType
import com.scholarnote.core.model.RichSpanOps
import com.scholarnote.core.model.RichTextBlockPayload
import com.scholarnote.core.model.SaveStatus
import com.scholarnote.core.model.ScholarPage
import com.scholarnote.core.model.StylusPreferences
import com.scholarnote.core.model.SystemStylusProfile
import com.scholarnote.core.model.TableBlockPayload
import com.scholarnote.core.model.TextBlockStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PageEditorUiState(
    val isLoaded: Boolean = false,
    val pageFound: Boolean = true,
    val pageId: Long = -1L,
    val notebookId: Long = -1L,
    val pageNumber: Int = 1,
    val pageSize: PageSizePreset = PageSizePreset.A4,
    val siblingPages: List<ScholarPage> = emptyList(),
    val title: String = "",
    val paperTemplate: PaperTemplate = PaperTemplate.DOTTED,
    val backgroundColorArgb: Long = 0xFFFFFFFF,
    val blocks: List<EditorBlockItem> = emptyList(),
    val focusedBlockKey: String? = null,
    val selectionStart: Int = 0,
    val selectionEnd: Int = 0,
    val saveStatus: SaveStatus = SaveStatus.SAVED,
    val lastSavedEpochMs: Long = 0L,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val searchVisible: Boolean = false,
    val searchQuery: String = "",
    val matchedBlockKeys: List<String> = emptyList(),
    val activeMatchIndex: Int = 0,
    val recoverableDraft: PageDraftSnapshot? = null,
    val inkModeEnabled: Boolean = false,
    val activeCanvasTool: CanvasToolMode = CanvasToolMode.PEN,
    val activePenTool: PenToolType = PenToolType.FOUNTAIN,
    val activeInkColorArgb: Long = InkColorPalette.penColors.first().second,
    val activeStrokeWidthDp: Float = PenToolType.FOUNTAIN.defaultWidthDp,
    val eraserRadiusDp: Float = 16f,
    val stylusPreferences: StylusPreferences = StylusPreferences(),
    val systemStylusProfile: SystemStylusProfile = SystemStylusProfile(),
    val selectedStrokeIdsByKey: Map<String, Set<String>> = emptyMap()
) {
    val focusedRichTextBlock: EditorBlockItem.RichText?
        get() = blocks.firstOrNull { it.stableKey == focusedBlockKey } as? EditorBlockItem.RichText

    val pageOverlayKey: String
        get() = "${PAGE_INK_OVERLAY_KEY}_$pageId"

    val pageOverlayStrokes: List<InkStroke>
        get() = (blocks.firstOrNull {
            it is EditorBlockItem.Handwriting &&
                (it.payload.isPageOverlay || it.stableKey == pageOverlayKey)
        } as? EditorBlockItem.Handwriting)?.payload?.strokes ?: emptyList()

    val visibleContentBlocks: List<EditorBlockItem>
        get() = blocks.filterNot {
            it is EditorBlockItem.Handwriting &&
                (it.payload.isPageOverlay || it.stableKey == pageOverlayKey)
        }
}

@OptIn(FlowPreview::class)
@HiltViewModel
class PageEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val scholarRepository: ScholarRepository,
    private val preferencesRepository: PreferencesRepository,
    private val stylusSettingsGateway: StylusSettingsGateway
) : ViewModel() {

    private val pageId: Long = savedStateHandle.get<Long>("pageId")
        ?: savedStateHandle.get<String>("pageId")?.toLongOrNull()
        ?: -1L

    private val historyStack = EditorHistoryStack()
    private val autoSaveSignal = MutableStateFlow(0L)
    private var lastTextCheckpointTimeMs = 0L
    private var preTransformSnapshot: EditorDocumentSnapshot? = null
    private var stylusDefaultsApplied = false

    private val _uiState = MutableStateFlow(PageEditorUiState(pageId = pageId))
    val uiState: StateFlow<PageEditorUiState> = _uiState.asStateFlow()

    init {
        loadInitialPage()
        observeAutoSaveDebounce()
        observeStylusSettings()
    }

    private fun observeStylusSettings() {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { state ->
                    if (!stylusDefaultsApplied) {
                        stylusDefaultsApplied = true
                        state.copy(
                            stylusPreferences = prefs.stylus,
                            activePenTool = prefs.stylus.defaultPenTool,
                            activeInkColorArgb = prefs.stylus.defaultInkColorArgb,
                            activeStrokeWidthDp = prefs.stylus.defaultStrokeWidthDp
                        )
                    } else {
                        state.copy(stylusPreferences = prefs.stylus)
                    }
                }
            }
        }
        viewModelScope.launch {
            stylusSettingsGateway.observeProfile().collect { profile ->
                _uiState.update { it.copy(systemStylusProfile = profile) }
            }
        }
    }

    private fun loadInitialPage() {
        viewModelScope.launch {
            if (pageId <= 0L) {
                _uiState.update { it.copy(isLoaded = true, pageFound = false) }
                return@launch
            }
            val page = scholarRepository.observePage(pageId).first()
            if (page == null) {
                _uiState.update { it.copy(isLoaded = true, pageFound = false) }
                return@launch
            }
            scholarRepository.markPageOpened(pageId)
            val storedBlocks = scholarRepository.observeContentBlocks(pageId).first()
                .map { EditorSerialization.fromContentBlock(it) }
            val initialBlocks = if (storedBlocks.isNotEmpty()) {
                storedBlocks
            } else {
                listOf(
                    EditorBlockItem.RichText(
                        stableKey = UUID.randomUUID().toString(),
                        payload = RichTextBlockPayload(text = "", style = TextBlockStyle.BODY)
                    )
                )
            }
            val draft = scholarRepository.readPageDraft(pageId)
                ?.takeIf { it.savedAtEpochMs > page.updatedAt }

            _uiState.update {
                it.copy(
                    isLoaded = true,
                    pageFound = true,
                    pageId = page.id,
                    notebookId = page.notebookId,
                    pageNumber = page.pageNumber,
                    pageSize = PageSizePreset.matchingOrA4(page.widthDp, page.heightDp),
                    title = page.title,
                    paperTemplate = page.paperTemplate,
                    backgroundColorArgb = page.backgroundColorArgb,
                    blocks = initialBlocks,
                    focusedBlockKey = initialBlocks.firstOrNull()?.stableKey,
                    lastSavedEpochMs = page.updatedAt,
                    recoverableDraft = draft,
                    saveStatus = SaveStatus.SAVED
                )
            }

            scholarRepository.observePages(page.notebookId).collect { siblings ->
                _uiState.update { it.copy(siblingPages = siblings) }
            }
        }
    }

    private fun observeAutoSaveDebounce() {
        viewModelScope.launch {
            autoSaveSignal
                .debounce(700L)
                .collectLatest { seq ->
                    if (seq <= 0L) return@collectLatest
                    flushSaveToDatabase()
                }
        }
    }

    fun recoverUnsavedDraft() {
        val draft = _uiState.value.recoverableDraft ?: return
        mutateDocument(recordHistory = true) { current ->
            val restoredBlocks = draft.blocks.map { EditorSerialization.fromDraft(it) }
            current.copy(
                title = draft.title,
                paperTemplate = PaperTemplate.fromNameOrDefault(draft.paperTemplateName),
                backgroundColorArgb = draft.backgroundColorArgb,
                blocks = restoredBlocks
            )
        }
        _uiState.update {
            it.copy(
                recoverableDraft = null,
                saveStatus = SaveStatus.RECOVERED_DRAFT
            )
        }
    }

    fun discardUnsavedDraft() {
        viewModelScope.launch {
            scholarRepository.clearPageDraft(pageId)
            _uiState.update { it.copy(recoverableDraft = null) }
        }
    }

    fun updateTitle(newTitle: String) {
        mutateDocument(recordHistory = true, coalesceTextMs = 600L) { snap ->
            snap.copy(title = newTitle)
        }
    }

    fun updatePaperTemplate(template: PaperTemplate) {
        mutateDocument(recordHistory = true) { snap ->
            snap.copy(paperTemplate = template)
        }
    }

    fun updateBackgroundColor(colorArgb: Long) {
        mutateDocument(recordHistory = true) { snap ->
            snap.copy(backgroundColorArgb = colorArgb)
        }
    }

    fun focusBlock(stableKey: String, selectionStart: Int = 0, selectionEnd: Int = 0) {
        _uiState.update {
            it.copy(
                focusedBlockKey = stableKey,
                selectionStart = selectionStart,
                selectionEnd = selectionEnd
            )
        }
    }

    fun updateSelection(start: Int, end: Int) {
        _uiState.update {
            it.copy(
                selectionStart = minOf(start, end),
                selectionEnd = maxOf(start, end)
            )
        }
    }

    fun updateRichText(
        stableKey: String,
        newText: String,
        selectionStart: Int,
        selectionEnd: Int
    ) {
        mutateDocument(recordHistory = true, coalesceTextMs = 650L) { snap ->
            snap.copy(
                blocks = snap.blocks.map { item ->
                    if (item is EditorBlockItem.RichText && item.stableKey == stableKey) {
                        val normalizedSpans = RichSpanOps.normalize(item.payload.spans, newText.length)
                        item.copy(
                            payload = item.payload.copy(
                                text = newText,
                                spans = normalizedSpans
                            )
                        )
                    } else {
                        item
                    }
                }
            )
        }
        _uiState.update {
            it.copy(
                focusedBlockKey = stableKey,
                selectionStart = minOf(selectionStart, selectionEnd),
                selectionEnd = maxOf(selectionStart, selectionEnd)
            )
        }
    }

    fun setFocusedTextBlockStyle(style: TextBlockStyle) {
        val targetKey = _uiState.value.focusedBlockKey ?: return
        mutateFocusedRichText { payload ->
            if (style == TextBlockStyle.CHECKLIST && payload.checklistItems.isEmpty()) {
                val seeded = payload.text.lines()
                    .filter { it.isNotBlank() }
                    .map { EditorSerialization.newChecklistEntry(it) }
                    .ifEmpty { listOf(EditorSerialization.newChecklistEntry("")) }
                payload.copy(style = style, checklistItems = seeded)
            } else if (style != TextBlockStyle.CHECKLIST && payload.style == TextBlockStyle.CHECKLIST && payload.text.isBlank()) {
                payload.copy(
                    style = style,
                    text = payload.checklistItems.joinToString("\n") { it.text }
                )
            } else {
                payload.copy(style = style)
            }
        }
    }

    fun setFocusedParagraphAlignment(alignment: ParagraphAlignment) {
        mutateFocusedRichText { it.copy(alignment = alignment) }
    }

    fun adjustFocusedFontSize(deltaSp: Float) {
        mutateFocusedRichText { payload ->
            payload.copy(fontSizeSp = (payload.fontSizeSp + deltaSp).coerceIn(12f, 28f))
        }
    }

    fun toggleBold() = applySpanFormatting({ span, active -> span.copy(bold = !active) }, { it.bold })

    fun toggleItalic() = applySpanFormatting({ span, active -> span.copy(italic = !active) }, { it.italic })

    fun toggleUnderline() = applySpanFormatting({ span, active -> span.copy(underline = !active) }, { it.underline })

    fun toggleStrikethrough() = applySpanFormatting({ span, active -> span.copy(strikethrough = !active) }, { it.strikethrough })

    fun applyHighlight(colorArgb: Long?) {
        val targetKey = _uiState.value.focusedBlockKey ?: return
        val block = _uiState.value.focusedRichTextBlock ?: return
        val (s, e) = effectiveRange(block.payload.text.length)
        mutateFocusedRichText { payload ->
            payload.copy(
                spans = RichSpanOps.toggleStyleInRange(
                    spans = payload.spans,
                    textLength = payload.text.length,
                    rangeStart = s,
                    rangeEnd = e
                ) { span ->
                    span.copy(highlightArgb = colorArgb)
                }
            )
        }
        focusBlock(targetKey, s, e)
    }

    fun applyTextColor(colorArgb: Long?) {
        val targetKey = _uiState.value.focusedBlockKey ?: return
        val block = _uiState.value.focusedRichTextBlock ?: return
        val (s, e) = effectiveRange(block.payload.text.length)
        mutateFocusedRichText { payload ->
            payload.copy(
                spans = RichSpanOps.toggleStyleInRange(
                    spans = payload.spans,
                    textLength = payload.text.length,
                    rangeStart = s,
                    rangeEnd = e
                ) { span ->
                    span.copy(textColorArgb = colorArgb)
                }
            )
        }
        focusBlock(targetKey, s, e)
    }

    fun setFocusedHyperlink(url: String?) {
        val clean = url?.trim()?.takeIf { it.isNotEmpty() }
        mutateFocusedRichText { it.copy(hyperlinkUrl = clean) }
    }

    fun toggleChecklistItem(stableKey: String, entryId: String) {
        mutateDocument(recordHistory = true) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.RichText && block.stableKey == stableKey) {
                        block.copy(
                            payload = block.payload.copy(
                                checklistItems = block.payload.checklistItems.map { entry ->
                                    if (entry.id == entryId) entry.copy(checked = !entry.checked) else entry
                                }
                            )
                        )
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun updateChecklistItemText(stableKey: String, entryId: String, text: String) {
        mutateDocument(recordHistory = true, coalesceTextMs = 600L) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.RichText && block.stableKey == stableKey) {
                        block.copy(
                            payload = block.payload.copy(
                                checklistItems = block.payload.checklistItems.map { entry ->
                                    if (entry.id == entryId) entry.copy(text = text) else entry
                                }
                            )
                        )
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun addChecklistItem(stableKey: String) {
        mutateDocument(recordHistory = true) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.RichText && block.stableKey == stableKey) {
                        block.copy(
                            payload = block.payload.copy(
                                checklistItems = block.payload.checklistItems +
                                    EditorSerialization.newChecklistEntry("")
                            )
                        )
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun removeChecklistItem(stableKey: String, entryId: String) {
        mutateDocument(recordHistory = true) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.RichText && block.stableKey == stableKey) {
                        block.copy(
                            payload = block.payload.copy(
                                checklistItems = block.payload.checklistItems.filterNot { it.id == entryId }
                            )
                        )
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun updateTableCell(stableKey: String, rowIndex: Int, colIndex: Int, value: String) {
        mutateDocument(recordHistory = true, coalesceTextMs = 500L) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.Table && block.stableKey == stableKey) {
                        val updatedRows = block.payload.rows.mapIndexed { r, row ->
                            if (r == rowIndex) {
                                row.mapIndexed { c, cell -> if (c == colIndex) value else cell }
                            } else {
                                row
                            }
                        }
                        block.copy(payload = block.payload.copy(rows = updatedRows))
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun updateTableHeader(stableKey: String, colIndex: Int, value: String) {
        mutateDocument(recordHistory = true, coalesceTextMs = 500L) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.Table && block.stableKey == stableKey) {
                        val updatedHeaders = block.payload.headers.mapIndexed { c, h ->
                            if (c == colIndex) value else h
                        }
                        block.copy(payload = block.payload.copy(headers = updatedHeaders))
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun addTableRow(stableKey: String) {
        mutateDocument(recordHistory = true) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.Table && block.stableKey == stableKey) {
                        val emptyRow = List(block.payload.headers.size) { "" }
                        block.copy(
                            payload = block.payload.copy(rows = block.payload.rows + listOf(emptyRow))
                        )
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun addTableColumn(stableKey: String) {
        mutateDocument(recordHistory = true) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.Table && block.stableKey == stableKey) {
                        val nextCol = block.payload.headers.size + 1
                        block.copy(
                            payload = block.payload.copy(
                                headers = block.payload.headers + "Col $nextCol",
                                rows = block.payload.rows.map { it + "" }
                            )
                        )
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun updateEquation(stableKey: String, latex: String, caption: String) {
        mutateDocument(recordHistory = true, coalesceTextMs = 600L) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.Equation && block.stableKey == stableKey) {
                        block.copy(payload = EquationBlockPayload(latex = latex, caption = caption))
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun updateGraph(stableKey: String, payload: GraphBlockPayload) {
        mutateDocument(recordHistory = true, coalesceTextMs = 500L) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.Graph && block.stableKey == stableKey) {
                        block.copy(payload = payload)
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun insertRichTextBlock(style: TextBlockStyle = TextBlockStyle.BODY) {
        val newKey = UUID.randomUUID().toString()
        val initialPayload = if (style == TextBlockStyle.CHECKLIST) {
            RichTextBlockPayload(
                style = style,
                checklistItems = listOf(EditorSerialization.newChecklistEntry(""))
            )
        } else {
            RichTextBlockPayload(style = style)
        }
        insertBlockAfterFocused(EditorBlockItem.RichText(stableKey = newKey, payload = initialPayload))
    }

    fun insertTableBlock() {
        val newKey = UUID.randomUUID().toString()
        insertBlockAfterFocused(
            EditorBlockItem.Table(
                stableKey = newKey,
                payload = TableBlockPayload(
                    headers = listOf("Variable", "Observation", "Notes"),
                    rows = listOf(listOf("", "", ""), listOf("", "", ""))
                )
            )
        )
    }

    fun insertEquationBlock() {
        val newKey = UUID.randomUUID().toString()
        insertBlockAfterFocused(
            EditorBlockItem.Equation(
                stableKey = newKey,
                payload = EquationBlockPayload(
                    latex = "\\bar{x} = \\frac{1}{n}\\sum_{i=1}^{n} x_i",
                    caption = "Sample Mean"
                )
            )
        )
    }

    fun insertHandwritingBlock() {
        val newKey = UUID.randomUUID().toString()
        val pageSize = _uiState.value.pageSize
        insertBlockAfterFocused(
            EditorBlockItem.Handwriting(
                stableKey = newKey,
                blockType = ContentBlockType.HANDWRITING,
                payload = HandwritingBlockPayload(
                    canvasWidthDp = pageSize.widthDp,
                    canvasHeightDp = 320f,
                    isPageOverlay = false,
                    strokes = emptyList()
                )
            )
        )
    }

    fun insertGraphBlock() {
        val newKey = UUID.randomUUID().toString()
        insertBlockAfterFocused(
            EditorBlockItem.Graph(
                stableKey = newKey,
                payload = GraphBlockPayload()
            )
        )
    }

    fun setInkModeEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(
                inkModeEnabled = enabled,
                selectedStrokeIdsByKey = if (enabled) it.selectedStrokeIdsByKey else emptyMap()
            )
        }
    }

    fun selectCanvasTool(mode: CanvasToolMode) {
        _uiState.update {
            it.copy(
                activeCanvasTool = mode,
                selectedStrokeIdsByKey = if (mode == CanvasToolMode.LASSO_SELECT) {
                    it.selectedStrokeIdsByKey
                } else {
                    emptyMap()
                }
            )
        }
    }

    fun selectPenTool(tool: PenToolType) {
        _uiState.update { state ->
            val updatedColor = if (tool == PenToolType.HIGHLIGHTER &&
                InkColorPalette.penColors.any { it.second == state.activeInkColorArgb }
            ) {
                InkColorPalette.highlighterColors.first().second
            } else if (tool != PenToolType.HIGHLIGHTER &&
                InkColorPalette.highlighterColors.any { it.second == state.activeInkColorArgb }
            ) {
                InkColorPalette.penColors.first().second
            } else {
                state.activeInkColorArgb
            }
            state.copy(
                activeCanvasTool = CanvasToolMode.PEN,
                activePenTool = tool,
                activeStrokeWidthDp = tool.defaultWidthDp,
                activeInkColorArgb = updatedColor,
                selectedStrokeIdsByKey = emptyMap()
            )
        }
    }

    fun setInkColor(colorArgb: Long) {
        val selectedMap = _uiState.value.selectedStrokeIdsByKey
        if (selectedMap.isNotEmpty() && _uiState.value.activeCanvasTool == CanvasToolMode.LASSO_SELECT) {
            selectedMap.forEach { (blockKey, ids) ->
                if (ids.isNotEmpty()) {
                    mutateHandwritingStrokes(blockKey, recordHistory = true) { strokes ->
                        strokes.map { stroke ->
                            if (stroke.id in ids) stroke.copy(colorArgb = colorArgb) else stroke
                        }
                    }
                }
            }
        }
        _uiState.update { it.copy(activeInkColorArgb = colorArgb) }
    }

    fun setStrokeWidthDp(widthDp: Float) {
        val pen = _uiState.value.activePenTool
        _uiState.update {
            it.copy(activeStrokeWidthDp = widthDp.coerceIn(pen.minWidthDp, pen.maxWidthDp))
        }
    }

    fun toggleStylusOnlyMode() {
        viewModelScope.launch {
            preferencesRepository.updateStylusPreferences { it.copy(stylusOnlyMode = !it.stylusOnlyMode) }
        }
    }

    fun commitInkStroke(targetBlockKey: String, stroke: InkStroke) {
        mutateHandwritingStrokes(targetBlockKey, recordHistory = true) { strokes ->
            strokes + stroke
        }
    }

    fun eraseInkAt(
        targetBlockKey: String,
        eraserPath: List<InkPoint>,
        eraserRadiusDp: Float,
        wholeStroke: Boolean
    ) {
        if (eraserPath.isEmpty()) return
        mutateHandwritingStrokes(
            targetBlockKey = targetBlockKey,
            recordHistory = true,
            coalesceMs = 450L
        ) { strokes ->
            if (wholeStroke) {
                InkGeometryOps.eraseWholeStrokes(strokes, eraserPath, eraserRadiusDp)
            } else {
                InkGeometryOps.eraseStrokeSegments(strokes, eraserPath, eraserRadiusDp)
            }
        }
    }

    fun completeLassoSelection(targetBlockKey: String, lassoPolygon: List<InkPoint>) {
        val targetStrokes = strokesForTarget(targetBlockKey)
        val selected = InkGeometryOps.selectStrokeIdsByLasso(targetStrokes, lassoPolygon)
        _uiState.update { state ->
            val updated = state.selectedStrokeIdsByKey.toMutableMap()
            if (selected.isEmpty()) updated.remove(targetBlockKey) else updated[targetBlockKey] = selected
            state.copy(selectedStrokeIdsByKey = updated)
        }
    }

    fun clearInkSelection(targetBlockKey: String? = null) {
        _uiState.update { state ->
            if (targetBlockKey == null) {
                state.copy(selectedStrokeIdsByKey = emptyMap())
            } else {
                state.copy(selectedStrokeIdsByKey = state.selectedStrokeIdsByKey - targetBlockKey)
            }
        }
    }

    fun transformSelectedInk(
        targetBlockKey: String,
        dx: Float,
        dy: Float,
        scale: Float,
        angleRadians: Float
    ) {
        val selectedIds = _uiState.value.selectedStrokeIdsByKey[targetBlockKey] ?: return
        if (selectedIds.isEmpty()) return
        if (preTransformSnapshot == null) {
            preTransformSnapshot = currentSnapshot()
        }
        mutateHandwritingStrokes(targetBlockKey, recordHistory = false) { strokes ->
            val bounds = InkGeometryOps.boundsOfStrokes(strokes.filter { it.id in selectedIds })
                ?: return@mutateHandwritingStrokes strokes
            var next = strokes
            if (dx != 0f || dy != 0f) {
                next = InkGeometryOps.translateStrokes(next, selectedIds, dx, dy)
            }
            if (scale != 1f) {
                next = InkGeometryOps.scaleStrokes(next, selectedIds, bounds.centerX, bounds.centerY, scale)
            }
            if (angleRadians != 0f) {
                next = InkGeometryOps.rotateStrokes(next, selectedIds, bounds.centerX, bounds.centerY, angleRadians)
            }
            next
        }
    }

    fun commitInkTransform() {
        val pre = preTransformSnapshot ?: return
        preTransformSnapshot = null
        val cur = currentSnapshot()
        if (pre != cur) {
            historyStack.pushUndoCheckpoint(pre)
            _uiState.update {
                it.copy(
                    canUndo = historyStack.canUndo,
                    canRedo = historyStack.canRedo
                )
            }
        }
    }

    fun duplicateSelectedInk(targetBlockKey: String) {
        val selectedIds = _uiState.value.selectedStrokeIdsByKey[targetBlockKey] ?: return
        if (selectedIds.isEmpty()) return
        val newSelection = linkedSetOf<String>()
        mutateHandwritingStrokes(targetBlockKey, recordHistory = true) { strokes ->
            val duplicates = strokes
                .filter { it.id in selectedIds }
                .map { stroke ->
                    val dupId = UUID.randomUUID().toString()
                    newSelection.add(dupId)
                    InkGeometryOps.translateStrokes(listOf(stroke.copy(id = dupId)), setOf(dupId), 18f, 18f).first()
                }
            strokes + duplicates
        }
        _uiState.update { state ->
            state.copy(selectedStrokeIdsByKey = state.selectedStrokeIdsByKey + (targetBlockKey to newSelection))
        }
    }

    fun deleteSelectedInk(targetBlockKey: String) {
        val selectedIds = _uiState.value.selectedStrokeIdsByKey[targetBlockKey] ?: return
        if (selectedIds.isEmpty()) return
        mutateHandwritingStrokes(targetBlockKey, recordHistory = true) { strokes ->
            strokes.filterNot { it.id in selectedIds }
        }
        clearInkSelection(targetBlockKey)
    }

    private fun strokesForTarget(targetBlockKey: String): List<InkStroke> {
        val block = _uiState.value.blocks.firstOrNull { it.stableKey == targetBlockKey }
            as? EditorBlockItem.Handwriting ?: return emptyList()
        return block.payload.strokes
    }

    private fun mutateHandwritingStrokes(
        targetBlockKey: String,
        recordHistory: Boolean,
        coalesceMs: Long = 0L,
        transform: (List<InkStroke>) -> List<InkStroke>
    ) {
        mutateDocument(recordHistory = recordHistory, coalesceTextMs = coalesceMs) { snap ->
            val existingIdx = snap.blocks.indexOfFirst { it.stableKey == targetBlockKey }
            if (existingIdx >= 0) {
                val updatedBlocks = snap.blocks.mapIndexed { idx, block ->
                    if (idx == existingIdx && block is EditorBlockItem.Handwriting) {
                        val updatedStrokes = transform(block.payload.strokes)
                        block.copy(payload = block.payload.copy(strokes = updatedStrokes))
                    } else {
                        block
                    }
                }
                snap.copy(blocks = updatedBlocks)
            } else {
                val pageSize = _uiState.value.pageSize
                val initialStrokes = transform(emptyList())
                val isOverlay = targetBlockKey.startsWith(PAGE_INK_OVERLAY_KEY)
                val newBlock = EditorBlockItem.Handwriting(
                    stableKey = targetBlockKey,
                    blockType = ContentBlockType.HANDWRITING,
                    payload = HandwritingBlockPayload(
                        canvasWidthDp = pageSize.widthDp,
                        canvasHeightDp = pageSize.heightDp,
                        isPageOverlay = isOverlay,
                        strokes = initialStrokes
                    )
                )
                snap.copy(blocks = listOf(newBlock) + snap.blocks)
            }
        }
    }

    fun importAttachmentFromUri(uriString: String, isImage: Boolean) {
        viewModelScope.launch {
            val imported = scholarRepository.importUriAttachment(
                uriString = uriString,
                fallbackName = if (isImage) "image" else "document"
            ) ?: return@launch
            val (relativePath, displayName) = imported
            val newKey = UUID.randomUUID().toString()
            insertBlockAfterFocused(
                EditorBlockItem.Attachment(
                    stableKey = newKey,
                    blockType = if (isImage) ContentBlockType.IMAGE else ContentBlockType.ATTACHMENT,
                    payload = AttachmentBlockPayload(
                        relativePath = relativePath,
                        displayName = displayName,
                        mimeType = if (isImage) "image/*" else "application/octet-stream",
                        caption = ""
                    )
                )
            )
        }
    }

    fun updateAttachmentCaption(stableKey: String, caption: String) {
        mutateDocument(recordHistory = true, coalesceTextMs = 500L) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.Attachment && block.stableKey == stableKey) {
                        block.copy(payload = block.payload.copy(caption = caption))
                    } else {
                        block
                    }
                }
            )
        }
    }

    fun moveBlockUp(stableKey: String) {
        val visible = _uiState.value.visibleContentBlocks
        val visIdx = visible.indexOfFirst { it.stableKey == stableKey }
        if (visIdx <= 0) return
        val prevKey = visible[visIdx - 1].stableKey
        mutateDocument(recordHistory = true) { snap ->
            val mutable = snap.blocks.toMutableList()
            val idxA = mutable.indexOfFirst { it.stableKey == stableKey }
            val idxB = mutable.indexOfFirst { it.stableKey == prevKey }
            if (idxA >= 0 && idxB >= 0) {
                val tmp = mutable[idxA]
                mutable[idxA] = mutable[idxB]
                mutable[idxB] = tmp
            }
            snap.copy(blocks = mutable)
        }
    }

    fun moveBlockDown(stableKey: String) {
        val visible = _uiState.value.visibleContentBlocks
        val visIdx = visible.indexOfFirst { it.stableKey == stableKey }
        if (visIdx < 0 || visIdx >= visible.lastIndex) return
        val nextKey = visible[visIdx + 1].stableKey
        mutateDocument(recordHistory = true) { snap ->
            val mutable = snap.blocks.toMutableList()
            val idxA = mutable.indexOfFirst { it.stableKey == stableKey }
            val idxB = mutable.indexOfFirst { it.stableKey == nextKey }
            if (idxA >= 0 && idxB >= 0) {
                val tmp = mutable[idxA]
                mutable[idxA] = mutable[idxB]
                mutable[idxB] = tmp
            }
            snap.copy(blocks = mutable)
        }
    }

    fun deleteBlock(stableKey: String) {
        if (_uiState.value.visibleContentBlocks.size <= 1) return
        mutateDocument(recordHistory = true) { snap ->
            val remaining = snap.blocks.filterNot { it.stableKey == stableKey }
            snap.copy(blocks = remaining)
        }
        if (_uiState.value.focusedBlockKey == stableKey) {
            _uiState.update { it.copy(focusedBlockKey = it.visibleContentBlocks.firstOrNull()?.stableKey) }
        }
    }

    fun undo() {
        val current = currentSnapshot()
        val previous = historyStack.undo(current) ?: return
        applySnapshotWithoutHistory(previous)
    }

    fun redo() {
        val current = currentSnapshot()
        val next = historyStack.redo(current) ?: return
        applySnapshotWithoutHistory(next)
    }

    fun toggleSearchVisible() {
        _uiState.update { state ->
            val nextVisible = !state.searchVisible
            if (!nextVisible) {
                state.copy(
                    searchVisible = false,
                    searchQuery = "",
                    matchedBlockKeys = emptyList(),
                    activeMatchIndex = 0
                )
            } else {
                state.copy(searchVisible = true)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            val matches = EditorSerialization.countInPageMatches(state.blocks, query)
            state.copy(
                searchQuery = query,
                matchedBlockKeys = matches,
                activeMatchIndex = 0,
                focusedBlockKey = matches.firstOrNull() ?: state.focusedBlockKey
            )
        }
    }

    fun jumpToNextMatch(step: Int) {
        _uiState.update { state ->
            if (state.matchedBlockKeys.isEmpty()) return@update state
            val size = state.matchedBlockKeys.size
            val nextIdx = ((state.activeMatchIndex + step) % size + size) % size
            state.copy(
                activeMatchIndex = nextIdx,
                focusedBlockKey = state.matchedBlockKeys[nextIdx]
            )
        }
    }

    fun saveNow(onSaved: (() -> Unit)? = null) {
        viewModelScope.launch {
            flushSaveToDatabase()
            onSaved?.invoke()
        }
    }

    private suspend fun flushSaveToDatabase() {
        val state = _uiState.value
        if (!state.isLoaded || !state.pageFound || state.pageId <= 0L) return
        if (state.saveStatus == SaveStatus.SAVED) return

        _uiState.update { it.copy(saveStatus = SaveStatus.SAVING) }
        val drafts = state.blocks.map { EditorSerialization.toDraft(it) }
        scholarRepository.savePageContent(
            pageId = state.pageId,
            title = state.title,
            paperTemplate = state.paperTemplate,
            backgroundColorArgb = state.backgroundColorArgb,
            blocks = drafts
        )
        _uiState.update {
            it.copy(
                saveStatus = SaveStatus.SAVED,
                lastSavedEpochMs = System.currentTimeMillis()
            )
        }
    }

    private fun insertBlockAfterFocused(newBlock: EditorBlockItem) {
        mutateDocument(recordHistory = true) { snap ->
            val idx = snap.blocks.indexOfFirst { it.stableKey == _uiState.value.focusedBlockKey }
            val insertAt = if (idx >= 0) idx + 1 else snap.blocks.size
            val mutable = snap.blocks.toMutableList()
            mutable.add(insertAt, newBlock)
            snap.copy(blocks = mutable)
        }
        focusBlock(newBlock.stableKey, 0, 0)
    }

    private fun applySpanFormatting(
        toggleTransform: (com.scholarnote.core.model.RichSpan, Boolean) -> com.scholarnote.core.model.RichSpan,
        predicate: (com.scholarnote.core.model.RichSpan) -> Boolean
    ) {
        val targetKey = _uiState.value.focusedBlockKey ?: return
        val block = _uiState.value.focusedRichTextBlock ?: return
        val textLength = block.payload.text.length
        if (textLength <= 0) return
        val (s, e) = effectiveRange(textLength)
        val currentlyActive = RichSpanOps.hasStyleInRange(block.payload.spans, s, e, predicate)

        mutateFocusedRichText { payload ->
            payload.copy(
                spans = RichSpanOps.toggleStyleInRange(
                    spans = payload.spans,
                    textLength = payload.text.length,
                    rangeStart = s,
                    rangeEnd = e
                ) { span ->
                    toggleTransform(span, currentlyActive)
                }
            )
        }
        focusBlock(targetKey, s, e)
    }

    private fun effectiveRange(textLength: Int): Pair<Int, Int> {
        val s = _uiState.value.selectionStart.coerceIn(0, textLength)
        val e = _uiState.value.selectionEnd.coerceIn(0, textLength)
        return if (s < e) s to e else 0 to textLength
    }

    private fun mutateFocusedRichText(transform: (RichTextBlockPayload) -> RichTextBlockPayload) {
        val targetKey = _uiState.value.focusedBlockKey ?: return
        mutateDocument(recordHistory = true) { snap ->
            snap.copy(
                blocks = snap.blocks.map { block ->
                    if (block is EditorBlockItem.RichText && block.stableKey == targetKey) {
                        block.copy(payload = transform(block.payload))
                    } else {
                        block
                    }
                }
            )
        }
    }

    private fun mutateDocument(
        recordHistory: Boolean,
        coalesceTextMs: Long = 0L,
        transform: (EditorDocumentSnapshot) -> EditorDocumentSnapshot
    ) {
        val before = currentSnapshot()
        val after = transform(before)
        if (before == after) return

        val now = System.currentTimeMillis()
        if (recordHistory) {
            if (coalesceTextMs == 0L || now - lastTextCheckpointTimeMs >= coalesceTextMs) {
                historyStack.pushUndoCheckpoint(before)
                lastTextCheckpointTimeMs = now
            }
        }

        _uiState.update { state ->
            val matches = if (state.searchVisible && state.searchQuery.isNotBlank()) {
                EditorSerialization.countInPageMatches(after.blocks, state.searchQuery)
            } else {
                emptyList()
            }
            state.copy(
                title = after.title,
                paperTemplate = after.paperTemplate,
                backgroundColorArgb = after.backgroundColorArgb,
                blocks = after.blocks,
                saveStatus = SaveStatus.UNSAVED_CHANGES,
                canUndo = historyStack.canUndo,
                canRedo = historyStack.canRedo,
                matchedBlockKeys = matches
            )
        }

        autoSaveSignal.value = autoSaveSignal.value + 1L
        persistDraftSnapshotAsync(after, now)
    }

    private fun applySnapshotWithoutHistory(snapshot: EditorDocumentSnapshot) {
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            state.copy(
                title = snapshot.title,
                paperTemplate = snapshot.paperTemplate,
                backgroundColorArgb = snapshot.backgroundColorArgb,
                blocks = snapshot.blocks,
                saveStatus = SaveStatus.UNSAVED_CHANGES,
                canUndo = historyStack.canUndo,
                canRedo = historyStack.canRedo
            )
        }
        autoSaveSignal.value = autoSaveSignal.value + 1L
        persistDraftSnapshotAsync(snapshot, now)
    }

    private fun persistDraftSnapshotAsync(snapshot: EditorDocumentSnapshot, epochMs: Long) {
        if (pageId <= 0L) return
        viewModelScope.launch {
            scholarRepository.writePageDraft(
                PageDraftSnapshot(
                    pageId = pageId,
                    title = snapshot.title,
                    paperTemplateName = snapshot.paperTemplate.name,
                    backgroundColorArgb = snapshot.backgroundColorArgb,
                    savedAtEpochMs = epochMs,
                    blocks = snapshot.blocks.map { EditorSerialization.toDraft(it) }
                )
            )
        }
    }

    private fun currentSnapshot(): EditorDocumentSnapshot {
        val s = _uiState.value
        return EditorDocumentSnapshot(
            title = s.title,
            paperTemplate = s.paperTemplate,
            backgroundColorArgb = s.backgroundColorArgb,
            blocks = s.blocks
        )
    }
}
