package com.scholarnote.core.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.scholarnote.core.common.IoDispatcher
import com.scholarnote.core.model.PageDraftSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class DiskUsageSnapshot(
    val databaseBytes: Long,
    val filesBytes: Long
) {
    val totalBytes: Long get() = databaseBytes + filesBytes
}

@Singleton
class LocalStorageManager @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val workspaceRoot: File
        get() = File(context.filesDir, "scholarnote")

    suspend fun ensureWorkspaceDirectories(): Unit = withContext(ioDispatcher) {
        listOf("notebooks", "attachments", "exports", "backups", "thumbnails", "drafts").forEach { sub ->
            File(workspaceRoot, sub).mkdirs()
        }
    }

    suspend fun measureDiskUsage(dbName: String): DiskUsageSnapshot = withContext(ioDispatcher) {
        ensureWorkspaceDirectories()
        val dbFile = context.getDatabasePath(dbName)
        val dbBytes = listOf(
            dbFile,
            File("${dbFile.path}-wal"),
            File("${dbFile.path}-shm")
        ).sumOf { if (it.exists()) it.length() else 0L }

        val filesBytes = directoryBytes(workspaceRoot)
        DiskUsageSnapshot(
            databaseBytes = dbBytes,
            filesBytes = filesBytes
        )
    }

    suspend fun writePageDraft(snapshot: PageDraftSnapshot): Unit = withContext(ioDispatcher) {
        ensureWorkspaceDirectories()
        val draftsDir = File(workspaceRoot, "drafts")
        val target = File(draftsDir, "page_${snapshot.pageId}.json")
        val temp = File(draftsDir, "page_${snapshot.pageId}.json.tmp")
        temp.writeText(json.encodeToString(snapshot))
        if (!temp.renameTo(target)) {
            target.writeText(temp.readText())
            temp.delete()
        }
    }

    suspend fun readPageDraft(pageId: Long): PageDraftSnapshot? = withContext(ioDispatcher) {
        val file = File(File(workspaceRoot, "drafts"), "page_$pageId.json")
        if (!file.exists()) return@withContext null
        runCatching {
            json.decodeFromString<PageDraftSnapshot>(file.readText())
        }.getOrNull()
    }

    suspend fun clearPageDraft(pageId: Long): Unit = withContext(ioDispatcher) {
        val file = File(File(workspaceRoot, "drafts"), "page_$pageId.json")
        if (file.exists()) {
            file.delete()
        }
    }

    suspend fun importUriAttachment(
        uriString: String,
        fallbackName: String
    ): Pair<String, String>? = withContext(ioDispatcher) {
        ensureWorkspaceDirectories()
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
        val resolvedName = queryDisplayName(uri) ?: fallbackName.ifBlank { "attachment" }
        val sanitized = resolvedName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val fileName = "${UUID.randomUUID().toString().take(8)}_$sanitized"
        val destFile = File(File(workspaceRoot, "attachments"), fileName)

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            "attachments/$fileName" to resolvedName
        }.getOrNull()
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
    }.getOrNull()

    private fun directoryBytes(root: File): Long {
        if (!root.exists()) return 0L
        if (root.isFile) return root.length()
        return root.listFiles()?.sumOf { directoryBytes(it) } ?: 0L
    }
}
