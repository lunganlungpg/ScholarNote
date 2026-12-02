package com.scholarnote.core.data

import com.scholarnote.core.data.ai.OfflineOnlyAiAssistantGateway
import com.scholarnote.core.model.WorkspaceBackupEnvelope
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiGatewayAndBackupModelTest {

    @Test
    fun `optional AI assistant remains inactive unless explicitly opted in`() {
        val gateway = OfflineOnlyAiAssistantGateway()
        assertNull(
            gateway.summarizeStudyNotes(
                optInEnabled = false,
                pageTitle = "ANOVA",
                plainTextBlocks = listOf("F-statistic equals MS_between / MS_within.")
            )
        )

        val suggestion = gateway.summarizeStudyNotes(
            optInEnabled = true,
            pageTitle = "ANOVA",
            plainTextBlocks = listOf("F-statistic equals MS_between / MS_within. Total variance partitions cleanly.")
        )
        assertNotNull(suggestion)
        assertTrue(suggestion!!.isOfflineFallback)
        assertEquals(2, suggestion.bulletPoints.size)
    }

    @Test
    fun `workspace backup envelope serializes cleanly with schema version 3`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val env = WorkspaceBackupEnvelope(
            schemaVersion = 3,
            exportedAtEpochMs = 123456L,
            appVersionName = "1.0.0-release"
        )
        val decoded = json.decodeFromString<WorkspaceBackupEnvelope>(json.encodeToString(env))
        assertEquals(3, decoded.schemaVersion)
        assertEquals("1.0.0-release", decoded.appVersionName)
    }
}
