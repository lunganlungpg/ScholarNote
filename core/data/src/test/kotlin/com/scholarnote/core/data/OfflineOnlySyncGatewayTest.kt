package com.scholarnote.core.data

import com.scholarnote.core.data.sync.OfflineOnlySyncGateway
import com.scholarnote.core.data.sync.SyncProviderKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineOnlySyncGatewayTest {

    private val gateway = OfflineOnlySyncGateway()

    @Test
    fun `disabled opt-in keeps sync inactive and offline-only`() {
        val status = gateway.currentStatus(optInEnabled = false)
        assertEquals(SyncProviderKind.NONE, status.provider)
        assertFalse(status.isOptedIn)
        assertTrue(status.message.contains("Local-first", ignoreCase = true))
    }

    @Test
    fun `enabled opt-in stores preference without requiring cloud provider yet`() {
        val status = gateway.currentStatus(optInEnabled = true)
        assertEquals(SyncProviderKind.NONE, status.provider)
        assertTrue(status.isOptedIn)
        assertTrue(status.message.contains("Phase 10", ignoreCase = true))
    }
}
