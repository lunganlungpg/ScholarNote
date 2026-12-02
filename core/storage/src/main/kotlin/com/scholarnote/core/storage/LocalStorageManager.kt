package com.scholarnote.core.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.scholarnote.core.common.IoDispatcher
import com.scholarnote.core.model.PageDraftSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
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
        listOf("notebooks", "attachments", "pdfs", "exports", "backups", "thumbnails", "drafts").forEach { sub ->
            File(workspaceRoot, sub).mkdirs()
        }
    }

    fun resolveWorkspaceFile(relativePath: String): File {
        val clean = relativePath.trimStart('/', '\\')
        val candidate = File(workspaceRoot, clean).canonicalFile
        val rootCanonical = workspaceRoot.canonicalFile
        require(candidate.path.startsWith(rootCanonical.path)) { "Invalid workspace path" }
        return candidate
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

    suspend fun importPdfFile(
        uriString: String,
        fallbackTitle: String
    ): Pair<String, String>? = withContext(ioDispatcher) {
        ensureWorkspaceDirectories()
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
        val resolvedName = queryDisplayName(uri) ?: fallbackTitle.ifBlank { "ResearchPaper.pdf" }
        val sanitized = resolvedName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val fileName = "${UUID.randomUUID().toString().take(8)}_$sanitized"
        val destFile = File(File(workspaceRoot, "pdfs"), fileName)
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            "pdfs/$fileName" to resolvedName.removeSuffix(".pdf")
        }.getOrNull()
    }

    suspend fun exportWorkspaceZipToUri(
        destUriString: String,
        manifestJson: String
    ): Int = withContext(ioDispatcher) {
        ensureWorkspaceDirectories()
        val uri = Uri.parse(destUriString)
        var fileCount = 0
        context.contentResolver.openOutputStream(uri)?.use { out ->
            ZipOutputStream(out.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifestJson.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                fileCount += 1

                listOf("attachments", "pdfs").forEach { folder ->
                    val dir = File(workspaceRoot, folder)
                    dir.listFiles()?.filter { it.isFile }?.forEach { file ->
                        zip.putNextEntry(ZipEntry("$folder/${file.name}"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                        fileCount += 1
                    }
                }
            }
        } ?: error("Unable to open destination URI for backup")
        fileCount
    }

    suspend fun importWorkspaceZipFromUri(srcUriString: String): String = withContext(ioDispatcher) {
        ensureWorkspaceDirectories()
        val uri = Uri.parse(srcUriString)
        var manifestJson: String? = null
        val rootCanonical = workspaceRoot.canonicalFile
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input.buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        if (entry.name == "manifest.json") {
                            manifestJson = zip.readBytes().toString(Charsets.UTF_8)
                        } else if (entry.name.startsWith("attachments/") || entry.name.startsWith("pdfs/")) {
                            val target = File(workspaceRoot, entry.name).canonicalFile
                            if (target.path.startsWith(rootCanonical.path)) {
                                target.parentFile?.mkdirs()
                                target.outputStream().use { zip.copyTo(it) }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } ?: error("Unable to open backup URI")
        manifestJson ?: error("Backup archive missing manifest.json")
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
