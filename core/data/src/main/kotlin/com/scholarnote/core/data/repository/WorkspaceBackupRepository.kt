package com.scholarnote.core.data.repository

import androidx.room.withTransaction
import com.scholarnote.core.common.IoDispatcher
import com.scholarnote.core.database.ScholarNoteDatabase
import com.scholarnote.core.database.entity.ContentBlockEntity
import com.scholarnote.core.database.entity.FolderEntity
import com.scholarnote.core.database.entity.NotebookEntity
import com.scholarnote.core.database.entity.PageEntity
import com.scholarnote.core.database.entity.SectionEntity
import com.scholarnote.core.database.entity.TagEntity
import com.scholarnote.core.model.ContentBlockBackupDto
import com.scholarnote.core.model.FolderBackupDto
import com.scholarnote.core.model.NotebookBackupDto
import com.scholarnote.core.model.PageBackupDto
import com.scholarnote.core.model.SectionBackupDto
import com.scholarnote.core.model.TagBackupDto
import com.scholarnote.core.model.WorkspaceBackupEnvelope
import com.scholarnote.core.storage.LocalStorageManager
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class BackupSummary(
    val entriesCount: Int,
    val notebookCount: Int,
    val pageCount: Int
)

interface WorkspaceBackupRepository {
    suspend fun exportBackupToUri(destUriString: String, appVersionName: String): BackupSummary
    suspend fun importBackupFromUri(srcUriString: String): BackupSummary
}

@Singleton
class DefaultWorkspaceBackupRepository @Inject constructor(
    private val database: ScholarNoteDatabase,
    private val storageManager: LocalStorageManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : WorkspaceBackupRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    override suspend fun exportBackupToUri(
        destUriString: String,
        appVersionName: String
    ): BackupSummary = withContext(ioDispatcher) {
        val folders = database.folderDao().observeAllFolders().first()
        val notebooks = (
            database.notebookDao().observeActiveNotebooks().first() +
                database.notebookDao().observeArchivedNotebooks().first() +
                database.notebookDao().observeTrashedNotebooks().first()
            ).distinctBy { it.id }

        val sections = notebooks.flatMap { database.sectionDao().getSectionsForNotebookOnce(it.id) }
        val pages = notebooks.flatMap { database.pageDao().getActivePagesForNotebookOnce(it.id) }
        val blocks = pages.flatMap { database.contentBlockDao().getBlocksForPageOnce(it.id) }
        val tags = database.tagDao().observeAllTags().first()

        val envelope = WorkspaceBackupEnvelope(
            schemaVersion = 3,
            exportedAtEpochMs = System.currentTimeMillis(),
            appVersionName = appVersionName,
            folders = folders.map {
                FolderBackupDto(it.id, it.name, it.parentFolderId, it.subject, it.colorArgb, it.sortOrder, it.createdAt, it.updatedAt)
            },
            notebooks = notebooks.map {
                NotebookBackupDto(
                    it.id, it.title, it.description, it.subject, it.folderId, it.coverStyle,
                    it.colorArgb, it.paperTemplate, it.sortOrder, it.pageCount, it.isFavorite,
                    it.isArchived, it.isTrashed, it.trashedAt, it.createdAt, it.updatedAt, it.lastOpenedAt
                )
            },
            sections = sections.map {
                SectionBackupDto(it.id, it.notebookId, it.title, it.sortOrder, it.createdAt, it.updatedAt)
            },
            pages = pages.map {
                PageBackupDto(
                    it.id, it.notebookId, it.sectionId, it.title, it.pageNumber, it.paperTemplate,
                    it.widthDp, it.heightDp, it.backgroundColorArgb, it.isFavorite, it.isPinned,
                    it.isTrashed, it.trashedAt, it.createdAt, it.updatedAt, it.lastOpenedAt
                )
            },
            contentBlocks = blocks.map {
                ContentBlockBackupDto(it.pageId, it.stableKey, it.blockType, it.payloadJson, it.plainText, it.sortOrder, it.createdAt, it.updatedAt)
            },
            tags = tags.map { TagBackupDto(it.name, it.colorArgb) }
        )

        val entries = storageManager.exportWorkspaceZipToUri(destUriString, json.encodeToString(envelope))
        BackupSummary(entriesCount = entries, notebookCount = notebooks.size, pageCount = pages.size)
    }

    override suspend fun importBackupFromUri(srcUriString: String): BackupSummary = withContext(ioDispatcher) {
        val rawJson = storageManager.importWorkspaceZipFromUri(srcUriString)
        val envelope = json.decodeFromString<WorkspaceBackupEnvelope>(rawJson)
        val now = System.currentTimeMillis()

        database.withTransaction {
            val folderIdMap = mutableMapOf<Long, Long>()
            envelope.folders.forEach { f ->
                val newId = database.folderDao().insert(
                    FolderEntity(
                        name = f.name,
                        parentFolderId = f.parentFolderId?.let { folderIdMap[it] },
                        subject = f.subject,
                        colorArgb = f.colorArgb,
                        sortOrder = f.sortOrder,
                        createdAt = f.createdAt,
                        updatedAt = now
                    )
                )
                folderIdMap[f.id] = newId
            }

            val notebookIdMap = mutableMapOf<Long, Long>()
            envelope.notebooks.forEach { n ->
                val newNbId = database.notebookDao().insert(
                    NotebookEntity(
                        title = n.title,
                        description = n.description,
                        subject = n.subject,
                        folderId = n.folderId?.let { folderIdMap[it] },
                        coverStyle = n.coverStyle,
                        colorArgb = n.colorArgb,
                        paperTemplate = n.paperTemplate,
                        sortOrder = n.sortOrder,
                        pageCount = n.pageCount,
                        isFavorite = n.isFavorite,
                        isArchived = n.isArchived,
                        isTrashed = n.isTrashed,
                        trashedAt = n.trashedAt,
                        createdAt = n.createdAt,
                        updatedAt = now,
                        lastOpenedAt = n.lastOpenedAt
                    )
                )
                notebookIdMap[n.id] = newNbId
            }

            val sectionIdMap = mutableMapOf<Long, Long>()
            envelope.sections.forEach { s ->
                val mappedNb = notebookIdMap[s.notebookId] ?: return@forEach
                val newSecId = database.sectionDao().insert(
                    SectionEntity(
                        notebookId = mappedNb,
                        title = s.title,
                        sortOrder = s.sortOrder,
                        createdAt = s.createdAt,
                        updatedAt = now
                    )
                )
                sectionIdMap[s.id] = newSecId
            }

            val pageIdMap = mutableMapOf<Long, Long>()
            envelope.pages.forEach { p ->
                val mappedNb = notebookIdMap[p.notebookId] ?: return@forEach
                val newPageId = database.pageDao().insert(
                    PageEntity(
                        notebookId = mappedNb,
                        sectionId = p.sectionId?.let { sectionIdMap[it] },
                        noteId = null,
                        title = p.title,
                        pageNumber = p.pageNumber,
                        paperTemplate = p.paperTemplate,
                        widthDp = p.widthDp,
                        heightDp = p.heightDp,
                        backgroundColorArgb = p.backgroundColorArgb,
                        isFavorite = p.isFavorite,
                        isPinned = p.isPinned,
                        isTrashed = p.isTrashed,
                        trashedAt = p.trashedAt,
                        createdAt = p.createdAt,
                        updatedAt = now,
                        lastOpenedAt = p.lastOpenedAt
                    )
                )
                pageIdMap[p.id] = newPageId
            }

            for ((oldPageId, list) in envelope.contentBlocks.groupBy { it.pageId }) {
                val newPageId = pageIdMap[oldPageId] ?: continue
                database.contentBlockDao().insertAll(
                    list.map { b ->
                        ContentBlockEntity(
                            pageId = newPageId,
                            stableKey = "${b.stableKey}_${UUID.randomUUID().toString().take(6)}",
                            blockType = b.blockType,
                            payloadJson = b.payloadJson,
                            plainText = b.plainText,
                            sortOrder = b.sortOrder,
                            createdAt = b.createdAt,
                            updatedAt = now
                        )
                    }
                )
            }

            for (t in envelope.tags) {
                database.tagDao().insertTag(TagEntity(name = t.name, colorArgb = t.colorArgb))
            }
        }

        BackupSummary(
            entriesCount = envelope.contentBlocks.size + envelope.pages.size + envelope.notebooks.size,
            notebookCount = envelope.notebooks.size,
            pageCount = envelope.pages.size
        )
    }
}
