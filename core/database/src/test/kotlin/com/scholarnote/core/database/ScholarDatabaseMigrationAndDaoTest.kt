package com.scholarnote.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import com.scholarnote.core.database.entity.ContentBlockEntity
import com.scholarnote.core.database.entity.FolderEntity
import com.scholarnote.core.database.entity.NotebookEntity
import com.scholarnote.core.database.entity.NotebookTagCrossRef
import com.scholarnote.core.database.entity.PageEntity
import com.scholarnote.core.database.entity.SectionEntity
import com.scholarnote.core.database.entity.TagEntity
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class ScholarDatabaseMigrationAndDaoTest {

    private lateinit var context: Context
    private lateinit var dbPath: String
    private var openDb: ScholarNoteDatabase? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val dbFile = File(context.cacheDir, "test_scholarnote_v2.db")
        dbFile.parentFile?.mkdirs()
        dbFile.delete()
        dbPath = dbFile.absolutePath
    }

    @After
    fun tearDown() {
        openDb?.close()
        File(dbPath).delete()
        File("$dbPath-wal").delete()
        File("$dbPath-shm").delete()
        File("$dbPath-journal").delete()
    }

    @Test
    fun `migration 1 to 2 preserves existing data and backfills sections pages and blocks`() = runBlocking {
        val v1Helper = object : SQLiteOpenHelper(context, dbPath, null, 1) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `folders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `parentFolderId` INTEGER, `subject` TEXT NOT NULL, `colorArgb` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`parentFolderId`) REFERENCES `folders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_folders_parentFolderId` ON `folders` (`parentFolderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_folders_subject` ON `folders` (`subject`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notebooks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `subject` TEXT NOT NULL, `folderId` INTEGER, `coverStyle` TEXT NOT NULL, `colorArgb` INTEGER NOT NULL, `paperTemplate` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `pageCount` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `lastOpenedAt` INTEGER NOT NULL, FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notebooks_folderId` ON `notebooks` (`folderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notebooks_subject` ON `notebooks` (`subject`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notebooks_lastOpenedAt` ON `notebooks` (`lastOpenedAt`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `notebookId` INTEGER NOT NULL, `title` TEXT NOT NULL, `previewText` TEXT NOT NULL, `subject` TEXT NOT NULL, `paperTemplate` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `isPinned` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `lastOpenedAt` INTEGER NOT NULL, FOREIGN KEY(`notebookId`) REFERENCES `notebooks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_notebookId` ON `notes` (`notebookId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_subject` ON `notes` (`subject`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_lastOpenedAt` ON `notes` (`lastOpenedAt`)")
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        v1Helper.writableDatabase.use { sqlDb ->
            sqlDb.execSQL(
                "INSERT INTO folders (id, name, parentFolderId, subject, colorArgb, sortOrder, createdAt, updatedAt) " +
                    "VALUES (1, 'Statistics Sem 1', NULL, 'STATISTICS', 4281035952, 0, 1000, 1000)"
            )
            sqlDb.execSQL(
                "INSERT INTO notebooks (id, title, subject, folderId, coverStyle, colorArgb, paperTemplate, sortOrder, pageCount, isFavorite, isArchived, createdAt, updatedAt, lastOpenedAt) " +
                    "VALUES (10, 'Experimental Design', 'STATISTICS', 1, 'CLASSIC_SPINE', 4281035952, 'GRID', 0, 1, 1, 0, 1000, 1500, 2000)"
            )
            sqlDb.execSQL(
                "INSERT INTO notes (id, notebookId, title, previewText, subject, paperTemplate, isFavorite, isPinned, isArchived, createdAt, updatedAt, lastOpenedAt) " +
                    "VALUES (100, 10, 'Randomized Complete Block Design', 'RCBD reduces block variability across fields.', 'STATISTICS', 'GRID', 1, 1, 0, 1200, 1500, 2000)"
            )
        }
        v1Helper.close()

        val migratedDb = Room.databaseBuilder(context, ScholarNoteDatabase::class.java, dbPath)
            .addMigrations(ScholarMigrations.MIGRATION_1_2, ScholarMigrations.MIGRATION_2_3)
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .allowMainThreadQueries()
            .build()
        openDb = migratedDb

        val notebooks = migratedDb.notebookDao().observeActiveNotebooks().first()
        assertEquals(1, notebooks.size)
        assertEquals("Experimental Design", notebooks.first().title)
        assertEquals("", notebooks.first().description)

        val sections = migratedDb.sectionDao().getSectionsForNotebookOnce(10L)
        assertEquals(1, sections.size)
        assertEquals("General Notes", sections.first().title)

        val pages = migratedDb.pageDao().getActivePagesForNotebookOnce(10L)
        assertEquals(1, pages.size)
        assertEquals("Randomized Complete Block Design", pages.first().title)
        assertEquals(sections.first().id, pages.first().sectionId)

        val blocks = migratedDb.contentBlockDao().getBlocksForPageOnce(pages.first().id)
        assertEquals(1, blocks.size)
        assertEquals("RICH_TEXT", blocks.first().blockType)
        assertTrue(blocks.first().plainText.contains("RCBD reduces block variability"))

        // Verify FTS4 table rebuilt cleanly from migrated blocks via MIGRATION_2_3
        val ftsHits = migratedDb.contentBlockDao().searchPageIdsFts("variability*")
        assertEquals(listOf(pages.first().id), ftsHits)

        // Verify PdfDocumentEntity & PdfAnnotationEntity cascade cleanly
        val pdfId = migratedDb.pdfDao().insertPdf(
            com.scholarnote.core.database.entity.PdfDocumentEntity(
                title = "Fisher 1925",
                relativePath = "pdfs/fisher.pdf",
                pageCount = 12,
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        migratedDb.pdfDao().upsertAnnotation(
            com.scholarnote.core.database.entity.PdfAnnotationEntity(
                pdfId = pdfId,
                pageIndex = 0,
                notesText = "Key variance partition proof",
                updatedAt = 2L
            )
        )
        assertEquals(1, migratedDb.pdfDao().getAnnotationsOnce(pdfId).size)
        migratedDb.pdfDao().deletePdf(pdfId)
        assertEquals(0, migratedDb.pdfDao().getAnnotationsOnce(pdfId).size)
    }

    @Test
    fun `foreign keys cascade sections pages blocks tags cleanly and folder delete preserves notebooks`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ScholarNoteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        openDb = db

        val folderId = db.folderDao().insert(
            FolderEntity(name = "AgriLab", subject = "AGRICULTURE", colorArgb = 0xFF687A35, createdAt = 1L, updatedAt = 1L)
        )
        val nbId = db.notebookDao().insert(
            NotebookEntity(
                title = "Agronomy Trials",
                description = "2026 Yield Plot Designs",
                subject = "AGRICULTURE",
                folderId = folderId,
                coverStyle = "OXFORD_LINEN",
                colorArgb = 0xFF687A35,
                paperTemplate = "CORNELL",
                createdAt = 1L,
                updatedAt = 1L,
                lastOpenedAt = 1L
            )
        )
        val secId = db.sectionDao().insert(
            SectionEntity(notebookId = nbId, title = "Field Observations", sortOrder = 0, createdAt = 1L, updatedAt = 1L)
        )
        val pageId = db.pageDao().insert(
            PageEntity(notebookId = nbId, sectionId = secId, title = "Plot A1", pageNumber = 1, paperTemplate = "CORNELL", createdAt = 1L, updatedAt = 1L, lastOpenedAt = 1L)
        )
        db.contentBlockDao().insert(
            ContentBlockEntity(
                pageId = pageId,
                stableKey = "key_1",
                blockType = "EQUATION",
                payloadJson = "{\"latex\":\"Y = \\\\mu + \\\\tau_i + \\\\beta_j + \\\\epsilon_{ij}\"}",
                plainText = "Y = mu + tau_i + beta_j + eps",
                sortOrder = 0,
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        val tagId = db.tagDao().insertTag(TagEntity(name = "FieldTrial", colorArgb = 0xFF2D6A4F))
        db.tagDao().attachTag(NotebookTagCrossRef(notebookId = nbId, tagId = tagId))

        // Deleting folder sets notebook.folderId to null without losing the notebook
        db.folderDao().deleteById(folderId)
        val survivingNotebook = db.notebookDao().getById(nbId)
        assertNotNull(survivingNotebook)
        assertNull(survivingNotebook?.folderId)

        // Trashing hides from active and exposes in Trash
        db.notebookDao().setTrashed(nbId, trashed = true, trashedAt = 99L, updatedAt = 99L)
        assertEquals(0, db.notebookDao().observeActiveNotebooks().first().size)
        assertEquals(1, db.notebookDao().observeTrashedNotebooks().first().size)

        // Restoring returns to active
        db.notebookDao().setTrashed(nbId, trashed = false, trashedAt = null, updatedAt = 100L)
        assertEquals(1, db.notebookDao().observeActiveNotebooks().first().size)

        // Deleting notebook cascades to sections, pages, blocks, and tag links
        db.notebookDao().deleteById(nbId)
        assertEquals(0, db.sectionDao().getSectionsForNotebookOnce(nbId).size)
        assertEquals(0, db.pageDao().getActivePagesForNotebookOnce(nbId).size)
        assertEquals(0, db.contentBlockDao().getBlocksForPageOnce(pageId).size)
        assertEquals(0, db.tagDao().observeTagsForNotebook(nbId).first().size)
    }
}
