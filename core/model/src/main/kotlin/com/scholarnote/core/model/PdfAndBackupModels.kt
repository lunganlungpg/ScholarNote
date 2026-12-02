package com.scholarnote.core.model

import kotlinx.serialization.Serializable

@Serializable
data class PdfHighlightRect(
    val id: String,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
    val colorArgb: Long = 0x66FACC15
)

@Serializable
data class PdfPageAnnotation(
    val pdfId: Long,
    val pageIndex: Int,
    val inkStrokes: List<InkStroke> = emptyList(),
    val highlights: List<PdfHighlightRect> = emptyList(),
    val notesText: String = "",
    val updatedAt: Long = 0L
)

data class PdfDocumentRecord(
    val id: Long,
    val title: String,
    val relativePath: String,
    val pageCount: Int,
    val lastPage: Int = 0,
    val bookmarks: List<Int> = emptyList(),
    val notebookId: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class WorkspaceBackupEnvelope(
    val schemaVersion: Int = 3,
    val exportedAtEpochMs: Long,
    val appVersionName: String,
    val folders: List<FolderBackupDto> = emptyList(),
    val notebooks: List<NotebookBackupDto> = emptyList(),
    val sections: List<SectionBackupDto> = emptyList(),
    val pages: List<PageBackupDto> = emptyList(),
    val contentBlocks: List<ContentBlockBackupDto> = emptyList(),
    val tags: List<TagBackupDto> = emptyList()
)

@Serializable
data class FolderBackupDto(
    val id: Long,
    val name: String,
    val parentFolderId: Long?,
    val subject: String,
    val colorArgb: Long,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class NotebookBackupDto(
    val id: Long,
    val title: String,
    val description: String,
    val subject: String,
    val folderId: Long?,
    val coverStyle: String,
    val colorArgb: Long,
    val paperTemplate: String,
    val sortOrder: Int,
    val pageCount: Int,
    val isFavorite: Boolean,
    val isArchived: Boolean,
    val isTrashed: Boolean,
    val trashedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)

@Serializable
data class SectionBackupDto(
    val id: Long,
    val notebookId: Long,
    val title: String,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class PageBackupDto(
    val id: Long,
    val notebookId: Long,
    val sectionId: Long?,
    val title: String,
    val pageNumber: Int,
    val paperTemplate: String,
    val widthDp: Float,
    val heightDp: Float,
    val backgroundColorArgb: Long,
    val isFavorite: Boolean,
    val isPinned: Boolean,
    val isTrashed: Boolean,
    val trashedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)

@Serializable
data class ContentBlockBackupDto(
    val pageId: Long,
    val stableKey: String,
    val blockType: String,
    val payloadJson: String,
    val plainText: String,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class TagBackupDto(
    val name: String,
    val colorArgb: Long
)
