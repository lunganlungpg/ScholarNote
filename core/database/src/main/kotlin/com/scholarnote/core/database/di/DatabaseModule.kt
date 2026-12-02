package com.scholarnote.core.database.di

import android.content.Context
import androidx.room.Room
import com.scholarnote.core.database.ScholarMigrations
import com.scholarnote.core.database.ScholarNoteDatabase
import com.scholarnote.core.database.dao.ContentBlockDao
import com.scholarnote.core.database.dao.FolderDao
import com.scholarnote.core.database.dao.NoteDao
import com.scholarnote.core.database.dao.NotebookDao
import com.scholarnote.core.database.dao.PageDao
import com.scholarnote.core.database.dao.PdfDao
import com.scholarnote.core.database.dao.SectionDao
import com.scholarnote.core.database.dao.TagDao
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
    )
        .addMigrations(
            ScholarMigrations.MIGRATION_1_2,
            ScholarMigrations.MIGRATION_2_3
        )
        .build()

    @Provides
    fun provideFolderDao(db: ScholarNoteDatabase): FolderDao = db.folderDao()

    @Provides
    fun provideNotebookDao(db: ScholarNoteDatabase): NotebookDao = db.notebookDao()

    @Provides
    fun provideNoteDao(db: ScholarNoteDatabase): NoteDao = db.noteDao()

    @Provides
    fun provideSectionDao(db: ScholarNoteDatabase): SectionDao = db.sectionDao()

    @Provides
    fun providePageDao(db: ScholarNoteDatabase): PageDao = db.pageDao()

    @Provides
    fun provideContentBlockDao(db: ScholarNoteDatabase): ContentBlockDao = db.contentBlockDao()

    @Provides
    fun provideTagDao(db: ScholarNoteDatabase): TagDao = db.tagDao()

    @Provides
    fun providePdfDao(db: ScholarNoteDatabase): PdfDao = db.pdfDao()
}
