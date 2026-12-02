package com.scholarnote.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.scholarnote.core.database.entity.ContentBlockEntity
import com.scholarnote.core.database.entity.FolderEntity
import com.scholarnote.core.database.entity.NoteEntity
import com.scholarnote.core.database.entity.NotebookEntity
import com.scholarnote.core.database.entity.NotebookTagCrossRef
import com.scholarnote.core.database.entity.PageEntity
import com.scholarnote.core.database.entity.PdfAnnotationEntity
import com.scholarnote.core.database.entity.PdfDocumentEntity
import com.scholarnote.core.database.entity.SectionEntity
import com.scholarnote.core.database.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, name ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE parentFolderId IS NULL ORDER BY sortOrder ASC, name ASC")
    fun observeRootFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE parentFolderId = :parentId ORDER BY sortOrder ASC, name ASC")
    fun observeChildFolders(parentId: Long): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchFolders(query: String): Flow<List<FolderEntity>>

    @Query("SELECT COUNT(*) FROM folders")
    fun observeFolderCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FolderEntity): Long

    @Query("UPDATE folders SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, name: String, updatedAt: Long)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface NotebookDao {
    @Query(
        "SELECT * FROM notebooks WHERE isArchived = 0 AND isTrashed = 0 " +
            "ORDER BY sortOrder ASC, lastOpenedAt DESC"
    )
    fun observeActiveNotebooks(): Flow<List<NotebookEntity>>

    @Query(
        "SELECT * FROM notebooks WHERE isArchived = 1 AND isTrashed = 0 " +
            "ORDER BY updatedAt DESC"
    )
    fun observeArchivedNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE isTrashed = 1 ORDER BY trashedAt DESC, updatedAt DESC")
    fun observeTrashedNotebooks(): Flow<List<NotebookEntity>>

    @Query(
        "SELECT * FROM notebooks WHERE isArchived = 0 AND isTrashed = 0 " +
            "ORDER BY lastOpenedAt DESC LIMIT :limit"
    )
    fun observeRecentNotebooks(limit: Int = 8): Flow<List<NotebookEntity>>

    @Query(
        "SELECT * FROM notebooks WHERE isArchived = 0 AND isTrashed = 0 AND isFavorite = 1 " +
            "ORDER BY lastOpenedAt DESC"
    )
    fun observeFavoriteNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    fun observeById(id: Long): Flow<NotebookEntity?>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    suspend fun getById(id: Long): NotebookEntity?

    @Query(
        "SELECT * FROM notebooks WHERE isArchived = 0 AND isTrashed = 0 AND " +
            "(title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR subject LIKE '%' || :query || '%') " +
            "ORDER BY lastOpenedAt DESC"
    )
    fun searchNotebooks(query: String): Flow<List<NotebookEntity>>

    @Query("SELECT COUNT(*) FROM notebooks WHERE isArchived = 0 AND isTrashed = 0")
    fun observeActiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notebooks WHERE isTrashed = 1")
    fun observeTrashedCount(): Flow<Int>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM notebooks")
    suspend fun nextSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NotebookEntity): Long

    @Update
    suspend fun update(entity: NotebookEntity)

    @Query("UPDATE notebooks SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE notebooks SET isArchived = :archived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean, updatedAt: Long)

    @Query(
        "UPDATE notebooks SET isTrashed = :trashed, trashedAt = :trashedAt, updatedAt = :updatedAt " +
            "WHERE id = :id"
    )
    suspend fun setTrashed(id: Long, trashed: Boolean, trashedAt: Long?, updatedAt: Long)

    @Query("UPDATE notebooks SET pageCount = :pageCount, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePageCount(id: Long, pageCount: Int, updatedAt: Long)

    @Query("UPDATE notebooks SET lastOpenedAt = :openedAt WHERE id = :id")
    suspend fun markOpened(id: Long, openedAt: Long)

    @Query("UPDATE notebooks SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long)

    @Query("DELETE FROM notebooks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notebooks WHERE isTrashed = 1")
    suspend fun deleteAllTrashed()
}

@Dao
interface NoteDao {
    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.isArchived = 0 AND notes.isTrashed = 0 " +
            "AND notebooks.isArchived = 0 AND notebooks.isTrashed = 0 " +
            "ORDER BY notes.lastOpenedAt DESC LIMIT :limit"
    )
    fun observeRecentNotes(limit: Int = 10): Flow<List<NoteWithNotebook>>

    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.isArchived = 0 AND notes.isTrashed = 0 " +
            "AND notebooks.isArchived = 0 AND notebooks.isTrashed = 0 " +
            "AND notes.isPinned = 1 " +
            "ORDER BY notes.updatedAt DESC"
    )
    fun observePinnedNotes(): Flow<List<NoteWithNotebook>>

    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.isArchived = 0 AND notes.isTrashed = 0 " +
            "AND notebooks.isArchived = 0 AND notebooks.isTrashed = 0 " +
            "AND notes.isFavorite = 1 " +
            "ORDER BY notes.updatedAt DESC"
    )
    fun observeFavoriteNotes(): Flow<List<NoteWithNotebook>>

    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.notebookId = :notebookId AND notes.isArchived = 0 AND notes.isTrashed = 0 " +
            "ORDER BY notes.isPinned DESC, notes.updatedAt DESC"
    )
    fun observeNotesForNotebook(notebookId: Long): Flow<List<NoteWithNotebook>>

    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.isArchived = 0 AND notes.isTrashed = 0 " +
            "AND notebooks.isArchived = 0 AND notebooks.isTrashed = 0 AND " +
            "(notes.title LIKE '%' || :query || '%' OR notes.previewText LIKE '%' || :query || '%' OR notes.subject LIKE '%' || :query || '%') " +
            "ORDER BY notes.updatedAt DESC"
    )
    fun searchNotes(query: String): Flow<List<NoteWithNotebook>>

    @Query("SELECT * FROM notes WHERE notebookId = :notebookId")
    suspend fun getNotesForNotebookOnce(notebookId: Long): List<NoteEntity>

    @Query(
        "SELECT COUNT(*) FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.isArchived = 0 AND notes.isTrashed = 0 AND notebooks.isTrashed = 0"
    )
    fun observeNoteCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<NoteEntity>)

    @Query("UPDATE notes SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isTrashed = :trashed, trashedAt = :trashedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setTrashed(id: Long, trashed: Boolean, trashedAt: Long?, updatedAt: Long)

    @Query("UPDATE notes SET lastOpenedAt = :openedAt WHERE id = :id")
    suspend fun markOpened(id: Long, openedAt: Long)

    @Query(
        "UPDATE notes SET title = :title, previewText = :previewText, " +
            "paperTemplate = :paperTemplate, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updateSummary(
        id: Long,
        title: String,
        previewText: String,
        paperTemplate: String,
        updatedAt: Long
    )

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SectionDao {
    @Query("SELECT * FROM sections WHERE notebookId = :notebookId ORDER BY sortOrder ASC, id ASC")
    fun observeSectionsForNotebook(notebookId: Long): Flow<List<SectionEntity>>

    @Query("SELECT * FROM sections WHERE id = :id")
    suspend fun getById(id: Long): SectionEntity?

    @Query("SELECT * FROM sections WHERE notebookId = :notebookId ORDER BY sortOrder ASC, id ASC")
    suspend fun getSectionsForNotebookOnce(notebookId: Long): List<SectionEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM sections WHERE notebookId = :notebookId")
    suspend fun nextSortOrder(notebookId: Long): Int

    @Query(
        "SELECT sections.* FROM sections " +
            "INNER JOIN notebooks ON sections.notebookId = notebooks.id " +
            "WHERE notebooks.isArchived = 0 AND notebooks.isTrashed = 0 " +
            "AND sections.title LIKE '%' || :query || '%' " +
            "ORDER BY sections.updatedAt DESC"
    )
    fun searchSections(query: String): Flow<List<SectionEntity>>

    @Query(
        "SELECT COUNT(*) FROM sections " +
            "INNER JOIN notebooks ON sections.notebookId = notebooks.id " +
            "WHERE notebooks.isTrashed = 0"
    )
    fun observeSectionCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SectionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SectionEntity>)

    @Query("UPDATE sections SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, title: String, updatedAt: Long)

    @Query("UPDATE sections SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long)

    @Query("DELETE FROM sections WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PageDao {
    @Query(
        "SELECT pages.*, (SELECT COUNT(*) FROM content_blocks WHERE content_blocks.pageId = pages.id) AS blockCount " +
            "FROM pages WHERE pages.notebookId = :notebookId AND pages.isTrashed = 0 " +
            "ORDER BY pages.pageNumber ASC, pages.id ASC"
    )
    fun observePagesForNotebook(notebookId: Long): Flow<List<PageWithStats>>

    @Query(
        "SELECT pages.*, (SELECT COUNT(*) FROM content_blocks WHERE content_blocks.pageId = pages.id) AS blockCount " +
            "FROM pages WHERE pages.id = :pageId"
    )
    fun observePage(pageId: Long): Flow<PageWithStats?>

    @Query("SELECT * FROM pages WHERE id = :pageId")
    suspend fun getById(pageId: Long): PageEntity?

    @Query("SELECT * FROM pages WHERE notebookId = :notebookId AND isTrashed = 0 ORDER BY pageNumber ASC, id ASC")
    suspend fun getActivePagesForNotebookOnce(notebookId: Long): List<PageEntity>

    @Query("SELECT COALESCE(MAX(pageNumber), 0) + 1 FROM pages WHERE notebookId = :notebookId AND isTrashed = 0")
    suspend fun nextPageNumber(notebookId: Long): Int

    @Query("SELECT COUNT(*) FROM pages WHERE notebookId = :notebookId AND isTrashed = 0")
    suspend fun countActivePagesInNotebook(notebookId: Long): Int

    @Query(
        "SELECT COUNT(*) FROM pages " +
            "INNER JOIN notebooks ON pages.notebookId = notebooks.id " +
            "WHERE pages.isTrashed = 0 AND notebooks.isTrashed = 0"
    )
    fun observeTotalPageCount(): Flow<Int>

    @Query(
        "SELECT pages.*, (SELECT COUNT(*) FROM content_blocks WHERE content_blocks.pageId = pages.id) AS blockCount " +
            "FROM pages INNER JOIN notebooks ON pages.notebookId = notebooks.id " +
            "WHERE pages.isTrashed = 0 AND notebooks.isArchived = 0 AND notebooks.isTrashed = 0 " +
            "AND (pages.title LIKE '%' || :query || '%' OR EXISTS (" +
            "SELECT 1 FROM content_blocks WHERE content_blocks.pageId = pages.id AND content_blocks.plainText LIKE '%' || :query || '%'" +
            ")) ORDER BY pages.updatedAt DESC"
    )
    fun searchPages(query: String): Flow<List<PageWithStats>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PageEntity>)

    @Update
    suspend fun update(entity: PageEntity)

    @Query("UPDATE pages SET pageNumber = :pageNumber, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePageNumber(id: Long, pageNumber: Int, updatedAt: Long)

    @Query("UPDATE pages SET lastOpenedAt = :openedAt WHERE id = :pageId")
    suspend fun markOpened(pageId: Long, openedAt: Long)

    @Query("UPDATE pages SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE pages SET isTrashed = :trashed, trashedAt = :trashedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setTrashed(id: Long, trashed: Boolean, trashedAt: Long?, updatedAt: Long)

    @Query("UPDATE pages SET sectionId = :targetSectionId, updatedAt = :updatedAt WHERE sectionId = :oldSectionId")
    suspend fun reassignSection(oldSectionId: Long, targetSectionId: Long?, updatedAt: Long)

    @Query("DELETE FROM pages WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ContentBlockDao {
    @Query("SELECT * FROM content_blocks WHERE pageId = :pageId ORDER BY sortOrder ASC, id ASC")
    fun observeBlocksForPage(pageId: Long): Flow<List<ContentBlockEntity>>

    @Query("SELECT * FROM content_blocks WHERE pageId = :pageId ORDER BY sortOrder ASC, id ASC")
    suspend fun getBlocksForPageOnce(pageId: Long): List<ContentBlockEntity>

    @Query("SELECT * FROM content_blocks WHERE id = :blockId")
    suspend fun getById(blockId: Long): ContentBlockEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM content_blocks WHERE pageId = :pageId")
    suspend fun nextSortOrder(pageId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ContentBlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ContentBlockEntity>)

    @Update
    suspend fun update(entity: ContentBlockEntity)

    @Query("UPDATE content_blocks SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long)

    @Query("DELETE FROM content_blocks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM content_blocks WHERE pageId = :pageId")
    suspend fun deleteAllForPage(pageId: Long)

    @Query(
        "SELECT DISTINCT content_blocks.pageId FROM content_blocks_fts " +
            "INNER JOIN content_blocks ON content_blocks_fts.docid = content_blocks.rowid " +
            "WHERE content_blocks_fts MATCH :ftsQuery"
    )
    suspend fun searchPageIdsFts(ftsQuery: String): List<Long>
}

@Dao
interface PdfDao {
    @Query("SELECT * FROM pdf_documents ORDER BY updatedAt DESC")
    fun observeAllPdfs(): Flow<List<PdfDocumentEntity>>

    @Query("SELECT * FROM pdf_documents WHERE id = :pdfId")
    fun observePdf(pdfId: Long): Flow<PdfDocumentEntity?>

    @Query("SELECT * FROM pdf_documents WHERE id = :pdfId")
    suspend fun getPdfById(pdfId: Long): PdfDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPdf(entity: PdfDocumentEntity): Long

    @Update
    suspend fun updatePdf(entity: PdfDocumentEntity)

    @Query("DELETE FROM pdf_documents WHERE id = :pdfId")
    suspend fun deletePdf(pdfId: Long)

    @Query("SELECT * FROM pdf_annotations WHERE pdfId = :pdfId ORDER BY pageIndex ASC")
    fun observeAnnotationsForPdf(pdfId: Long): Flow<List<PdfAnnotationEntity>>

    @Query("SELECT * FROM pdf_annotations WHERE pdfId = :pdfId ORDER BY pageIndex ASC")
    suspend fun getAnnotationsOnce(pdfId: Long): List<PdfAnnotationEntity>

    @Query("SELECT * FROM pdf_annotations WHERE pdfId = :pdfId AND pageIndex = :pageIndex LIMIT 1")
    suspend fun getAnnotationForPage(pdfId: Long, pageIndex: Int): PdfAnnotationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnotation(entity: PdfAnnotationEntity): Long
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query(
        "SELECT tags.* FROM tags " +
            "INNER JOIN notebook_tags ON tags.id = notebook_tags.tagId " +
            "WHERE notebook_tags.notebookId = :notebookId " +
            "ORDER BY tags.name ASC"
    )
    fun observeTagsForNotebook(notebookId: Long): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getByNameIgnoreCase(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun attachTag(crossRef: NotebookTagCrossRef)

    @Query("DELETE FROM notebook_tags WHERE notebookId = :notebookId AND tagId = :tagId")
    suspend fun detachTag(notebookId: Long, tagId: Long)
}

data class NoteWithNotebook(
    val id: Long,
    val notebookId: Long,
    val notebookTitle: String,
    val title: String,
    val previewText: String,
    val subject: String,
    val paperTemplate: String,
    val isFavorite: Boolean,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isTrashed: Boolean,
    val trashedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)

data class PageWithStats(
    val id: Long,
    val notebookId: Long,
    val sectionId: Long?,
    val noteId: Long?,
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
    val lastOpenedAt: Long,
    val blockCount: Int
)
