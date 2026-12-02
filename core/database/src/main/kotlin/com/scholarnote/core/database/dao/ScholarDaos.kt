package com.scholarnote.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.scholarnote.core.database.entity.FolderEntity
import com.scholarnote.core.database.entity.NoteEntity
import com.scholarnote.core.database.entity.NotebookEntity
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
    @Query("SELECT * FROM notebooks WHERE isArchived = 0 ORDER BY sortOrder ASC, lastOpenedAt DESC")
    fun observeActiveNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE isArchived = 1 ORDER BY updatedAt DESC")
    fun observeArchivedNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE isArchived = 0 ORDER BY lastOpenedAt DESC LIMIT :limit")
    fun observeRecentNotebooks(limit: Int = 8): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE isArchived = 0 AND isFavorite = 1 ORDER BY lastOpenedAt DESC")
    fun observeFavoriteNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    fun observeById(id: Long): Flow<NotebookEntity?>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    suspend fun getById(id: Long): NotebookEntity?

    @Query(
        "SELECT * FROM notebooks WHERE isArchived = 0 AND " +
            "(title LIKE '%' || :query || '%' OR subject LIKE '%' || :query || '%') " +
            "ORDER BY lastOpenedAt DESC"
    )
    fun searchNotebooks(query: String): Flow<List<NotebookEntity>>

    @Query("SELECT COUNT(*) FROM notebooks WHERE isArchived = 0")
    fun observeActiveCount(): Flow<Int>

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

    @Query("UPDATE notebooks SET lastOpenedAt = :openedAt WHERE id = :id")
    suspend fun markOpened(id: Long, openedAt: Long)

    @Query("UPDATE notebooks SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, updatedAt: Long)

    @Query("DELETE FROM notebooks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface NoteDao {
    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.isArchived = 0 AND notebooks.isArchived = 0 " +
            "ORDER BY notes.lastOpenedAt DESC LIMIT :limit"
    )
    fun observeRecentNotes(limit: Int = 10): Flow<List<NoteWithNotebook>>

    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.isArchived = 0 AND notebooks.isArchived = 0 AND notes.isPinned = 1 " +
            "ORDER BY notes.updatedAt DESC"
    )
    fun observePinnedNotes(): Flow<List<NoteWithNotebook>>

    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.isArchived = 0 AND notebooks.isArchived = 0 AND notes.isFavorite = 1 " +
            "ORDER BY notes.updatedAt DESC"
    )
    fun observeFavoriteNotes(): Flow<List<NoteWithNotebook>>

    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.notebookId = :notebookId AND notes.isArchived = 0 " +
            "ORDER BY notes.isPinned DESC, notes.updatedAt DESC"
    )
    fun observeNotesForNotebook(notebookId: Long): Flow<List<NoteWithNotebook>>

    @Query(
        "SELECT notes.*, notebooks.title AS notebookTitle FROM notes " +
            "INNER JOIN notebooks ON notes.notebookId = notebooks.id " +
            "WHERE notes.isArchived = 0 AND notebooks.isArchived = 0 AND " +
            "(notes.title LIKE '%' || :query || '%' OR notes.previewText LIKE '%' || :query || '%' OR notes.subject LIKE '%' || :query || '%') " +
            "ORDER BY notes.updatedAt DESC"
    )
    fun searchNotes(query: String): Flow<List<NoteWithNotebook>>

    @Query("SELECT * FROM notes WHERE notebookId = :notebookId")
    suspend fun getNotesForNotebookOnce(notebookId: Long): List<NoteEntity>

    @Query("SELECT COUNT(*) FROM notes WHERE isArchived = 0")
    fun observeNoteCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<NoteEntity>)

    @Query("UPDATE notes SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET lastOpenedAt = :openedAt WHERE id = :id")
    suspend fun markOpened(id: Long, openedAt: Long)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)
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
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)
