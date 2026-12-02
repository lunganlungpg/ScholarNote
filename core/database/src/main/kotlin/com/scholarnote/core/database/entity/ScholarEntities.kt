package com.scholarnote.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "folders",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentFolderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("parentFolderId"), Index("subject")]
)
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val parentFolderId: Long? = null,
    val subject: String,
    val colorArgb: Long,
    val sortOrder: Int = 0,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "notebooks",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("folderId"), Index("subject"), Index("lastOpenedAt")]
)
data class NotebookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val subject: String,
    val folderId: Long? = null,
    val coverStyle: String,
    val colorArgb: Long,
    val paperTemplate: String,
    val sortOrder: Int = 0,
    val pageCount: Int = 1,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("notebookId"), Index("subject"), Index("lastOpenedAt")]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val notebookId: Long,
    val title: String,
    val previewText: String,
    val subject: String,
    val paperTemplate: String,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)

@Entity(
    tableName = "sections",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("notebookId"), Index("sortOrder")]
)
data class SectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val notebookId: Long,
    val title: String,
    val sortOrder: Int = 0,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "pages",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sectionId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("notebookId"),
        Index("sectionId"),
        Index("noteId"),
        Index("pageNumber"),
        Index("lastOpenedAt")
    ]
)
data class PageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val notebookId: Long,
    val sectionId: Long? = null,
    val noteId: Long? = null,
    val title: String,
    val pageNumber: Int = 1,
    val paperTemplate: String,
    val widthDp: Float = 595f,
    val heightDp: Float = 842f,
    val backgroundColorArgb: Long = 0xFFFFFFFF,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)

@Entity(
    tableName = "content_blocks",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("pageId"),
        Index("sortOrder"),
        Index(value = ["stableKey"], unique = true)
    ]
)
data class ContentBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val pageId: Long,
    val stableKey: String,
    val blockType: String,
    val payloadJson: String,
    val plainText: String,
    val sortOrder: Int = 0,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorArgb: Long
)

@Entity(
    tableName = "notebook_tags",
    primaryKeys = ["notebookId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("notebookId"), Index("tagId")]
)
data class NotebookTagCrossRef(
    val notebookId: Long,
    val tagId: Long
)

@Fts4(contentEntity = ContentBlockEntity::class)
@Entity(tableName = "content_blocks_fts")
data class ContentBlockFtsEntity(
    val plainText: String
)

@Entity(
    tableName = "pdf_documents",
    indices = [Index("notebookId"), Index("updatedAt")]
)
data class PdfDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val relativePath: String,
    val pageCount: Int,
    val lastPage: Int = 0,
    val bookmarksJson: String = "[]",
    val notebookId: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "pdf_annotations",
    foreignKeys = [
        ForeignKey(
            entity = PdfDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["pdfId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["pdfId", "pageIndex"], unique = true)]
)
data class PdfAnnotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val pdfId: Long,
    val pageIndex: Int,
    val inkStrokesJson: String = "[]",
    val highlightsJson: String = "[]",
    val notesText: String = "",
    val updatedAt: Long
)
