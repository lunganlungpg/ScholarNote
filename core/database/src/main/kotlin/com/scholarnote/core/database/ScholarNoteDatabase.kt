package com.scholarnote.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.scholarnote.core.database.dao.ContentBlockDao
import com.scholarnote.core.database.dao.FolderDao
import com.scholarnote.core.database.dao.NoteDao
import com.scholarnote.core.database.dao.NotebookDao
import com.scholarnote.core.database.dao.PageDao
import com.scholarnote.core.database.dao.PdfDao
import com.scholarnote.core.database.dao.SectionDao
import com.scholarnote.core.database.dao.TagDao
import com.scholarnote.core.database.entity.ContentBlockEntity
import com.scholarnote.core.database.entity.ContentBlockFtsEntity
import com.scholarnote.core.database.entity.FolderEntity
import com.scholarnote.core.database.entity.NoteEntity
import com.scholarnote.core.database.entity.NotebookEntity
import com.scholarnote.core.database.entity.NotebookTagCrossRef
import com.scholarnote.core.database.entity.PageEntity
import com.scholarnote.core.database.entity.PdfAnnotationEntity
import com.scholarnote.core.database.entity.PdfDocumentEntity
import com.scholarnote.core.database.entity.SectionEntity
import com.scholarnote.core.database.entity.TagEntity

@Database(
    entities = [
        FolderEntity::class,
        NotebookEntity::class,
        NoteEntity::class,
        SectionEntity::class,
        PageEntity::class,
        ContentBlockEntity::class,
        ContentBlockFtsEntity::class,
        TagEntity::class,
        NotebookTagCrossRef::class,
        PdfDocumentEntity::class,
        PdfAnnotationEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class ScholarNoteDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun notebookDao(): NotebookDao
    abstract fun noteDao(): NoteDao
    abstract fun sectionDao(): SectionDao
    abstract fun pageDao(): PageDao
    abstract fun contentBlockDao(): ContentBlockDao
    abstract fun tagDao(): TagDao
    abstract fun pdfDao(): PdfDao
}
