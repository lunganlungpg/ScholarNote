package com.scholarnote.feature.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scholarnote.core.common.IoDispatcher
import com.scholarnote.core.data.repository.PdfRepository
import com.scholarnote.core.data.repository.PreferencesRepository
import com.scholarnote.core.data.stylus.StylusSettingsGateway
import com.scholarnote.core.model.CanvasToolMode
import com.scholarnote.core.model.InkGeometryOps
import com.scholarnote.core.model.InkPoint
import com.scholarnote.core.model.InkStroke
import com.scholarnote.core.model.PdfDocumentRecord
import com.scholarnote.core.model.PdfPageAnnotation
import com.scholarnote.core.model.PenToolType
import com.scholarnote.core.model.StylusPreferences
import com.scholarnote.core.model.SystemStylusProfile
import com.scholarnote.feature.editor.InkStrokeRenderer
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PdfWorkspaceUiState(
    val documents: List<PdfDocumentRecord> = emptyList(),
    val selectedPdf: PdfDocumentRecord? = null,
    val currentPageIndex: Int = 0,
    val renderedPageBitmap: Bitmap? = null,
    val pageLogicalWidthDp: Float = 595f,
    val pageLogicalHeightDp: Float = 842f,
    val annotationsByPage: Map<Int, PdfPageAnnotation> = emptyMap(),
    val activeTool: CanvasToolMode = CanvasToolMode.PEN,
    val activePen: PenToolType = PenToolType.HIGHLIGHTER,
    val activeColorArgb: Long = 0xFFFACC15,
    val activeWidthDp: Float = 16f,
    val stylusPreferences: StylusPreferences = StylusPreferences(),
    val systemStylusProfile: SystemStylusProfile = SystemStylusProfile(),
    val statusMessage: String? = null,
    val isExporting: Boolean = false
) {
    val currentPageAnnotation: PdfPageAnnotation
        get() = annotationsByPage[currentPageIndex]
            ?: PdfPageAnnotation(pdfId = selectedPdf?.id ?: -1L, pageIndex = currentPageIndex)
}

@HiltViewModel
class PdfWorkspaceViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pdfRepository: PdfRepository,
    preferencesRepository: PreferencesRepository,
    stylusSettingsGateway: StylusSettingsGateway,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow(PdfWorkspaceUiState())
    val uiState: StateFlow<PdfWorkspaceUiState> = _uiState.asStateFlow()

    private var annotationJob: Job? = null

    init {
        viewModelScope.launch {
            pdfRepository.observePdfDocuments().collect { docs ->
                _uiState.update { state ->
                    val updatedSelected = state.selectedPdf?.let { cur ->
                        docs.firstOrNull { it.id == cur.id }
                    }
                    state.copy(documents = docs, selectedPdf = updatedSelected)
                }
            }
        }
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { it.copy(stylusPreferences = prefs.stylus) }
            }
        }
        viewModelScope.launch {
            stylusSettingsGateway.observeProfile().collect { prof ->
                _uiState.update { it.copy(systemStylusProfile = prof) }
            }
        }
    }

    fun importPdfFromUri(uriString: String) {
        viewModelScope.launch {
            val id = pdfRepository.importPdfDocument(uriString, "Research Paper")
            if (id != null) {
                val doc = _uiState.value.documents.firstOrNull { it.id == id }
                if (doc != null) openPdf(doc)
            }
        }
    }

    fun openPdf(doc: PdfDocumentRecord) {
        val pageIdx = doc.lastPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        _uiState.update {
            it.copy(
                selectedPdf = doc,
                currentPageIndex = pageIdx,
                statusMessage = null
            )
        }
        annotationJob?.cancel()
        annotationJob = viewModelScope.launch {
            pdfRepository.observePdfAnnotations(doc.id).collectLatest { list ->
                _uiState.update { state ->
                    state.copy(annotationsByPage = list.associateBy { it.pageIndex })
                }
            }
        }
        renderPage(doc, pageIdx)
    }

    fun closePdf() {
        annotationJob?.cancel()
        _uiState.update {
            it.copy(
                selectedPdf = null,
                renderedPageBitmap = null,
                annotationsByPage = emptyMap()
            )
        }
    }

    fun goToPage(index: Int) {
        val doc = _uiState.value.selectedPdf ?: return
        val clamped = index.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        _uiState.update { it.copy(currentPageIndex = clamped) }
        renderPage(doc, clamped)
        viewModelScope.launch { pdfRepository.updateLastPage(doc.id, clamped) }
    }

    fun toggleBookmark() {
        val doc = _uiState.value.selectedPdf ?: return
        val page = _uiState.value.currentPageIndex
        viewModelScope.launch { pdfRepository.toggleBookmark(doc.id, page) }
    }

    fun deletePdf(pdfId: Long) {
        viewModelScope.launch {
            if (_uiState.value.selectedPdf?.id == pdfId) closePdf()
            pdfRepository.deletePdfDocument(pdfId)
        }
    }

    fun selectToolMode(mode: CanvasToolMode) {
        _uiState.update { it.copy(activeTool = mode) }
    }

    fun selectPen(tool: PenToolType, colorArgb: Long) {
        _uiState.update {
            it.copy(
                activeTool = CanvasToolMode.PEN,
                activePen = tool,
                activeColorArgb = colorArgb,
                activeWidthDp = if (tool == PenToolType.HIGHLIGHTER) 16f else 2.8f
            )
        }
    }

    fun commitInkStroke(stroke: InkStroke) {
        val doc = _uiState.value.selectedPdf ?: return
        val current = _uiState.value.currentPageAnnotation
        val updated = current.copy(
            pdfId = doc.id,
            pageIndex = _uiState.value.currentPageIndex,
            inkStrokes = current.inkStrokes + stroke,
            updatedAt = System.currentTimeMillis()
        )
        persistAnnotation(updated)
    }

    fun eraseInkAt(path: List<InkPoint>, radiusDp: Float, wholeStroke: Boolean) {
        val doc = _uiState.value.selectedPdf ?: return
        val current = _uiState.value.currentPageAnnotation
        val nextStrokes = if (wholeStroke) {
            InkGeometryOps.eraseWholeStrokes(current.inkStrokes, path, radiusDp)
        } else {
            InkGeometryOps.eraseStrokeSegments(current.inkStrokes, path, radiusDp)
        }
        if (nextStrokes != current.inkStrokes) {
            persistAnnotation(
                current.copy(
                    pdfId = doc.id,
                    pageIndex = _uiState.value.currentPageIndex,
                    inkStrokes = nextStrokes,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun updatePageNote(text: String) {
        val doc = _uiState.value.selectedPdf ?: return
        val current = _uiState.value.currentPageAnnotation
        persistAnnotation(
            current.copy(
                pdfId = doc.id,
                pageIndex = _uiState.value.currentPageIndex,
                notesText = text,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    fun exportAnnotatedPdfToUri(destUriString: String) {
        val doc = _uiState.value.selectedPdf ?: return
        val annotations = _uiState.value.annotationsByPage
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, statusMessage = null) }
            val result = withContext(ioDispatcher) {
                runCatching {
                    val srcFile: File = pdfRepository.resolvePdfFile(doc.relativePath)
                    val outDoc = PdfDocument()
                    ParcelFileDescriptor.open(srcFile, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                        PdfRenderer(fd).use { renderer ->
                            for (i in 0 until renderer.pageCount) {
                                renderer.openPage(i).use { srcPage ->
                                    val w = srcPage.width.coerceAtLeast(100)
                                    val h = srcPage.height.coerceAtLeast(100)
                                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(Color.WHITE)
                                    srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                                    val pageInfo = PdfDocument.PageInfo.Builder(w, h, i + 1).create()
                                    val outPage = outDoc.startPage(pageInfo)
                                    outPage.canvas.drawBitmap(bmp, 0f, 0f, null)
                                    bmp.recycle()

                                    annotations[i]?.let { ann ->
                                        ann.inkStrokes.forEach { stroke ->
                                            InkStrokeRenderer.renderStroke(
                                                canvas = outPage.canvas,
                                                stroke = stroke,
                                                scaleX = 1f,
                                                scaleY = 1f,
                                                density = 1f,
                                                isDarkPaper = false,
                                                isSelected = false
                                            )
                                        }
                                        if (ann.notesText.isNotBlank()) {
                                            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                                color = Color.rgb(30, 58, 95)
                                                textSize = 11f
                                            }
                                            outPage.canvas.drawText(
                                                "Note: ${ann.notesText.take(120)}",
                                                18f,
                                                h - 16f,
                                                notePaint
                                            )
                                        }
                                    }
                                    outDoc.finishPage(outPage)
                                }
                            }
                        }
                    }
                    context.contentResolver.openOutputStream(Uri.parse(destUriString))?.use { os ->
                        outDoc.writeTo(os)
                    } ?: error("Failed to open export destination")
                    outDoc.close()
                }
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    statusMessage = if (result.isSuccess) {
                        "Exported annotated PDF (${doc.pageCount} pages)"
                    } else {
                        "Export failed: ${result.exceptionOrNull()?.message}"
                    }
                )
            }
        }
    }

    private fun persistAnnotation(annotation: PdfPageAnnotation) {
        _uiState.update { state ->
            state.copy(annotationsByPage = state.annotationsByPage + (annotation.pageIndex to annotation))
        }
        viewModelScope.launch {
            pdfRepository.savePageAnnotation(annotation)
        }
    }

    private fun renderPage(doc: PdfDocumentRecord, pageIndex: Int) {
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                runCatching {
                    val file = pdfRepository.resolvePdfFile(doc.relativePath)
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                        PdfRenderer(fd).use { renderer ->
                            val safeIndex = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                            renderer.openPage(safeIndex).use { page ->
                                val targetWidth = 1100
                                val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                                val targetHeight = (targetWidth * aspect).toInt().coerceAtLeast(100)
                                val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                Triple(bmp, page.width.toFloat(), page.height.toFloat())
                            }
                        }
                    }
                }.getOrNull()
            }
            result?.let { (bmp, pw, ph) ->
                _uiState.update {
                    it.copy(
                        renderedPageBitmap = bmp,
                        pageLogicalWidthDp = pw,
                        pageLogicalHeightDp = ph
                    )
                }
            }
        }
    }
}
