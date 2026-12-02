package com.scholarnote.core.data.sync

import javax.inject.Inject
import javax.inject.Singleton

enum class SyncProviderKind {
    NONE,
    FIREBASE,
    SUPABASE,
    GOOGLE_DRIVE
}

data class SyncStatus(
    val provider: SyncProviderKind = SyncProviderKind.NONE,
    val isOptedIn: Boolean = false,
    val lastSyncedEpochMs: Long? = null,
    val pendingChanges: Int = 0,
    val message: String = "Offline-first mode active"
)

/**
 * Isolated optional sync contract for Phase 10.
 * Core ScholarNote functionality operates 100% locally without cloud credentials.
 */
interface OptionalSyncGateway {
    fun currentStatus(optInEnabled: Boolean): SyncStatus
}

@Singleton
class OfflineOnlySyncGateway @Inject constructor() : OptionalSyncGateway {
    override fun currentStatus(optInEnabled: Boolean): SyncStatus = if (!optInEnabled) {
        SyncStatus(
            provider = SyncProviderKind.NONE,
            isOptedIn = false,
            message = "Local-first storage only (sync disabled)"
        )
    } else {
        SyncStatus(
            provider = SyncProviderKind.NONE,
            isOptedIn = true,
            message = "Sync opt-in saved — cloud providers arrive in Phase 10"
        )
    }
}
