package com.scholarnote.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.scholarnote.core.database.dao.FolderDao
import com.scholarnote.core.database.dao.NoteDao
import com.scholarnote.core.database.dao.NotebookDao
import com.scholarnote.core.database.entity.FolderEntity
import com.scholarnote.core.database.entity.NoteEntity
import com.scholarnote.core.database.entity.NotebookEntity

@Database(
    entities = [
        FolderEntity::class,
        NotebookEntity::class,
        NoteEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ScholarNoteDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun notebookDao(): NotebookDao
    abstract fun noteDao(): NoteDao
}
