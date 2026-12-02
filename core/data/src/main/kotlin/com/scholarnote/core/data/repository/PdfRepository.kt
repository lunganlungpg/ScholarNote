package com.scholarnote.core.data.repository

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.scholarnote.core.common.IoDispatcher
import com.scholarnote.core.database.dao.PdfDao
import com.scholarnote.core.database.entity.PdfAnnotationEntity
import com.scholarnote.core.database.entity.PdfDocumentEntity
import com.scholarnote.core.model.InkStroke
import com.scholarnote.core.model.PdfDocumentRecord
import com.scholarnote.core.model.PdfHighlightRect
import com.scholarnote.core.model.PdfPageAnnotation
import com.scholarnote.core.storage.LocalStorageManager
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface PdfRepository {
    fun observePdfDocuments(): Flow<List<PdfDocumentRecord>>
    fun observePdfDocument(pdfId: Long): Flow<PdfDocumentRecord?>
    fun observePdfAnnotations(pdfId: Long): Flow<List<PdfPageAnnotation>>
    suspend fun importPdfDocument(uriString: String, fallbackTitle: String): Long?
    suspend fun resolvePdfFile(relativePath: String): File
    suspend fun savePageAnnotation(annotation: PdfPageAnnotation)
    suspend fun toggleBookmark(pdfId: Long, pageIndex: Int)
    suspend fun updateLastPage(pdfId: Long, pageIndex: Int)
    suspend fun deletePdfDocument(pdfId: Long)
}

@Singleton
class DefaultPdfRepository @Inject constructor(
    private val pdfDao: PdfDao,
    private val storageManager: LocalStorageManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : PdfRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun observePdfDocuments(): Flow<List<PdfDocumentRecord>> =
        pdfDao.observeAllPdfs().map { list -> list.map { it.toRecord() } }

    override fun observePdfDocument(pdfId: Long): Flow<PdfDocumentRecord?> =
        pdfDao.observePdf(pdfId).map { it?.toRecord() }

    override fun observePdfAnnotations(pdfId: Long): Flow<List<PdfPageAnnotation>> =
        pdfDao.observeAnnotationsForPdf(pdfId).map { list -> list.map { it.toAnnotation() } }

    override suspend fun importPdfDocument(uriString: String, fallbackTitle: String): Long? =
        withContext(ioDispatcher) {
            val imported = storageManager.importPdfFile(uriString, fallbackTitle) ?: return@withContext null
            val (relativePath, title) = imported
            val file = storageManager.resolveWorkspaceFile(relativePath)
            val count = runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                    PdfRenderer(fd).use { renderer -> renderer.pageCount }
                }
            }.getOrDefault(1).coerceAtLeast(1)

            val now = System.currentTimeMillis()
            pdfDao.insertPdf(
                PdfDocumentEntity(
                    title = title,
                    relativePath = relativePath,
                    pageCount = count,
                    lastPage = 0,
                    bookmarksJson = "[]",
                    notebookId = null,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

    override suspend fun resolvePdfFile(relativePath: String): File =
        withContext(ioDispatcher) { storageManager.resolveWorkspaceFile(relativePath) }

    override suspend fun savePageAnnotation(annotation: PdfPageAnnotation): Unit = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        val existing = pdfDao.getAnnotationForPage(annotation.pdfId, annotation.pageIndex)
        pdfDao.upsertAnnotation(
            PdfAnnotationEntity(
                id = existing?.id ?: 0L,
                pdfId = annotation.pdfId,
                pageIndex = annotation.pageIndex,
                inkStrokesJson = json.encodeToString(annotation.inkStrokes),
                highlightsJson = json.encodeToString(annotation.highlights),
                notesText = annotation.notesText,
                updatedAt = now
            )
        )
        pdfDao.getPdfById(annotation.pdfId)?.let { doc ->
            pdfDao.updatePdf(doc.copy(updatedAt = now))
        }
    }

    override suspend fun toggleBookmark(pdfId: Long, pageIndex: Int): Unit = withContext(ioDispatcher) {
        val doc = pdfDao.getPdfById(pdfId) ?: return@withContext
        val current = runCatching { json.decodeFromString<List<Int>>(doc.bookmarksJson) }
            .getOrDefault(emptyList())
            .toMutableSet()
        if (!current.add(pageIndex)) current.remove(pageIndex)
        pdfDao.updatePdf(
            doc.copy(
                bookmarksJson = json.encodeToString(current.sorted()),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun updateLastPage(pdfId: Long, pageIndex: Int): Unit = withContext(ioDispatcher) {
        val doc = pdfDao.getPdfById(pdfId) ?: return@withContext
        if (doc.lastPage != pageIndex) {
            pdfDao.updatePdf(doc.copy(lastPage = pageIndex, updatedAt = System.currentTimeMillis()))
        }
    }

    override suspend fun deletePdfDocument(pdfId: Long): Unit = withContext(ioDispatcher) {
        val doc = pdfDao.getPdfById(pdfId)
        pdfDao.deletePdf(pdfId)
        doc?.let {
            runCatching { storageManager.resolveWorkspaceFile(it.relativePath).delete() }
        }
    }

    private fun PdfDocumentEntity.toRecord(): PdfDocumentRecord = PdfDocumentRecord(
        id = id,
        title = title,
        relativePath = relativePath,
        pageCount = pageCount,
        lastPage = lastPage,
        bookmarks = runCatching { json.decodeFromString<List<Int>>(bookmarksJson) }.getOrDefault(emptyList()),
        notebookId = notebookId,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun PdfAnnotationEntity.toAnnotation(): PdfPageAnnotation = PdfPageAnnotation(
        pdfId = pdfId,
        pageIndex = pageIndex,
        inkStrokes = runCatching { json.decodeFromString<List<InkStroke>>(inkStrokesJson) }
            .getOrDefault(emptyList()),
        highlights = runCatching { json.decodeFromString<List<PdfHighlightRect>>(highlightsJson) }
            .getOrDefault(emptyList()),
        notesText = notesText,
        updatedAt = updatedAt
    )
}
