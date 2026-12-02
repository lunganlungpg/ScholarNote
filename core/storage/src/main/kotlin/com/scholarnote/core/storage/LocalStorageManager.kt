package com.scholarnote.core.storage

import android.content.Context
import com.scholarnote.core.common.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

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
    private val workspaceRoot: File
        get() = File(context.filesDir, "scholarnote")

    suspend fun ensureWorkspaceDirectories(): Unit = withContext(ioDispatcher) {
        listOf("notebooks", "attachments", "exports", "backups", "thumbnails").forEach { sub ->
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

    private fun directoryBytes(root: File): Long {
        if (!root.exists()) return 0L
        if (root.isFile) return root.length()
        return root.listFiles()?.sumOf { directoryBytes(it) } ?: 0L
    }
}
