package com.scholarnote.core.database.di

import android.content.Context
import androidx.room.Room
import com.scholarnote.core.database.ScholarNoteDatabase
import com.scholarnote.core.database.dao.FolderDao
import com.scholarnote.core.database.dao.NoteDao
import com.scholarnote.core.database.dao.NotebookDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    const val DB_NAME = "scholarnote_main.db"

    @Provides
    @Singleton
    fun provideScholarNoteDatabase(
        @ApplicationContext context: Context
    ): ScholarNoteDatabase = Room.databaseBuilder(
        context,
        ScholarNoteDatabase::class.java,
        DB_NAME
    ).build()

    @Provides
    fun provideFolderDao(db: ScholarNoteDatabase): FolderDao = db.folderDao()

    @Provides
    fun provideNotebookDao(db: ScholarNoteDatabase): NotebookDao = db.notebookDao()

    @Provides
    fun provideNoteDao(db: ScholarNoteDatabase): NoteDao = db.noteDao()
}
